// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.EntitlementClassDeclaration;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingChanges;
import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.LifecycleTransition;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RestatedReference;
import org.fpsot.psc.registry.model.Restatement;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.Tombstone;

/**
 * Applies completed filings to a {@link State}, from which each bitemporal snapshot follows (REG-040 to REG-046).
 *
 * <p>
 * The replay applies the changes that each filing states (REG-029) and never runs the rules of the register again. A
 * filing that is not {@code completed} changes nothing. A destruction replaces the filings it destroys by their
 * tombstones (REG-093 to REG-095), through {@link #destroy}. Each applied change goes to the {@link ProjectionWriter},
 * if one is given.
 */
public final class Replay {

    /** The scheduled event of the pack that ends the validity of an entitlement. */
    public static final String VALIDITY_ENDED = "validity-ended";

    private final ZoneId zone;
    private final Map<String, List<String>> timeStates;
    private final ProjectionWriter writer;

    /**
     * Creates a replay with no projection writer.
     *
     * @param pack the domain pack of the register, for the time state that ends a validity
     * @param zone the time zone of the register, which turns an instant into a date
     */
    public Replay(DomainPack pack, ZoneId zone) {
        this(pack, zone, ProjectionWriter.none());
    }

    /**
     * Creates a replay.
     *
     * @param pack the domain pack of the register, for the time state that ends a validity
     * @param zone the time zone of the register, which turns an instant into a date
     * @param writer the writer to notify of each applied change
     */
    public Replay(DomainPack pack, ZoneId zone, ProjectionWriter writer) {
        Objects.requireNonNull(pack, "pack");
        this.zone = Objects.requireNonNull(zone, "zone");
        this.writer = Objects.requireNonNull(writer, "writer");
        Map<String, List<String>> states = new HashMap<>();
        for (EntitlementClassDeclaration c : pack.entitlementClasses()) {
            states.put(c.code(), c.transitions().stream().filter(t -> VALIDITY_ENDED.equals(t.scheduledEvent()))
                    .map(LifecycleTransition::to).toList());
        }
        this.timeStates = Map.copyOf(states);
    }

    /**
     * Returns the state of a register that holds no filing.
     *
     * @param registerCode the code of the register
     * @return an empty state
     */
    public State empty(String registerCode) {
        return new State(registerCode, zone, timeStates, List.of(), List.of());
    }

    /**
     * Applies filings, in the order given, to an empty state.
     *
     * @param completedInSequence the filings, in order of sequence; the register is the one of the first
     * @return the state
     * @throws IllegalArgumentException when the list is empty
     */
    public State replay(List<Filing> completedInSequence) {
        if (completedInSequence.isEmpty()) {
            throw new IllegalArgumentException("no filing to replay; use empty(registerCode)");
        }
        State state = empty(completedInSequence.get(0).registerCode());
        for (Filing f : completedInSequence) {
            state = apply(state, f);
        }
        return state;
    }

    /**
     * Rebuilds a state from the filings a register holds and the tombstones of those it destroyed.
     *
     * <p>
     * The filings and tombstones are applied together in order of sequence. Each tombstone notifies the writer of
     * the rows it gives as destroyed.
     *
     * @param filings the filings whose content the register holds
     * @param tombstones the tombstones of the destroyed filings
     * @return the state
     * @throws IllegalArgumentException when both lists are empty
     */
    public State replay(List<Filing> filings, List<Tombstone> tombstones) {
        record Item(long sequence, Filing filing, Tombstone tombstone) {
        }
        List<Item> items = new ArrayList<>();
        filings.forEach(f -> items.add(new Item(f.sequence() == null ? Long.MAX_VALUE : f.sequence(), f, null)));
        tombstones.forEach(t -> items.add(new Item(t.sequence(), null, t)));
        if (items.isEmpty()) {
            throw new IllegalArgumentException("no filing and no tombstone to replay");
        }
        items.sort(Comparator.comparingLong(Item::sequence));
        Item first = items.get(0);
        State state = empty(first.filing() != null ? first.filing().registerCode() : first.tombstone().registerCode());
        for (Item i : items) {
            if (i.filing() != null) {
                state = apply(state, i.filing());
            } else {
                checkNew(state, i.tombstone().registerCode(), i.tombstone().filingId(), i.tombstone().sequence());
                List<Tombstone> ts = new ArrayList<>(state.tombstones());
                ts.add(i.tombstone());
                notifyDestroyed(i.tombstone());
                state = state.with(state.filings(), ts);
            }
        }
        return state;
    }

    /**
     * Applies one filing and returns the new state.
     *
     * <p>
     * A filing that is not {@code completed} returns the same state. A destruction may only name filings that the
     * state already holds as tombstones; to destroy held content, use {@link #destroy}.
     *
     * @param state the state before the filing
     * @param filing the filing
     * @return the state after the filing
     * @throws IllegalArgumentException when the filing belongs to another register, repeats an id or a sequence, or
     *         has no sequence or completion instant
     * @throws IllegalStateException when a destruction names a filing whose content the state still holds, or one it
     *         does not know
     */
    public State apply(State state, Filing filing) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(filing, "filing");
        if (filing.processingStatus() != ProcessingStatus.COMPLETED) {
            return state;
        }
        checkCompleted(filing);
        checkNew(state, filing.registerCode(), filing.id(), filing.sequence());
        if (filing.category() == FilingCategory.DESTRUCTION) {
            Set<String> tombstoned = new HashSet<>();
            state.tombstones().forEach(t -> tombstoned.add(t.filingId()));
            for (String id : filing.destroys()) {
                if (!tombstoned.contains(id)) {
                    throw new IllegalStateException("destruction " + filing.id() + " names filing " + id
                            + ", which the state holds no tombstone of; use destroy with its tombstone");
                }
            }
        }
        notifyChanges(state, filing);
        List<Filing> fs = new ArrayList<>(state.filings());
        fs.add(filing);
        return state.with(fs, state.tombstones());
    }

    /**
     * Applies a destruction filing that removes the content of held filings and leaves their tombstones.
     *
     * <p>
     * Each filing that the destruction names and the state holds must come with its tombstone; the tombstone takes its
     * place. The rows that only the destroyed content supported come out as destroyed rows in each snapshot.
     *
     * @param state the state before the destruction
     * @param destruction the completed destruction filing
     * @param tombstones the tombstones of the destroyed filings, which {@link #tombstone} can build
     * @return the state after the destruction
     * @throws IllegalArgumentException when the filing is not a completed destruction, or a held filing it names has
     *         no tombstone, or a tombstone does not match it
     */
    public State destroy(State state, Filing destruction, List<Tombstone> tombstones) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(destruction, "destruction");
        if (destruction.category() != FilingCategory.DESTRUCTION
                || destruction.processingStatus() != ProcessingStatus.COMPLETED) {
            throw new IllegalArgumentException("filing " + destruction.id() + " is not a completed destruction");
        }
        Map<String, Filing> held = new LinkedHashMap<>();
        state.filings().forEach(f -> held.put(f.id(), f));
        Map<String, Tombstone> given = new LinkedHashMap<>();
        for (Tombstone t : tombstones) {
            Filing f = held.get(t.filingId());
            if (!destruction.destroys().contains(t.filingId()) || f == null) {
                throw new IllegalArgumentException("tombstone " + t.filingId() + " is not of a held filing that "
                        + destruction.id() + " destroys");
            }
            if (!destruction.id().equals(t.destroyedByFiling()) || t.sequence() != f.sequence()
                    || !t.registerCode().equals(f.registerCode())) {
                throw new IllegalArgumentException("tombstone " + t.filingId() + " does not match the filing it "
                        + "replaces or the destruction " + destruction.id());
            }
            given.put(t.filingId(), t);
        }
        for (String id : destruction.destroys()) {
            if (held.containsKey(id) && !given.containsKey(id)) {
                throw new IllegalArgumentException("destruction " + destruction.id() + " destroys held filing " + id
                        + " but no tombstone of it is given");
            }
        }
        List<Filing> fs = new ArrayList<>(held.values());
        fs.removeIf(f -> given.containsKey(f.id()));
        List<Tombstone> ts = new ArrayList<>(state.tombstones());
        for (Tombstone t : given.values()) {
            ts.add(t);
            notifyDestroyed(t);
        }
        return apply(state.with(fs, ts), destruction);
    }

    /**
     * Builds the tombstone that a destroyed filing leaves: what the chain and the replay still need, and no value of
     * a row (REG-094).
     *
     * @param destroyed the completed filing whose content is destroyed
     * @param destroyedByFiling the id of the destruction filing
     * @param commitment the commitment of the filing in the chain, which the tombstone keeps
     * @return the tombstone
     */
    public static Tombstone tombstone(Filing destroyed, String destroyedByFiling, String commitment) {
        checkCompleted(destroyed);
        List<RowReference> opened = new ArrayList<>();
        List<RowReference> ended = List.of();
        List<RestatedReference> restated = new ArrayList<>();
        FilingChanges c = destroyed.changes();
        if (c != null) {
            State.opened(c.opens()).forEach(o -> opened.add(new RowReference(o.kind(), o.id())));
            ended = c.ends();
            for (Restatement r : c.restates()) {
                State.opened(r.opens())
                        .forEach(o -> restated.add(new RestatedReference(r.filingId(), o.kind(), o.id())));
            }
        }
        return new Tombstone(destroyed.id(), destroyed.registerCode(), destroyed.sequence(), destroyed.filingType(),
                destroyed.category(), destroyed.effectiveAt(), destroyed.completedAt(), commitment,
                destroyed.previousCommitment(), opened, ended, destroyedByFiling, destroyed.corrects(), restated);
    }

    private static void checkCompleted(Filing f) {
        if (f.processingStatus() != ProcessingStatus.COMPLETED || f.sequence() == null || f.completedAt() == null) {
            throw new IllegalArgumentException("filing " + f.id() + " is not completed with a sequence and a "
                    + "completion instant");
        }
    }

    private static void checkNew(State state, String registerCode, String id, long sequence) {
        if (!state.registerCode().equals(registerCode)) {
            throw new IllegalArgumentException("filing " + id + " belongs to register " + registerCode + ", not "
                    + state.registerCode());
        }
        for (Filing f : state.filings()) {
            if (f.id().equals(id) || f.sequence() == sequence) {
                throw new IllegalArgumentException("filing " + id + " repeats the id or the sequence of " + f.id());
            }
        }
        for (Tombstone t : state.tombstones()) {
            if (t.filingId().equals(id) || t.sequence() == sequence) {
                throw new IllegalArgumentException("filing " + id + " repeats the id or the sequence of tombstone "
                        + t.filingId());
            }
        }
    }

    private void notifyChanges(State state, Filing filing) {
        FilingChanges c = filing.changes();
        if (c == null) {
            return;
        }
        Instant at = filing.effectiveAt();
        for (RowReference ref : c.ends()) {
            writer.ended(ref.kind(), ref.entityId(), filing, at);
        }
        for (State.Opened o : State.opened(c.opens())) {
            writer.opened(o.kind(), history(o, filing.id(), at), filing);
        }
        for (Restatement r : c.restates()) {
            Instant from = effectiveAtOf(state, r.filingId(), filing.id());
            for (State.Opened o : State.opened(r.opens())) {
                writer.opened(o.kind(), history(o, r.filingId(), from), filing);
            }
        }
    }

    private static Instant effectiveAtOf(State state, String filingId, String by) {
        for (Filing f : state.filings()) {
            if (f.id().equals(filingId)) {
                return f.effectiveAt();
            }
        }
        for (Tombstone t : state.tombstones()) {
            if (t.filingId().equals(filingId)) {
                return t.effectiveAt();
            }
        }
        throw new IllegalArgumentException("filing " + by + " restates filing " + filingId
                + ", which the state does not hold");
    }

    private static HistoryRow history(State.Opened o, String createdBy, Instant from) {
        Map<String, Object> slots = new HashMap<>();
        slots.put("createdByFiling", createdBy);
        slots.put("validFrom", from);
        slots.put("endedByFiling", null);
        slots.put("validTo", null);
        return Canonical.withSlots(o.row(), slots);
    }

    private void notifyDestroyed(Tombstone t) {
        t.opened().forEach(r -> writer.destroyed(new DestroyedRow(r.kind(), r.entityId(), t.filingId())));
        t.restated().forEach(r -> writer.destroyed(new DestroyedRow(r.kind(), r.entityId(), r.filingId())));
    }
}
