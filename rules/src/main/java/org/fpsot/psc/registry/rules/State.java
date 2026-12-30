// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.Encumbrance;
import org.fpsot.psc.registry.model.Entitlement;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingChanges;
import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.OwnerGroup;
import org.fpsot.psc.registry.model.RestatedReference;
import org.fpsot.psc.registry.model.Restatement;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.RowSet;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;

/**
 * The completed filings and the tombstones of a register, from which any bitemporal snapshot follows (REG-040).
 *
 * <p>
 * A state is immutable: {@link Replay} returns a new state for each filing it applies. It keeps the filings and the
 * tombstones themselves, not a table of rows, so a snapshot at any record time sees the filings as they stood then.
 * Content that a destruction removed stays removed at every record time: its rows come out as destroyed rows.
 *
 * <p>
 * A runtime keeps no projection of its own making. In the transaction that completes a filing, it rewrites its
 * version tables and its destroyed-row table from {@link #versions(Instant)} at the latest record time. A query at an
 * earlier record time goes through {@link #snapshot(Instant, Instant)}. The stored tables are a projection that the
 * replay rebuilds; when they differ, the replay wins (REG-043).
 */
public final class State {

    private final String registerCode;
    private final ZoneId zone;
    private final Map<String, List<String>> timeStates;
    private final List<Filing> filings;
    private final List<Tombstone> tombstones;

    State(String registerCode, ZoneId zone, Map<String, List<String>> timeStates, List<Filing> filings,
            List<Tombstone> tombstones) {
        this.registerCode = Objects.requireNonNull(registerCode, "registerCode");
        this.zone = Objects.requireNonNull(zone, "zone");
        this.timeStates = timeStates;
        this.filings = List.copyOf(filings);
        this.tombstones = List.copyOf(tombstones);
    }

    State with(List<Filing> newFilings, List<Tombstone> newTombstones) {
        return new State(registerCode, zone, timeStates, newFilings, newTombstones);
    }

    /**
     * Returns the code of the register.
     *
     * @return the register code
     */
    public String registerCode() {
        return registerCode;
    }

    /**
     * Returns the completed filings whose content the register holds, in the order they were applied.
     *
     * @return the filings
     */
    public List<Filing> filings() {
        return filings;
    }

    /**
     * Returns the tombstones of the destroyed filings, in the order they were added (REG-094).
     *
     * @return the tombstones
     */
    public List<Tombstone> tombstones() {
        return tombstones;
    }

    /**
     * Returns the highest sequence of the state, or 0 when it is empty.
     *
     * @return the last filing sequence
     */
    public long lastFilingSequence() {
        long max = 0;
        for (Filing f : filings) {
            max = Math.max(max, f.sequence());
        }
        for (Tombstone t : tombstones) {
            max = Math.max(max, t.sequence());
        }
        return max;
    }

    /**
     * Returns every version of every row, as recorded at an instant (REG-040, REG-041).
     *
     * <p>
     * The replay takes the filings and tombstones completed at or before {@code recordedAt}, in order of effective
     * instant, then of sequence. A correction replaces the filing that it corrects, at the place of that filing; a
     * restatement replaces the version that it restates. A version that only destroyed content supports has no row
     * (REG-095). An entitlement holds no time state here, since that depends on the instant it is read at.
     *
     * @param recordedAt the record time: what the register knew then
     * @return the versions, sorted by kind code, id and start
     */
    public List<RowVersion> versions(Instant recordedAt) {
        Objects.requireNonNull(recordedAt, "recordedAt");
        List<Source> known = known(recordedAt);

        Map<String, Source> replaced = new HashMap<>();
        Map<Key, HistoryRow> restated = new HashMap<>();
        for (Source x : known) {
            if (x.category() == FilingCategory.CORRECTION && x.corrects() != null) {
                replaced.put(x.corrects(), x);
            }
            for (RestatedReference r : x.restatedRefs()) {
                restated.put(new Key(r.filingId(), r.kind(), r.entityId()), null);
            }
            for (Restatement r : x.restates()) {
                for (Opened row : opened(r.opens())) {
                    restated.put(new Key(r.filingId(), row.kind(), row.id()), row.row());
                }
            }
        }

        record Entry(Instant effectiveAt, long sequence, Source src) {
        }
        List<Entry> entries = new ArrayList<>();
        for (Source x : known) {
            if (x.category() == FilingCategory.CHANGE) {
                Source src = replaced.getOrDefault(x.id(), x);
                // A correction keeps the place of the filing that it corrects (REG-040).
                entries.add(new Entry(src.effectiveAt(), x.sequence(), src));
            }
        }
        entries.sort(Comparator.comparing(Entry::effectiveAt).thenComparingLong(Entry::sequence));

        Map<RowKey, Version> current = new HashMap<>();
        List<Version> versions = new ArrayList<>();
        for (Entry e : entries) {
            String by = e.src().id();
            for (RowReference ref : e.src().ended()) {
                Version v = current.remove(new RowKey(ref.kind(), ref.entityId()));
                if (v != null) {
                    v.end(e.effectiveAt(), by);
                }
            }
            for (Opened o : e.src().opened()) {
                RowKey key = new RowKey(o.kind(), o.id());
                Version v = current.remove(key);
                if (v != null) {
                    v.end(e.effectiveAt(), by);
                }
                Key restatedKey = new Key(by, o.kind(), o.id());
                HistoryRow row = restated.containsKey(restatedKey) ? restated.get(restatedKey) : o.row();
                Version opened = new Version(o.kind(), o.id(), row, by, e.effectiveAt());
                current.put(key, opened);
                versions.add(opened);
            }
        }
        versions.sort(Comparator.comparing((Version v) -> v.kind.code()).thenComparing(v -> v.id)
                .thenComparing(v -> v.validFrom));
        List<RowVersion> out = new ArrayList<>();
        for (Version v : versions) {
            HistoryRow row = null;
            if (v.row != null) {
                Map<String, Object> slots = new HashMap<>();
                slots.put("createdByFiling", v.createdByFiling);
                slots.put("validFrom", v.validFrom);
                slots.put("endedByFiling", v.endedByFiling);
                slots.put("validTo", v.validTo);
                if (v.row instanceof Entitlement) {
                    slots.put("state", null);
                }
                row = Canonical.withSlots(v.row, slots);
            }
            out.add(new RowVersion(v.kind, v.id, row, v.createdByFiling, v.validFrom, v.endedByFiling, v.validTo));
        }
        return List.copyOf(out);
    }

    /**
     * Returns the state of the register as of an instant, as recorded at another (REG-040, REG-042).
     *
     * <p>
     * The snapshot keeps the {@linkplain #versions(Instant) versions} for which {@code validFrom <= validAt <
     * validTo}, with no end when a version has no {@code validTo}. A version with no row comes out as a destroyed row,
     * with no value (REG-095). An entitlement whose validity ended by the date of {@code validAt} in the time zone of
     * the register shows the time state that the pack gives the {@code validity-ended} event.
     *
     * @param validAt the instant of the state
     * @param recordedAt the record time: what the register knew then
     * @return the snapshot
     */
    public StateSnapshot snapshot(Instant validAt, Instant recordedAt) {
        Objects.requireNonNull(validAt, "validAt");
        Objects.requireNonNull(recordedAt, "recordedAt");
        LocalDate day = LocalDate.ofInstant(validAt, zone);
        List<Asset> assets = new ArrayList<>();
        List<OwnerGroup> ownerGroups = new ArrayList<>();
        List<Entitlement> entitlements = new ArrayList<>();
        List<Encumbrance> encumbrances = new ArrayList<>();
        List<DestroyedRow> destroyed = new ArrayList<>();
        for (RowVersion v : versions(recordedAt)) {
            if (v.validFrom().isAfter(validAt) || (v.validTo() != null && !validAt.isBefore(v.validTo()))) {
                continue;
            }
            switch (v.row()) {
                case null -> destroyed.add(new DestroyedRow(v.kind(), v.id(), v.createdByFiling()));
                case Asset a -> assets.add(a);
                case OwnerGroup g -> ownerGroups.add(g);
                case Entitlement n -> entitlements.add(Canonical.withSlots(n,
                        Collections.singletonMap("state", timeState(n, day))));
                case Encumbrance c -> encumbrances.add(c);
                default -> throw new IllegalStateException("not a row of the registry: " + v.row().getClass());
            }
        }
        long last = 0;
        for (Source x : known(recordedAt)) {
            last = Math.max(last, x.sequence());
        }
        return new StateSnapshot(registerCode, validAt, recordedAt, last, assets, ownerGroups, entitlements,
                encumbrances, destroyed);
    }

    private List<Source> known(Instant recordedAt) {
        List<Source> known = new ArrayList<>();
        for (Filing f : filings) {
            if (!f.completedAt().isAfter(recordedAt)) {
                known.add(Source.of(f));
            }
        }
        for (Tombstone t : tombstones) {
            if (!t.completedAt().isAfter(recordedAt)) {
                known.add(Source.of(t));
            }
        }
        known.sort(Comparator.comparingLong(Source::sequence));
        return known;
    }

    private String timeState(Entitlement e, LocalDate day) {
        // As the checker of the specification: the first validity-ended transition of the class, its from ignored.
        LocalDate end = e.validity().end();
        List<String> states = timeStates.getOrDefault(e.entitlementClass(), List.of());
        return end != null && !day.isBefore(end) && !states.isEmpty() ? states.get(0) : e.lifecycleState();
    }

    /** The rows of a row set, in the order asset, owner group, entitlement, encumbrance. */
    static List<Opened> opened(RowSet rows) {
        List<Opened> out = new ArrayList<>();
        if (rows == null) {
            return out;
        }
        rows.assets().forEach(r -> out.add(new Opened(RowKind.ASSET, r.id(), r)));
        rows.ownerGroups().forEach(r -> out.add(new Opened(RowKind.OWNER_GROUP, r.id(), r)));
        rows.entitlements().forEach(r -> out.add(new Opened(RowKind.ENTITLEMENT, r.id(), r)));
        rows.encumbrances().forEach(r -> out.add(new Opened(RowKind.ENCUMBRANCE, r.id(), r)));
        return out;
    }

    /** A row that a filing opens; the row is null when only a tombstone gives it. */
    record Opened(RowKind kind, String id, HistoryRow row) {
    }

    private record Key(String filingId, RowKind kind, String entityId) {
    }

    private record RowKey(RowKind kind, String id) {
    }

    /** A filing or a tombstone, as the replay reads it. */
    private record Source(String id, long sequence, FilingCategory category, Instant effectiveAt, String corrects,
            List<Opened> opened, List<RowReference> ended, List<RestatedReference> restatedRefs,
            List<Restatement> restates) {

        static Source of(Filing f) {
            FilingChanges c = f.changes();
            return new Source(f.id(), f.sequence(), f.category(), f.effectiveAt(), f.corrects(),
                    c == null ? List.of() : State.opened(c.opens()), c == null ? List.of() : c.ends(), List.of(),
                    c == null ? List.of() : c.restates());
        }

        static Source of(Tombstone t) {
            List<Opened> opened = new ArrayList<>();
            t.opened().forEach(r -> opened.add(new Opened(r.kind(), r.entityId(), null)));
            return new Source(t.filingId(), t.sequence(), t.category(), t.effectiveAt(), t.corrects(), opened,
                    t.ended(), t.restated(), List.of());
        }
    }

    /** One version of a row, as the replay builds it. */
    private static final class Version {
        final RowKind kind;
        final String id;
        final HistoryRow row;
        final String createdByFiling;
        final Instant validFrom;
        String endedByFiling;
        Instant validTo;

        Version(RowKind kind, String id, HistoryRow row, String createdByFiling, Instant validFrom) {
            this.kind = kind;
            this.id = id;
            this.row = row;
            this.createdByFiling = createdByFiling;
            this.validFrom = validFrom;
        }

        void end(Instant at, String by) {
            this.validTo = at;
            this.endedByFiling = by;
        }
    }

    @Override
    public String toString() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("registerCode", registerCode);
        summary.put("filings", filings.stream().map(Filing::id).toList());
        summary.put("tombstones", tombstones.stream().map(Tombstone::filingId).toList());
        return "State" + summary;
    }
}
