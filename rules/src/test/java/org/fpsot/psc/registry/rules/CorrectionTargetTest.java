// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.rules.CorrectionCheck.Accepted;
import org.fpsot.psc.registry.rules.CorrectionCheck.Rejected;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * The target of a correction (REG-027; review focus 3 of the plan).
 */
class CorrectionTargetTest {

    private static final String DESTROYED_ISSUE = "019a1b2c-3d4e-7f05-8a05-000000000501";
    private static final String DESTROYED_CORRECTION = "019a1b2c-3d4e-7f05-8a05-000000000503";
    private static final Map<String, Tombstone> TOMBSTONES = Fixtures.chain().tombstones().stream()
            .collect(Collectors.toMap(Tombstone::filingId, Function.identity()));

    private final Filing transfer = Fixtures.filing("02-ownership-transfer");
    private final Filing renewal = Fixtures.filing("06-license-renewal");

    private static Filing correctionOf(String target) {
        return correctionOf(target, 5);
    }

    private static Filing correctionOf(String target, long sequence) {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/05-filing-correction.json");
        node.put("corrects", target);
        node.put("sequence", sequence);
        try {
            return Canonical.reader().treeToValue(node, Filing.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String reason(CorrectionCheck.Result result) {
        return assertInstanceOf(Rejected.class, result).reason();
    }

    @Test
    void lowerSequenceIsAccepted() {
        assertEquals(new Accepted(), CorrectionCheck.check(correctionOf(transfer.id()), Optional.of(transfer), TOMBSTONES));
    }

    @Test
    void higherSequenceIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(renewal.id()), Optional.of(renewal), TOMBSTONES));
        assertTrue(why.contains("lower sequence"), why);
    }

    @Test
    void itselfIsRejected() {
        Filing self = correctionOf("019a1b2c-3d4e-7f05-8a05-000000000505");
        assertInstanceOf(Rejected.class, CorrectionCheck.check(self, Optional.of(self), TOMBSTONES));
    }

    @Test
    void destroyedFilingWithATombstoneOfLowerSequenceIsAccepted() {
        // Fixture 05 corrects the issue that destruction 04 destroyed (REG-095).
        assertEquals(new Accepted(), CorrectionCheck.check(Fixtures.filing("05-filing-correction"), Optional.empty(),
                TOMBSTONES));
    }

    @Test
    void destroyedFilingWithATombstoneOfHigherSequenceIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(DESTROYED_CORRECTION, 2), Optional.empty(), TOMBSTONES));
        assertTrue(why.contains("lower sequence"), why);
    }

    @Test
    void equalSequenceIsRejected() {
        assertInstanceOf(Rejected.class,
                CorrectionCheck.check(correctionOf(transfer.id(), 2), Optional.of(transfer), TOMBSTONES));
    }

    @Test
    void unknownTargetIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf("019a1b2c-3d4e-7f05-8a05-000000000599"),
                Optional.empty(), TOMBSTONES));
        assertTrue(why.contains("not found"), why);
    }

    @Test
    void missingTargetIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(transfer.id()), Optional.empty(), Map.of()));
        assertTrue(why.contains("not found"), why);
    }

    @Test
    void targetMustBeTheNamedFiling() {
        assertInstanceOf(Rejected.class,
                CorrectionCheck.check(correctionOf(transfer.id()), Optional.of(renewal), Map.of()));
    }

    @Test
    void aFilingOfAnotherCategoryIsNoCorrection() {
        assertInstanceOf(Rejected.class, CorrectionCheck.check(transfer, Optional.of(renewal), Map.of()));
    }

    /** The transfer of the fixture with some slots changed, such as its status or its register. */
    private Filing transferWith(String slot, String value) {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/02-ownership-transfer.json");
        node.put(slot, value);
        try {
            return Canonical.reader().treeToValue(node, Filing.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void aFilingOfAnotherRegisterIsRejected() {
        // REG-040: the replay of a register takes its own filings only, so it could never apply this correction.
        Filing elsewhere = transferWith("registerCode", "other-register");
        String why = reason(CorrectionCheck.check(correctionOf(elsewhere.id()), Optional.of(elsewhere), TOMBSTONES));
        assertTrue(why.contains("register other-register"), why);
    }

    @Test
    void aRejectedFilingIsRejected() {
        // REG-040: a filing without the status completed never changes the replay, so neither may its correction.
        Filing rejected = transferWith("processingStatus", "rejected");
        String why = reason(CorrectionCheck.check(correctionOf(rejected.id()), Optional.of(rejected), TOMBSTONES));
        assertTrue(why.contains("rejected"), why);
    }

    @Test
    void aWithdrawnFilingIsRejected() {
        Filing withdrawn = transferWith("processingStatus", "withdrawn");
        String why = reason(CorrectionCheck.check(correctionOf(withdrawn.id()), Optional.of(withdrawn), TOMBSTONES));
        assertTrue(why.contains("withdrawn"), why);
    }

    @Test
    void aCorrectionOfACorrectionIsRejected() {
        // REG-027 is silent on a correction of a correction; the replay of REG-040 resolves one step only.
        Filing first = correctionOf(transfer.id(), 3);
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/05-filing-correction.json");
        node.put("id", "019a1b2c-3d4e-7f05-8a05-000000000509");
        node.put("corrects", first.id());
        node.put("sequence", 7);
        Filing second;
        try {
            second = Canonical.reader().treeToValue(node, Filing.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        String why = reason(CorrectionCheck.check(second, Optional.of(first), TOMBSTONES));
        assertTrue(why.contains("is itself a correction"), why);
    }

    @Test
    void theTombstoneOfACorrectionIsRejected() {
        // Fixture 03, a correction that destruction 04 destroyed, has sequence 3: below 5, but a correction.
        String why = reason(CorrectionCheck.check(correctionOf(DESTROYED_CORRECTION, 5), Optional.empty(), TOMBSTONES));
        assertTrue(why.contains("is itself a correction"), why);
    }

    @Test
    void aDestructionIsRejected() {
        Filing destruction = Fixtures.filing("04-destruction-order");
        String why = reason(CorrectionCheck.check(correctionOf(destruction.id(), 5), Optional.of(destruction),
                TOMBSTONES));
        assertTrue(why.contains("category destruction"), why);
    }

    @Test
    void correctionWithoutSequenceYetIsCheckedOnTheTargetOnly() throws JsonProcessingException {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/05-filing-correction.json");
        node.put("corrects", transfer.id());
        node.remove("sequence");
        node.put("processingStatus", "received");
        Filing pending = Canonical.reader().treeToValue(node, Filing.class);
        assertEquals(new Accepted(), CorrectionCheck.check(pending, Optional.of(transfer), Map.of()));
    }
}
