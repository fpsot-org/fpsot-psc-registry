// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.ws.rs.ProcessingException;

import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.Idempotent;
import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.ProblemTypes;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.RegistryUnavailableException;
import org.fpsot.psc.registry.api.SearchRequest;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** The remote adapter: its fault tolerance (CAP-503) and how it reads each answer of the REST API. */
class RemoteFilingServiceTest {

    private static final String FILING_ID = "019a1b2c-3d4e-7f05-8a05-000000000502";
    private static final IdempotencyKey KEY = new IdempotencyKey("key-1");

    private final FakeFilingClient client = new FakeFilingClient();
    private final RemoteFilingService service = new RemoteFilingService(client);

    private static Method remote(Method port) throws NoSuchMethodException {
        return RemoteFilingService.class.getMethod(port.getName(), port.getParameterTypes());
    }

    private static FilingRequest request() {
        return FilingRequest.builder("pleasure-craft-licenses", "ownership-transfer", FilingCategory.CHANGE,
                Instant.parse("2026-06-10T16:00:00Z"), "019a1b2c-3d4e-7f01-8a01-000000000102",
                ClientJson.read("{\"kind\":\"own-behalf\"}".getBytes(StandardCharsets.UTF_8),
                        FilingAuthority.class))
                .build();
    }

    private static byte[] filingWithStatus(String status) {
        ObjectNode tree = (ObjectNode) Fixtures.tree(Fixtures.filing("02-ownership-transfer"));
        tree.put("processingStatus", status);
        return Fixtures.bytes(tree);
    }

    private static byte[] rejectedWithReason(String reason) {
        ObjectNode tree = (ObjectNode) Fixtures.tree(filingWithStatus("rejected"));
        tree.put(ProblemMembers.REJECTION_REASON, reason);
        return Fixtures.bytes(tree);
    }

    private static JsonNode sent(FakeFilingClient.Call call) {
        return Fixtures.tree(call.body());
    }

    // --- Fault tolerance, read by reflection against the marks of the port ---

    @Test
    void everyOperationHasATimeoutAndACircuitBreaker() throws Exception {
        for (Method port : FilingService.class.getMethods()) {
            Method m = remote(port);
            assertNotNull(m.getAnnotation(Timeout.class), m + " has no @Timeout");
            assertNotNull(m.getAnnotation(CircuitBreaker.class), m + " has no @CircuitBreaker");
        }
    }

    @Test
    void onlyTheIdempotentOperationsAreRetried() throws Exception {
        int retried = 0;
        for (Method port : FilingService.class.getMethods()) {
            boolean idempotent = port.getAnnotation(Idempotent.class).value();
            Retry retry = remote(port).getAnnotation(Retry.class);
            assertEquals(idempotent, retry != null, port.getName() + ": @Retry must follow @Idempotent");
            retried += retry != null ? 1 : 0;
        }
        assertEquals(4, retried);
    }

    @Test
    void aProblemOfTheCallerNeitherRetriesNorOpensTheCircuit() throws Exception {
        for (Method port : FilingService.class.getMethods()) {
            Method m = remote(port);
            assertTrue(List.of(m.getAnnotation(CircuitBreaker.class).skipOn()).contains(RegistryProblemException.class),
                    m.getName());
            Retry retry = m.getAnnotation(Retry.class);
            if (retry != null) {
                assertTrue(List.of(retry.abortOn()).contains(RegistryProblemException.class), m.getName());
            }
        }
    }

    // --- submit ---

    @Test
    void submitSendsTheKeyAndTheCanonicalBodyAndReads201AsAccepted() {
        client.answer(FakeFilingClient.json(201, Fixtures.filing("02-ownership-transfer")));
        SubmitResult r = service.submit(request(), KEY);
        assertEquals(FILING_ID, assertInstanceOf(SubmitResult.Accepted.class, r).stored().id());
        assertEquals("key-1", client.last().key());
        JsonNode body = sent(client.last());
        assertEquals("change", body.path("category").asText());
        assertEquals("2026-06-10T16:00:00Z", body.path("effectiveAt").asText());
        assertTrue(body.path("parties").isMissingNode(), "an empty list is left out");
    }

    @Test
    void submit200IsADuplicate() {
        client.answer(FakeFilingClient.json(200, Fixtures.filing("02-ownership-transfer")));
        assertEquals(FILING_ID,
                assertInstanceOf(SubmitResult.Duplicate.class, service.submit(request(), KEY)).stored().id());
    }

    @Test
    void submit422WithAReusedKeyIsAConflictNamingTheFirstFiling() {
        client.answer(FakeFilingClient.problem(422, "idempotency-key-reused", "the key was used with another body",
                Map.of(ProblemMembers.FIRST_FILING_ID, FILING_ID)));
        assertEquals(FILING_ID,
                assertInstanceOf(SubmitResult.Conflict.class, service.submit(request(), KEY)).firstFilingId());
    }

    @Test
    void submit409IsInFlight() {
        client.answer(FakeFilingClient.problem(409, "idempotency-key-in-use", "still being submitted",
                Map.of(ProblemMembers.FIRST_FILING_ID, FILING_ID)));
        assertEquals(FILING_ID,
                assertInstanceOf(SubmitResult.InFlight.class, service.submit(request(), KEY)).firstFilingId());
    }

    @Test
    void theDetailIsNeverParsedForTheFirstFiling() {
        client.answer(FakeFilingClient.problem(409, "idempotency-key-in-use",
                "filing " + FILING_ID + " is still being submitted with this key"));
        assertEquals("",
                assertInstanceOf(SubmitResult.InFlight.class, service.submit(request(), KEY)).firstFilingId());
    }

    @Test
    void submit422ValidationIsInvalidWithTheBrokenRules() {
        client.answer(FakeFilingClient.problem(422, "validation-failed", "the filing breaks 2 rule(s)", "REG-1",
                "REG-2"));
        assertEquals(List.of("REG-1", "REG-2"),
                assertInstanceOf(SubmitResult.Invalid.class, service.submit(request(), KEY)).problems());
    }

    @Test
    void submit400ForAMissingKeyIsInvalid() {
        client.answer(FakeFilingClient.problem(400, "invalid-parameter", "the Idempotency-Key header is required"));
        assertEquals(List.of("the Idempotency-Key header is required"),
                assertInstanceOf(SubmitResult.Invalid.class, service.submit(request(), KEY)).problems());
    }

    @Test
    void aProblemThrownByTheDefaultMapperIsReadTheSameWay() {
        client.answerByThrowing(FakeFilingClient.problem(409, "idempotency-key-in-use", "in flight",
                Map.of(ProblemMembers.FIRST_FILING_ID, FILING_ID)));
        assertInstanceOf(SubmitResult.InFlight.class, service.submit(request(), KEY));
    }

    @Test
    void aServerFailureIsUnavailableSoThatItCanBeRetried() {
        client.answer(FakeFilingClient.problem(500, "internal-error", null));
        RegistryUnavailableException e = assertThrows(RegistryUnavailableException.class,
                () -> service.submit(request(), KEY));
        assertEquals(500, e.status());
    }

    @Test
    void aTransportFailureIsUnavailable() {
        ProcessingException refused = new ProcessingException("connection refused");
        client.answerByThrowing(refused);
        RegistryUnavailableException e = assertThrows(RegistryUnavailableException.class,
                () -> service.chain(new RegisterCode("pleasure-craft-licenses")));
        assertEquals(0, e.status());
        assertSame(refused, e.getCause());
    }

    @Test
    void aClientWithoutAnAddressIsUnavailable() {
        // The words of the Quarkus REST client when no quarkus.rest-client.registry.url is set.
        IllegalArgumentException noUrl = new IllegalArgumentException(
                "Unable to determine the proper baseUrl/baseUri. Consider registering using @RegisterRestClient");
        client.answerByThrowing(noUrl);
        RegistryUnavailableException e = assertThrows(RegistryUnavailableException.class,
                () -> service.chain(new RegisterCode("pleasure-craft-licenses")));
        assertEquals(0, e.status());
        assertSame(noUrl, e.getCause());
    }

    @Test
    void anotherIllegalArgumentOfTheClientIsNotTurnedIntoUnavailability() {
        IllegalArgumentException other = new IllegalArgumentException("some other client failure");
        client.answerByThrowing(other);
        assertSame(other, assertThrows(IllegalArgumentException.class,
                () -> service.chain(new RegisterCode("pleasure-craft-licenses"))));
    }

    @Test
    void aSubmissionWithoutAKeyOrARequestIsInvalidAndNeverSent() {
        assertInstanceOf(SubmitResult.Invalid.class, service.submit(request(), null));
        assertInstanceOf(SubmitResult.Invalid.class, service.submit(null, KEY));
        assertTrue(client.calls.isEmpty());
    }

    @Test
    void aBadArgumentIsNeverRetried() throws Exception {
        for (Method port : FilingService.class.getMethods()) {
            Retry retry = remote(port).getAnnotation(Retry.class);
            if (retry != null) {
                assertTrue(List.of(retry.abortOn()).containsAll(
                        List.of(NullPointerException.class, IllegalArgumentException.class)), port.getName());
            }
        }
    }

    @Test
    void theRestClientInterfaceIsPublic() {
        assertTrue(java.lang.reflect.Modifier.isPublic(FilingClient.class.getModifiers()));
    }

    // --- filing ---

    @Test
    void filingReadsAFilingATombstoneOrNothing() {
        client.answer(FakeFilingClient.json(200, Fixtures.filing("02-ownership-transfer")));
        Optional<FilingView> present = service.filing(new FilingId(FILING_ID));
        assertEquals(FILING_ID, assertInstanceOf(FilingView.Present.class, present.orElseThrow()).filing().id());
        assertEquals(List.of(FILING_ID), client.last().values());

        JsonNode tombstone = Fixtures.tree("chain.json").path("tombstones").get(0);
        client.answer(FakeFilingClient.json(200, Fixtures.bytes(tombstone)));
        FilingView destroyed = service.filing(new FilingId(tombstone.path("filingId").asText())).orElseThrow();
        assertEquals(tombstone.path("filingId").asText(),
                assertInstanceOf(FilingView.Destroyed.class, destroyed).tombstone().filingId());

        client.answer(FakeFilingClient.problem(404, "not-found", "no filing"));
        assertTrue(service.filing(new FilingId(FILING_ID)).isEmpty());
        client.answerByThrowing(FakeFilingClient.problem(404, "not-found", "no filing"));
        assertTrue(service.filing(new FilingId(FILING_ID)).isEmpty());
    }

    // --- complete and withdraw ---

    @Test
    void completeReadsCompletedAndRejected() {
        client.answer(FakeFilingClient.json(200, filingWithStatus("completed")));
        CompletionResult done = service.complete(new FilingId(FILING_ID), KEY,
                new CompletionRequest(ProcessingStatus.COMPLETED, null));
        assertInstanceOf(CompletionResult.Completed.class, done);
        assertEquals("key-1", client.last().key());
        assertEquals("completed", sent(client.last()).path("target").asText());
        // The actor travels in the Authorization header, never in the body (REG-025).
        assertTrue(sent(client.last()).path("actor").isMissingNode());

        client.answer(FakeFilingClient.json(200, rejectedWithReason("no proof of sale")));
        CompletionResult rejected = service.complete(new FilingId(FILING_ID), KEY,
                new CompletionRequest(ProcessingStatus.REJECTED, "no proof of sale"));
        assertEquals("no proof of sale", assertInstanceOf(CompletionResult.Rejected.class, rejected).reason());

        client.answer(FakeFilingClient.json(200, rejectedWithReason("the deadline bars it")));
        CompletionResult byRules = service.complete(new FilingId(FILING_ID), KEY,
                new CompletionRequest(ProcessingStatus.COMPLETED, null));
        assertEquals("the deadline bars it", assertInstanceOf(CompletionResult.Rejected.class, byRules).reason());
    }

    @Test
    void refusalsAreReadFromTheStatus() {
        CompletionRequest req = new CompletionRequest(ProcessingStatus.COMPLETED, null);
        client.answer(FakeFilingClient.problem(404, "not-found", "no filing",
                Map.of(ProblemMembers.REASON, "not-found")));
        assertEquals(RefusalReason.NOT_FOUND, refusal(service.complete(new FilingId(FILING_ID), KEY, req)));
        client.answer(FakeFilingClient.problem(403, "forbidden", "may not", Map.of(ProblemMembers.REASON, "forbidden")));
        assertEquals(RefusalReason.FORBIDDEN, refusal(service.complete(new FilingId(FILING_ID), KEY, req)));
        client.answer(FakeFilingClient.problem(409, "conflict", "cannot go",
                Map.of(ProblemMembers.REASON, "invalid-transition")));
        assertEquals(RefusalReason.INVALID_TRANSITION, refusal(service.complete(new FilingId(FILING_ID), KEY, req)));
        client.answer(FakeFilingClient.problem(409, "conflict", "already completed",
                Map.of(ProblemMembers.REASON, "final-status")));
        assertEquals(RefusalReason.FINAL_STATUS, refusal(service.complete(new FilingId(FILING_ID), KEY, req)));
        client.answer(FakeFilingClient.problem(409, "idempotency-key-in-use", "still running",
                Map.of(ProblemMembers.FIRST_FILING_ID, FILING_ID)));
        RegistryProblemException e = assertThrows(RegistryProblemException.class,
                () -> service.complete(new FilingId(FILING_ID), KEY, req));
        assertEquals("idempotency-key-in-use", e.type());
        assertEquals(409, e.status());
        assertEquals(Map.of(ProblemMembers.FIRST_FILING_ID, FILING_ID), e.members());
    }

    @Test
    void aProblemWithoutAReasonIsNoRefusal() {
        CompletionRequest req = new CompletionRequest(ProcessingStatus.COMPLETED, null);
        client.answer(FakeFilingClient.problem(404, "not-found", "no route"));
        assertEquals(404, assertThrows(RegistryProblemException.class,
                () -> service.complete(new FilingId(FILING_ID), KEY, req)).status());
    }

    private static RefusalReason refusal(CompletionResult r) {
        return assertInstanceOf(CompletionResult.Refused.class, r).reason();
    }

    @Test
    void withdrawSendsAnEmptyBodyAndReadsWithdrawnOrRefused() {
        client.answer(FakeFilingClient.json(200, filingWithStatus("withdrawn")));
        WithdrawResult r = service.withdraw(new FilingId(FILING_ID), KEY);
        assertInstanceOf(WithdrawResult.Withdrawn.class, r);
        assertEquals(0, sent(client.last()).size());
        assertEquals("key-1", client.last().key());

        client.answer(FakeFilingClient.problem(404, "not-found", "no filing",
                Map.of(ProblemMembers.REASON, "not-found")));
        assertEquals(RefusalReason.NOT_FOUND, assertInstanceOf(WithdrawResult.Refused.class,
                service.withdraw(new FilingId(FILING_ID), KEY)).reason());
    }

    @Test
    void aCallWithoutCredentialsToSendFailsAsUnavailable() {
        // The REST client wraps the refusal of AuthorizationPropagation; the port unwraps it.
        client.answerByThrowing(new jakarta.ws.rs.ProcessingException(new RegistryUnavailableException(0,
                AuthorizationPropagation.NO_CREDENTIALS, null)));
        RegistryUnavailableException e = assertThrows(RegistryUnavailableException.class,
                () -> service.chain(new RegisterCode("pleasure-craft-licenses")));
        assertEquals(AuthorizationPropagation.NO_CREDENTIALS, e.getMessage());
    }

    @Test
    void theIncomingAuthorizationIsSent() {
        AuthorizationPropagation propagation = new AuthorizationPropagation();
        jakarta.ws.rs.core.MultivaluedMap<String, String> incoming = new jakarta.ws.rs.core.MultivaluedHashMap<>();
        incoming.putSingle("Authorization", "Basic RVgtY2xlcms6eA==");
        incoming.putSingle("Cookie", "a=b");
        assertEquals(Map.of("Authorization", List.of("Basic RVgtY2xlcms6eA==")),
                propagation.update(incoming, new jakarta.ws.rs.core.MultivaluedHashMap<>()));
        RegistryUnavailableException e = assertThrows(RegistryUnavailableException.class,
                () -> propagation.update(new jakarta.ws.rs.core.MultivaluedHashMap<>(),
                        new jakarta.ws.rs.core.MultivaluedHashMap<>()));
        assertEquals(AuthorizationPropagation.NO_CREDENTIALS, e.getMessage());
    }

    // --- reads of a register ---

    @Test
    void snapshotSendsIsoInstantsAndReadsTheSnapshot() {
        JsonNode s = Fixtures.tree("snapshots.json").path("snapshots").get(0);
        client.answer(FakeFilingClient.json(200, Fixtures.bytes(s)));
        StateSnapshot snapshot = service.snapshot(new RegisterCode("pleasure-craft-licenses"),
                Instant.parse("2026-06-01T12:00:00Z"), null);
        assertEquals(s.path("lastFilingSequence").asLong(), snapshot.lastFilingSequence());
        assertEquals("2026-06-01T12:00:00Z", client.last().values().get(1));
        assertNull(client.last().values().get(2));
    }

    @Test
    void anUnknownRegisterIsAProblem() {
        client.answer(FakeFilingClient.problem(404, "not-found", "register x is not kept here"));
        RegistryProblemException e = assertThrows(RegistryProblemException.class,
                () -> service.chain(new RegisterCode("x")));
        assertEquals(404, e.status());
        assertEquals(ProblemTypes.NOT_FOUND, e.type());
    }

    @Test
    void chainReadsTheEntries() {
        JsonNode entries = Fixtures.tree("chain.json").path("chainEntries");
        client.answer(FakeFilingClient.json(200, Fixtures.bytes(entries)));
        List<ChainEntry> chain = service.chain(new RegisterCode("pleasure-craft-licenses"));
        assertEquals(entries.size(), chain.size());
        assertEquals(1, chain.get(0).sequence());
    }

    @Test
    void searchSendsTheModeAndKeysAndReadsTheRecord() {
        JsonNode record = Fixtures.tree("views.json").path("searchRecords").get(0);
        client.answer(FakeFilingClient.json(200, Fixtures.bytes(record)));
        SearchRecord r = service.search(new SearchRequest("pleasure-craft-licenses", "by-hull",
                Map.of("hull-id", "EXHULL0001"), null), KEY);
        assertEquals(record.path("id").asText(), r.id());
        assertEquals(List.of("pleasure-craft-licenses"), client.last().values());
        assertEquals("by-hull", sent(client.last()).path("mode").asText());
        assertEquals("EXHULL0001", sent(client.last()).path("keys").path("hull-id").asText());
        assertTrue(sent(client.last()).path("validAt").isMissingNode(), "a null member is left out");
        assertEquals("key-1", client.last().key());
    }

    @Test
    void aSearchThatBreaksARuleIsAnIllegalArgumentAsInTheEmbeddedMode() {
        client.answer(FakeFilingClient.problem(422, "validation-failed", "search mode by-hull needs the key x"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.search(new SearchRequest("pleasure-craft-licenses", "by-hull", Map.of("x", "y"), null),
                        KEY));
        assertEquals("search mode by-hull needs the key x", e.getMessage());
    }

    @Test
    void extractSendsTheRequestAndReadsThe201() {
        JsonNode x = Fixtures.tree("views.json").path("extracts").get(0);
        client.answer(FakeFilingClient.json(201, Fixtures.bytes(x)));
        Extract extract = service.extract(new ExtractRequest("pleasure-craft-licenses", "certified-extract",
                List.of(ClientJson.read(Fixtures.bytes(x.path("subjects").get(0)), RowReference.class)),
                VisibilityClass.fromCode("agency"), "enforcement-officers",
                Instant.parse("2026-08-10T15:00:00Z"), Instant.parse("2026-08-10T15:00:00Z")), KEY);
        assertEquals(x.path("id").asText(), extract.id());
        JsonNode body = sent(client.last());
        assertEquals("agency", body.path("view").asText());
        assertEquals("certified-extract", body.path("extractType").asText());
        assertTrue(body.path("registerCode").isMissingNode(), "the register is in the path");
        assertEquals(x.path("subjects"), body.path("subjects"));
    }
}
