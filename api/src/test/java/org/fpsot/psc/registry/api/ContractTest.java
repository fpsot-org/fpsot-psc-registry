// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/**
 * Tests the values of the idempotency marks and the checks of the request records.
 */
class ContractTest {

    @Test
    void onlySubmitIsIdempotentAmongTheWritesOfTheFilingService() {
        Map<String, Boolean> marks = new TreeMap<>();
        for (Method method : FilingService.class.getDeclaredMethods()) {
            Idempotent mark = method.getAnnotation(Idempotent.class);
            if (mark != null) {
                marks.put(method.getName(), mark.value());
            }
        }

        assertEquals(Map.of("submit", true, "complete", false, "withdraw", false), marks);
    }

    @Test
    void theWritesOfTheOtherPortsAreNotIdempotent() throws NoSuchMethodException {
        for (Method method : new Method[] { DecisionService.class.getMethod("decide", DecisionRequest.class),
                SealAndLog.class.getMethod("seal", String.class, byte[].class),
                EventPublisher.class.getMethod("publish", org.fpsot.psc.registry.event.RegistryEvent.class) }) {
            assertEquals(false, method.getAnnotation(Idempotent.class).value(), method.getName());
        }
    }

    @Test
    void anIdempotencyKeyIsNotBlankAndAtMost255Characters() {
        assertEquals(255, new IdempotencyKey("k".repeat(255)).value().length());
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyKey("k".repeat(256)));
        assertThrows(IllegalArgumentException.class, () -> new IdempotencyKey(" "));
        assertThrows(NullPointerException.class, () -> new IdempotencyKey(null));
    }

    @Test
    void idsAndCodesFollowTheSpecificationPatterns() {
        new FilingId("019a1b2c-3d4e-7f05-8a05-000000000502");
        new RegisterCode("pleasure-craft-licenses");
        assertThrows(IllegalArgumentException.class, () -> new FilingId("EX-1"));
        assertThrows(IllegalArgumentException.class, () -> new RegisterCode("Pleasure_Craft"));
    }

    @Test
    void aCompletionAsksForAFinalStatusAndARejectionForAReason() {
        assertThrows(IllegalArgumentException.class,
                () -> new CompletionRequest(ProcessingStatus.IN_PROGRESS, "acct-registrar", null));
        assertThrows(IllegalArgumentException.class,
                () -> new CompletionRequest(ProcessingStatus.REJECTED, "acct-registrar", " "));
        new CompletionRequest(ProcessingStatus.COMPLETED, "acct-registrar", null);
    }

    @Test
    void aSealKeepsItsOwnCopyOfTheSalt() {
        byte[] salt = new byte[32];
        Seal seal = new Seal(salt, "ab", "1");
        salt[0] = 1;

        assertArrayEquals(new byte[32], seal.salt());
        assertNotSame(seal.salt(), seal.salt());
        assertEquals(new Seal(new byte[32], "ab", "1"), seal);
        assertThrows(IllegalArgumentException.class, () -> new Seal(Arrays.copyOf(salt, 31), "ab", "1"));
    }
}
