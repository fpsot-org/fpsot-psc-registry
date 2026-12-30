// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegistryContainer;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import com.fasterxml.jackson.databind.node.ObjectNode;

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
    private State fullReplay() {
        Replay r = replay;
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
        State state = fullReplay();
        return compare(s -> state.snapshot(s.validAt(), s.recordedAt()));
    }

    @TestFactory
    Stream<DynamicTest> rebuildFromFilingsAndTombstonesEqualsTheSevenSnapshots() {
        State state = replay.replay(Fixtures.filings(), fixtureTombstones);
        return compare(s -> state.snapshot(s.validAt(), s.recordedAt()));
    }

    @Test
    void destructionLeavesTheTombstonesOfTheFixture() {
        State state = fullReplay();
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

    @TestFactory
    Stream<DynamicTest> versionsFilteredByValidAtGiveTheSnapshotRows() {
        State state = fullReplay();
        return IntStream.range(0, expected.size()).mapToObj(i -> DynamicTest.dynamicTest("versions of snapshot " + i,
                () -> {
                    StateSnapshot s = expected.get(i);
                    List<RowVersion> inForce = state.versions(s.recordedAt()).stream()
                            .filter(v -> !v.validFrom().isAfter(s.validAt())
                                    && (v.validTo() == null || s.validAt().isBefore(v.validTo())))
                            .toList();
                    StateSnapshot snap = state.snapshot(s.validAt(), s.recordedAt());
                    List<String> fromVersions = new ArrayList<>();
                    for (RowVersion v : inForce) {
                        fromVersions.add(v.row() == null
                                ? "destroyed " + canonical(new DestroyedRow(v.kind(), v.id(), v.createdByFiling()))
                                : v.kind().code() + " " + canonical(v.row()));
                    }
                    List<String> fromSnapshot = new ArrayList<>();
                    snap.assets().forEach(r -> fromSnapshot.add("asset " + canonical(r)));
                    snap.ownerGroups().forEach(r -> fromSnapshot.add("owner-group " + canonical(r)));
                    // The time state depends on validAt; a version holds none.
                    snap.entitlements().forEach(r -> fromSnapshot.add("entitlement "
                            + canonical(Canonical.withSlots(r, Collections.singletonMap("state", null)))));
                    snap.encumbrances().forEach(r -> fromSnapshot.add("encumbrance " + canonical(r)));
                    snap.destroyedRows().forEach(r -> fromSnapshot.add("destroyed " + canonical(r)));
                    fromVersions.sort(null);
                    fromSnapshot.sort(null);
                    assertEquals(fromSnapshot, fromVersions);
                }));
    }

    @Test
    void destroyRefusesATombstoneThatDoesNotMatchItsFiling() {
        Filing destruction = fixture("04-destruction-order");
        State state = replay.replay(List.of(SyntheticFilings.issue(), fixture("02-ownership-transfer"),
                SyntheticFilings.firstCorrection()));
        Tombstone issue = Replay.tombstone(SyntheticFilings.issue(), destruction.id(),
                commitments.get(SyntheticFilings.ISSUE_ID));
        Tombstone correction = Replay.tombstone(SyntheticFilings.firstCorrection(), destruction.id(),
                commitments.get(SyntheticFilings.FIRST_CORRECTION_ID));
        Tombstone wrongCompletion = new Tombstone(issue.filingId(), issue.registerCode(), issue.sequence(),
                issue.filingType(), issue.category(), issue.effectiveAt(), issue.completedAt().plusSeconds(1),
                issue.commitment(), issue.previousCommitment(), issue.opened(), issue.ended(),
                issue.destroyedByFiling(), issue.corrects(), issue.restated());
        Tombstone wrongEffective = new Tombstone(issue.filingId(), issue.registerCode(), issue.sequence(),
                issue.filingType(), issue.category(), issue.effectiveAt().minusSeconds(1), issue.completedAt(),
                issue.commitment(), issue.previousCommitment(), issue.opened(), issue.ended(),
                issue.destroyedByFiling(), issue.corrects(), issue.restated());
        Tombstone wrongOpened = new Tombstone(issue.filingId(), issue.registerCode(), issue.sequence(),
                issue.filingType(), issue.category(), issue.effectiveAt(), issue.completedAt(),
                issue.commitment(), issue.previousCommitment(), issue.opened().subList(0, 2), issue.ended(),
                issue.destroyedByFiling(), issue.corrects(), issue.restated());
        for (Tombstone bad : List.of(wrongCompletion, wrongEffective, wrongOpened)) {
            assertThrows(IllegalArgumentException.class,
                    () -> replay.destroy(state, destruction, List.of(bad, correction)));
        }
        replay.destroy(state, destruction, List.of(issue, correction));
    }

    @Test
    void aFilingThatIsNotCompletedMustStillBelongToTheRegister() throws Exception {
        State state = replay.replay(Fixtures.filings(), fixtureTombstones);
        ObjectNode tree = (ObjectNode) Canonical.reader().readTree(Canonical.bytes(fixture("06-license-renewal")));
        tree.put("id", "019a1b2c-3d4e-7f05-8a05-000000000598");
        tree.put("processingStatus", "in-progress");
        tree.put("registerCode", "other-register");
        tree.remove(List.of("sequence", "completedAt"));
        Filing foreign = Canonical.reader().treeToValue(tree, Filing.class);
        assertThrows(IllegalArgumentException.class, () -> replay.apply(state, foreign));
    }

    private static String canonical(Object value) {
        return new String(Canonical.bytes(value), StandardCharsets.UTF_8);
    }
}
