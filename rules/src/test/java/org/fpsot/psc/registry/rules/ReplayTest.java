// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.RegistryContainer;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/**
 * Replays the fixture and compares each of the seven snapshots of {@code snapshots.json} (REG-040, REG-042, REG-095).
 *
 * <p>
 * Sequences 1 and 3 are synthetic reconstructions ({@link SyntheticFilings}): the fixture keeps only their tombstones.
 * The test applies them, applies filing 02, destroys them with filing 04 and the tombstones that destruction leaves,
 * then applies filings 05 and 06.
 */
class ReplayTest {

    private static final ZoneId ZONE = ZoneId.of(TestResources.pleasureCraft().timeZone());

    private final Replay replay = new Replay(TestResources.pack(), ZONE);
    private final List<Tombstone> fixtureTombstones = Fixtures.chain().tombstones();
    private final Map<String, String> commitments = Fixtures.chain().chainEntries().stream()
            .collect(Collectors.toMap(ChainEntry::filingId, ChainEntry::commitment));
    private final List<StateSnapshot> expected = Fixtures.read("snapshots.json",
            RegistryContainer.class).snapshots();

    private static Filing fixture(String name) {
        return Fixtures.filing(name);
    }

    private List<Tombstone> tombstonesOf(Filing destruction, Filing... destroyed) {
        List<Tombstone> out = new ArrayList<>();
        for (Filing f : destroyed) {
            out.add(Replay.tombstone(f, destruction.id(), commitments.get(f.id())));
        }
        return out;
    }

    /** The whole fixture, from the synthetic sequences 1 and 3 through the destruction to the renewal. */
    private State fullReplay(ProjectionWriter writer) {
        Replay r = new Replay(TestResources.pack(), ZONE, writer);
        Filing destruction = fixture("04-destruction-order");
        State state = r.replay(List.of(SyntheticFilings.issue(), fixture("02-ownership-transfer"),
                SyntheticFilings.firstCorrection()));
        state = r.destroy(state, destruction,
                tombstonesOf(destruction, SyntheticFilings.issue(), SyntheticFilings.firstCorrection()));
        state = r.apply(state, fixture("05-filing-correction"));
        return r.apply(state, fixture("06-license-renewal"));
    }

    private static void assertSnapshot(int index, StateSnapshot want, StateSnapshot got) {
        String e = Snapshots.canonical(want);
        String a = Snapshots.canonical(got);
        if (!e.equals(a)) {
            throw new AssertionError("snapshot " + index + " of 7 as of " + want.validAt() + " recorded at "
                    + want.recordedAt() + " does not match the replay; first difference at "
                    + Snapshots.firstDifference(e, a));
        }
        assertEquals(e, a);
    }

    private Stream<DynamicTest> compare(Function<StateSnapshot, StateSnapshot> take) {
        assertEquals(7, expected.size());
        return IntStream.range(0, expected.size()).mapToObj(i -> DynamicTest.dynamicTest(
                "snapshot " + i + " as of " + expected.get(i).validAt() + " recorded at "
                        + expected.get(i).recordedAt(),
                () -> assertSnapshot(i, expected.get(i), take.apply(expected.get(i)))));
    }

    @TestFactory
    Stream<DynamicTest> replayFromSyntheticSequencesEqualsTheSevenSnapshots() {
        State state = fullReplay(ProjectionWriter.none());
        return compare(s -> state.snapshot(s.validAt(), s.recordedAt()));
    }

    @TestFactory
    Stream<DynamicTest> rebuildFromFilingsAndTombstonesEqualsTheSevenSnapshots() {
        State state = replay.replay(Fixtures.filings(), fixtureTombstones);
        return compare(s -> state.snapshot(s.validAt(), s.recordedAt()));
    }

    @Test
    void destructionLeavesTheTombstonesOfTheFixture() {
        State state = fullReplay(ProjectionWriter.none());
        assertEquals(canonical(fixtureTombstones), canonical(state.tombstones()));
        assertEquals(List.of("019a1b2c-3d4e-7f05-8a05-000000000502", "019a1b2c-3d4e-7f05-8a05-000000000504",
                "019a1b2c-3d4e-7f05-8a05-000000000505", "019a1b2c-3d4e-7f05-8a05-000000000506"),
                state.filings().stream().map(Filing::id).toList());
    }

    @Test
    void destructionTargetsMustComeWithTheirTombstones() {
        Filing destruction = fixture("04-destruction-order");
        State state = replay.replay(List.of(SyntheticFilings.issue(), fixture("02-ownership-transfer"),
                SyntheticFilings.firstCorrection()));
        assertThrows(IllegalStateException.class, () -> replay.apply(state, destruction));
        assertThrows(IllegalArgumentException.class,
                () -> replay.destroy(state, destruction, tombstonesOf(destruction, SyntheticFilings.issue())));
    }

    @Test
    void writerHearsOpenedEndedAndDestroyedRows() {
        List<String> events = new ArrayList<>();
        fullReplay(new ProjectionWriter() {
            @Override
            public void opened(RowKind kind, HistoryRow row, Filing by) {
                events.add("opened " + kind.code() + " " + row.createdByFiling().substring(33) + " "
                        + row.validFrom());
            }

            @Override
            public void ended(RowKind kind, String rowId, Filing by, Instant validTo) {
                events.add("ended " + kind.code() + " " + rowId.substring(33) + " by " + by.id().substring(33)
                        + " " + validTo);
            }

            @Override
            public void destroyed(DestroyedRow row) {
                events.add("destroyed " + row.kind().code() + " " + row.entityId().substring(33) + " of "
                        + row.createdByFiling().substring(33));
            }
        });
        assertEquals(List.of(
                "opened asset 501 2026-05-04T16:00:00Z",
                "opened owner-group 501 2026-05-04T16:00:00Z",
                "opened entitlement 501 2026-05-04T16:00:00Z",
                "ended owner-group 301 by 502 2026-06-10T16:00:00Z",
                "ended entitlement 401 by 502 2026-06-10T16:00:00Z",
                "opened owner-group 502 2026-06-10T16:00:00Z",
                "opened entitlement 502 2026-06-10T16:00:00Z",
                "opened asset 503 2026-05-04T16:00:00Z",
                "opened owner-group 503 2026-05-04T16:00:00Z",
                "opened entitlement 503 2026-05-04T16:00:00Z",
                "opened entitlement 502 2026-06-10T16:00:00Z",
                "destroyed asset 201 of 501",
                "destroyed owner-group 301 of 501",
                "destroyed entitlement 401 of 501",
                "destroyed asset 201 of 503",
                "destroyed owner-group 301 of 503",
                "destroyed entitlement 401 of 503",
                "destroyed entitlement 401 of 502",
                "opened asset 505 2026-05-04T16:00:00Z",
                "opened owner-group 505 2026-05-04T16:00:00Z",
                "opened entitlement 505 2026-05-04T16:00:00Z",
                "opened entitlement 502 2026-06-10T16:00:00Z",
                "ended entitlement 401 by 506 2031-05-20T16:00:00Z",
                "opened entitlement 506 2031-05-20T16:00:00Z"), events);
    }

    private static String canonical(Object value) {
        return new String(Canonical.bytes(value), StandardCharsets.UTF_8);
    }
}
