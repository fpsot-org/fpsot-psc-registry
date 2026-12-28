// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Set;

import org.fpsot.psc.registry.model.Filing;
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
    private static final Set<String> DESTROYED = Set.of(DESTROYED_ISSUE, "019a1b2c-3d4e-7f05-8a05-000000000503");

    private final Filing transfer = Fixtures.filing("02-ownership-transfer");
    private final Filing renewal = Fixtures.filing("06-license-renewal");

    private static Filing correctionOf(String target) {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/05-filing-correction.json");
        node.put("corrects", target);
        try {
            return Canonical.mapper().treeToValue(node, Filing.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String reason(CorrectionCheck.Result result) {
        return assertInstanceOf(Rejected.class, result).reason();
    }

    @Test
    void lowerSequenceIsAccepted() {
        assertEquals(new Accepted(), CorrectionCheck.check(correctionOf(transfer.id()), Optional.of(transfer), DESTROYED));
    }

    @Test
    void higherSequenceIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(renewal.id()), Optional.of(renewal), DESTROYED));
        assertTrue(why.contains("lower sequence"), why);
    }

    @Test
    void itselfIsRejected() {
        Filing self = correctionOf("019a1b2c-3d4e-7f05-8a05-000000000505");
        assertInstanceOf(Rejected.class, CorrectionCheck.check(self, Optional.of(self), DESTROYED));
    }

    @Test
    void destroyedFilingIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(DESTROYED_ISSUE), Optional.empty(), DESTROYED));
        assertTrue(why.contains("destroyed"), why);
    }

    @Test
    void missingTargetIsRejected() {
        String why = reason(CorrectionCheck.check(correctionOf(transfer.id()), Optional.empty(), Set.of()));
        assertTrue(why.contains("not found"), why);
    }

    @Test
    void targetMustBeTheNamedFiling() {
        assertInstanceOf(Rejected.class,
                CorrectionCheck.check(correctionOf(transfer.id()), Optional.of(renewal), Set.of()));
    }

    @Test
    void aFilingOfAnotherCategoryIsNoCorrection() {
        assertInstanceOf(Rejected.class, CorrectionCheck.check(transfer, Optional.of(renewal), Set.of()));
    }

    @Test
    void correctionWithoutSequenceYetIsCheckedOnTheTargetOnly() throws JsonProcessingException {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/05-filing-correction.json");
        node.put("corrects", transfer.id());
        node.remove("sequence");
        node.put("processingStatus", "received");
        Filing pending = Canonical.mapper().treeToValue(node, Filing.class);
        assertEquals(new Accepted(), CorrectionCheck.check(pending, Optional.of(transfer), Set.of()));
    }
}
