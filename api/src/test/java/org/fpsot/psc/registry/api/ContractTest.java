// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.fpsot.psc.registry.event.RegistryEvent;
import org.fpsot.psc.registry.model.AuthorityKind;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingParty;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/**
 * Tests the idempotency marks of the ports and the checks of the request and result records.
 */
class ContractTest {

    private static final Actor REGISTRAR = new Actor("acct-registrar", Set.of("registrar"));

    @Test
    void theFilingServiceMarksEachOperation() {
        Map<String, Boolean> marks = new TreeMap<>();
        for (Method method : FilingService.class.getDeclaredMethods()) {
            marks.put(method.getName(), method.getAnnotation(Idempotent.class).value());
        }

        assertEquals(Map.of("submit", true, "filing", true, "snapshot", true, "chain", true, "complete", false,
                "withdraw", false, "search", false, "extract", false), marks);
    }

    @Test
    void eachNonIdempotentOperationTakesAKey() {
        for (Method method : FilingService.class.getDeclaredMethods()) {
            if (!method.getAnnotation(Idempotent.class).value()) {
                assertTrue(Arrays.asList(method.getParameterTypes()).contains(IdempotencyKey.class), method.getName());
            }
        }
    }

    @Test
    void theWritesOfTheInternalPortsAreNotIdempotent() throws NoSuchMethodException {
        for (Method method : new Method[] { DecisionService.class.getMethod("decide", DecisionRequest.class),
                SealAndLog.class.getMethod("seal", String.class, byte[].class),
                EventPublisher.class.getMethod("publish", RegistryEvent.class) }) {
            assertFalse(method.getAnnotation(Idempotent.class).value(), method.getName());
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
    void aCompletionAsksForCompletedOrRejectedAndARejectionForAReason() {
        assertThrows(IllegalArgumentException.class,
                () -> new CompletionRequest(ProcessingStatus.IN_PROGRESS, REGISTRAR, null));
        assertThrows(IllegalArgumentException.class,
                () -> new CompletionRequest(ProcessingStatus.WITHDRAWN, REGISTRAR, null));
        assertThrows(IllegalArgumentException.class,
                () -> new CompletionRequest(ProcessingStatus.REJECTED, REGISTRAR, " "));
        assertThrows(NullPointerException.class, () -> new CompletionRequest(ProcessingStatus.COMPLETED, null, null));
        assertEquals(REGISTRAR, new CompletionRequest(ProcessingStatus.COMPLETED, REGISTRAR, null).actor());
    }

    @Test
    void aRefusalCarriesAReasonAndAMessage() {
        CompletionResult.Refused completion = new CompletionResult.Refused(RefusalReason.FINAL_STATUS, "completed");
        WithdrawResult.Refused withdrawal = new WithdrawResult.Refused(RefusalReason.NOT_FOUND, "no such filing");

        assertEquals(RefusalReason.FINAL_STATUS, completion.reason());
        assertEquals(RefusalReason.NOT_FOUND, withdrawal.reason());
        assertEquals(List.of(RefusalReason.NOT_FOUND, RefusalReason.FINAL_STATUS, RefusalReason.FORBIDDEN,
                RefusalReason.INVALID_TRANSITION), List.of(RefusalReason.values()));
        assertThrows(NullPointerException.class, () -> new CompletionResult.Refused(null, "x"));
    }

    @Test
    void theBuilderFillsTheCommonCase() {
        FilingAuthority ownBehalf = new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null, null);
        FilingRequest request = FilingRequest
                .builder("pleasure-craft-licenses", "ownership-transfer", FilingCategory.CHANGE,
                        Instant.parse("2026-06-10T16:00:00Z"), "acct-3e90b5", "019a1b2c-3d4e-7f01-8a01-000000000102",
                        ownBehalf)
                .id("019a1b2c-3d4e-7f05-8a05-000000000502")
                .parties(List.of(new FilingParty("019a1b2c-3d4e-7f01-8a01-000000000102", "new-owner")))
                .transferCause("sale")
                .build();

        assertEquals("019a1b2c-3d4e-7f05-8a05-000000000502", request.id());
        assertEquals("sale", request.transferCause());
        assertEquals(1, request.parties().size());
        assertEquals(List.of(), request.evidence());
        assertEquals(null, request.processingStatus());
    }

    @Test
    void aClientIdIsAUuidVersion7() {
        FilingAuthority ownBehalf = new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null, null);
        FilingRequest.Builder builder = FilingRequest.builder("pleasure-craft-licenses", "ownership-transfer",
                FilingCategory.CHANGE, Instant.parse("2026-06-10T16:00:00Z"), "acct-3e90b5",
                "019a1b2c-3d4e-7f01-8a01-000000000102", ownBehalf);

        assertThrows(IllegalArgumentException.class,
                () -> builder.id("019a1b2c-3d4e-4f05-8a05-000000000502").build());
    }

    @Test
    void aSealKeepsItsOwnCopyOfTheSaltAndNeverPrintsIt() {
        byte[] salt = new byte[32];
        Arrays.fill(salt, (byte) 0x5a);
        Seal seal = new Seal(salt, "ab", "1");
        salt[0] = 1;

        byte[] expected = new byte[32];
        Arrays.fill(expected, (byte) 0x5a);
        assertArrayEquals(expected, seal.salt());
        assertNotSame(seal.salt(), seal.salt());
        assertEquals(new Seal(expected, "ab", "1"), seal);
        assertFalse(seal.toString().contains(HexFormat.of().formatHex(expected)));
        assertFalse(seal.toString().contains("5a5a"));
        assertThrows(IllegalArgumentException.class, () -> new Seal(Arrays.copyOf(salt, 31), "ab", "1"));
    }
}
