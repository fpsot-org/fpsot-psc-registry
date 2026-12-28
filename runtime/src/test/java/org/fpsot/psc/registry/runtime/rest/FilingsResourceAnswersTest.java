// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.model.AuthorityKind;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.rules.Canonical;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** The answers carry structured members, so that a remote client returns what the embedded service returns. */
class FilingsResourceAnswersTest {

    private static final String ID = "019a1b2c-3d4e-7f05-8a05-000000000502";
    private static final byte[] COMPLETE = "{\"target\":\"completed\"}"
            .getBytes(StandardCharsets.UTF_8);
    private static final byte[] WITHDRAW = "{}".getBytes(StandardCharsets.UTF_8);

    private final HttpHeaders headers = (HttpHeaders) Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[] { HttpHeaders.class }, (proxy, method, args) -> switch (method.getName()) {
                case "getAcceptableLanguages" -> List.of(Locale.ENGLISH);
                default -> throw new UnsupportedOperationException(method.getName());
            });

    private static FilingsResource answering(Object result) {
        FilingService service = (FilingService) Proxy.newProxyInstance(FilingsResourceAnswersTest.class
                .getClassLoader(), new Class<?>[] { FilingService.class }, (proxy, method, args) -> result);
        return new FilingsResource(service);
    }

    /** REG-025: an actor in the body is refused, with the member named and no text of the parser. */
    @Test
    void anActorInTheBodyIsAMalformedRequest() {
        Response completion = answering(null).complete(ID, "k",
                "{\"target\":\"completed\",\"actor\":{\"id\":\"o\"}}".getBytes(StandardCharsets.UTF_8), headers);
        org.junit.jupiter.api.Assertions.assertEquals(400, completion.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("actor", json(completion).path("field").asText());
        org.junit.jupiter.api.Assertions.assertEquals(ProblemMapper.UNREADABLE, json(completion).path("detail").asText());
        Response withdrawal = answering(null).withdraw(ID, "k",
                "{\"actor\":{\"id\":\"o\"}}".getBytes(StandardCharsets.UTF_8), headers);
        org.junit.jupiter.api.Assertions.assertEquals(400, withdrawal.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("actor", json(withdrawal).path("field").asText());
    }

    private static JsonNode json(Response r) {
        try {
            return Canonical.reader().readTree((byte[]) r.getEntity());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Filing rejectedFiling() {
        try (InputStream in = FilingsResourceAnswersTest.class.getClassLoader()
                .getResourceAsStream("fixtures/pleasure-craft/filings/02-ownership-transfer.json")) {
            ObjectNode tree = (ObjectNode) Canonical.reader().readTree(in);
            tree.put("processingStatus", "rejected");
            return Canonical.reader().treeToValue(tree, Filing.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] filingRequest() {
        return Canonical.bytes(FilingRequest.builder("pleasure-craft-licenses", "ownership-transfer",
                FilingCategory.CHANGE, Instant.parse("2026-06-10T16:00:00Z"),
                "019a1b2c-3d4e-7f01-8a01-000000000102",
                new FilingAuthority(AuthorityKind.fromCode("own-behalf"), null, null, null)).build());
    }

    @Test
    void aFinalStatusAndAnInvalidTransitionAreToldApartByTheirReason() {
        Response finalStatus = answering(new CompletionResult.Refused(RefusalReason.FINAL_STATUS, "done"))
                .complete(ID, "k", COMPLETE, headers);
        Response transition = answering(new CompletionResult.Refused(RefusalReason.INVALID_TRANSITION, "no"))
                .complete(ID, "k", COMPLETE, headers);
        assertEquals(409, finalStatus.getStatus());
        assertEquals("final-status", json(finalStatus).path("reason").asText());
        assertEquals(409, transition.getStatus());
        assertEquals("invalid-transition", json(transition).path("reason").asText());
    }

    @Test
    void aWithdrawalRefusalCarriesItsReason() {
        Response r = answering(new WithdrawResult.Refused(RefusalReason.NOT_FOUND, "no filing"))
                .withdraw(ID, "k", WITHDRAW, headers);
        assertEquals(404, r.getStatus());
        assertEquals("not-found", json(r).path("reason").asText());
    }

    @Test
    void aRejectionCarriesItsReasonBesideTheFiling() {
        Response r = answering(new CompletionResult.Rejected(rejectedFiling(), "the deadline bars it"))
                .complete(ID, "k", COMPLETE, headers);
        assertEquals(200, r.getStatus());
        assertEquals("the deadline bars it", json(r).path("rejectionReason").asText());
        assertEquals("rejected", json(r).path("processingStatus").asText());
    }

    @Test
    void anIdempotencyProblemOfASubmissionNamesTheFirstFiling() {
        Response conflict = answering(new SubmitResult.Conflict(ID)).submit("k", filingRequest(), headers);
        Response inFlight = answering(new SubmitResult.InFlight(ID)).submit("k", filingRequest(), headers);
        assertEquals(422, conflict.getStatus());
        assertEquals(ID, json(conflict).path("firstFilingId").asText());
        assertEquals(409, inFlight.getStatus());
        assertEquals(ID, json(inFlight).path("firstFilingId").asText());
    }
}
