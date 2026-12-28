// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.Entitlement;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.OwnerGroup;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * The two time axes of a snapshot: {@code validAt} picks the versions in force, {@code recordedAt} picks the filings
 * the register knew (REG-040, REG-042, REG-027, REG-034).
 *
 * <p>
 * The live state holds the synthetic sequences 1 and 3 of {@link SyntheticFilings} and filing 02, before any
 * destruction, so the rows keep their values.
 */
class BitemporalQueryTest {

    private static final String ISSUE = SyntheticFilings.ISSUE_ID;
    private static final String TRANSFER = "019a1b2c-3d4e-7f05-8a05-000000000502";
    private static final String FIRST_CORRECTION = SyntheticFilings.FIRST_CORRECTION_ID;
    private static final String SECOND_CORRECTION = "019a1b2c-3d4e-7f05-8a05-000000000505";
    private static final Instant LATER = Instant.parse("2040-01-01T00:00:00Z");

    private final Replay replay = new Replay(TestResources.pack(),
            ZoneId.of(TestResources.pleasureCraft().timeZone()));

    private State live(Filing firstCorrection) {
        return replay.replay(List.of(SyntheticFilings.issue(), Fixtures.filing("02-ownership-transfer"),
                firstCorrection));
    }

    private State fixture() {
        return replay.replay(Fixtures.filings(), Fixtures.chain().tombstones());
    }

    private static Asset onlyAsset(StateSnapshot s) {
        assertEquals(1, s.assets().size(), () -> "assets: " + s.assets());
        return s.assets().get(0);
    }

    private static OwnerGroup onlyOwnerGroup(StateSnapshot s) {
        assertEquals(1, s.ownerGroups().size(), () -> "owner groups: " + s.ownerGroups());
        return s.ownerGroups().get(0);
    }

    private static Entitlement onlyEntitlement(StateSnapshot s) {
        assertEquals(1, s.entitlements().size(), () -> "entitlements: " + s.entitlements());
        return s.entitlements().get(0);
    }

    @Test
    void validAtBeforeTheFirstFilingGivesNoRow() {
        Instant before = Instant.parse("2026-05-04T15:59:59Z");
        for (State state : List.of(live(SyntheticFilings.firstCorrection()), fixture())) {
            StateSnapshot s = state.snapshot(before, LATER);
            assertTrue(s.assets().isEmpty() && s.ownerGroups().isEmpty() && s.entitlements().isEmpty()
                    && s.encumbrances().isEmpty() && s.destroyedRows().isEmpty(), s::toString);
            assertEquals(state.lastFilingSequence(), s.lastFilingSequence());
        }
    }

    @Test
    void recordedAtBeforeTheEmptyRegisterGivesNothing() {
        StateSnapshot s = fixture().snapshot(LATER, Instant.parse("2026-05-04T15:59:59Z"));
        assertEquals(0, s.lastFilingSequence());
        assertTrue(s.ownerGroups().isEmpty() && s.destroyedRows().isEmpty(), s::toString);
    }

    @Test
    void recordedAtBeforeCompletionShowsNothingOfTheFiling() {
        State state = live(SyntheticFilings.firstCorrection());
        Instant validAt = Instant.parse("2026-06-20T12:00:00Z");

        StateSnapshot before = state.snapshot(validAt, Instant.parse("2026-06-26T14:59:59Z"));
        assertEquals(1, before.lastFilingSequence());
        OwnerGroup group = onlyOwnerGroup(before);
        assertEquals(ISSUE, group.createdByFiling());
        assertNull(group.validTo(), "the transfer that ends it is not known yet");
        assertEquals(ISSUE, onlyEntitlement(before).createdByFiling());

        StateSnapshot at = state.snapshot(validAt, Instant.parse("2026-06-26T15:00:00Z"));
        assertEquals(2, at.lastFilingSequence());
        assertEquals(TRANSFER, onlyOwnerGroup(at).createdByFiling());
        assertEquals("019a1b2c-3d4e-7f03-8a03-000000000302", onlyOwnerGroup(at).id());
    }

    @Test
    void validToIsExcluded() {
        State state = live(SyntheticFilings.firstCorrection());
        Instant transfer = Instant.parse("2026-06-10T16:00:00Z");

        OwnerGroup ending = onlyOwnerGroup(state.snapshot(transfer.minusSeconds(1), LATER));
        assertEquals("019a1b2c-3d4e-7f03-8a03-000000000301", ending.id());
        assertEquals(transfer, ending.validTo());
        assertEquals(TRANSFER, ending.endedByFiling());

        OwnerGroup next = onlyOwnerGroup(state.snapshot(transfer, LATER));
        assertEquals("019a1b2c-3d4e-7f03-8a03-000000000302", next.id());
        assertEquals(transfer, next.validFrom());
    }

    @Test
    void correctionReplacesTheCorrectedFilingFromItsCompletionOn() {
        State state = live(SyntheticFilings.firstCorrection());
        Instant validAt = Instant.parse("2026-06-01T12:00:00Z");

        Asset before = onlyAsset(state.snapshot(validAt, Instant.parse("2026-07-15T14:59:59Z")));
        assertEquals(ISSUE, before.createdByFiling());
        assertEquals("EXA 12345 B626", before.identifiers().get(0).value());

        Asset after = onlyAsset(state.snapshot(validAt, Instant.parse("2026-07-15T15:00:00Z")));
        assertEquals(FIRST_CORRECTION, after.createdByFiling());
        assertEquals("EXA 12354 B626", after.identifiers().get(0).value());
        // The correction keeps the place of the issue: same start of validity.
        assertEquals(Instant.parse("2026-05-04T16:00:00Z"), after.validFrom());
    }

    @Test
    void correctionOfDestroyedContentRestoresTheRowFromItsCompletionOn() {
        State state = fixture();
        Instant validAt = Instant.parse("2026-06-20T12:00:00Z");

        StateSnapshot before = state.snapshot(validAt, Instant.parse("2026-08-06T14:59:59Z"));
        assertTrue(before.assets().isEmpty());
        assertTrue(before.destroyedRows().contains(new DestroyedRow(RowKind.ASSET,
                "019a1b2c-3d4e-7f02-8a02-000000000201", FIRST_CORRECTION)), before::toString);

        StateSnapshot after = state.snapshot(validAt, Instant.parse("2026-08-06T15:00:00Z"));
        assertTrue(after.destroyedRows().isEmpty(), after::toString);
        assertEquals(SECOND_CORRECTION, onlyAsset(after).createdByFiling());
    }

    @Test
    void restatementOfALaterVersionTakesEffectFromItsCompletionOn() {
        // REG-034: the first correction takes effect before the transfer, which completed first, so it restates
        // the entitlement that the transfer opened; here with another end of validity, to tell the two apart.
        State state = live(SyntheticFilings.firstCorrection("2031-06-11"));
        Instant validAt = Instant.parse("2026-06-20T12:00:00Z");

        Entitlement before = onlyEntitlement(state.snapshot(validAt, Instant.parse("2026-07-15T14:59:59Z")));
        assertEquals(LocalDate.parse("2031-06-10"), before.validity().end());

        Entitlement after = onlyEntitlement(state.snapshot(validAt, Instant.parse("2026-07-15T15:00:00Z")));
        assertEquals(LocalDate.parse("2031-06-11"), after.validity().end());
        assertEquals(TRANSFER, after.createdByFiling());
        assertEquals(Instant.parse("2026-06-10T16:00:00Z"), after.validFrom());
    }

    @Test
    void timeStateFollowsTheDateOfValidAtInTheRegisterZone() {
        State state = fixture();
        Instant recorded = LATER;
        // The renewed license ends on 2036-05-20; the register zone gives the date of each instant.
        assertEquals("active", onlyEntitlement(state.snapshot(Instant.parse("2036-05-19T12:00:00Z"), recorded))
                .state());
        assertEquals("expired", onlyEntitlement(state.snapshot(Instant.parse("2036-05-20T12:00:00Z"), recorded))
                .state());
        // 02:00 UTC on 2036-05-20 is still 2036-05-19 in the register zone: a UTC date would say expired.
        assertEquals("active", onlyEntitlement(state.snapshot(Instant.parse("2036-05-20T02:00:00Z"), recorded))
                .state());
    }

    @Test
    void aFilingThatIsNotCompletedChangesNothing() throws IOException {
        State state = fixture();
        ObjectNode tree = (ObjectNode) Canonical.reader().readTree(Canonical.bytes(Fixtures.filing("06-license-renewal")));
        tree.put("id", "019a1b2c-3d4e-7f05-8a05-000000000599");
        tree.put("processingStatus", "in-progress");
        tree.remove(List.of("sequence", "completedAt"));
        Filing pending = Canonical.reader().treeToValue(tree, Filing.class);
        assertSame(state, replay.apply(state, pending));
    }
}
