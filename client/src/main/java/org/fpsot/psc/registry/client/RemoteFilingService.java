// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.IdempotencyKey;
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
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.arc.properties.IfBuildProperty;

/**
 * The filing service of a registry that runs in another process: the remote adapter of the remote mode (CAP-501,
 * CAP-502).
 *
 * <p>
 * Every operation calls the REST API of the registry through {@link FilingClient}, with a timeout and a circuit
 * breaker. Only the operations marked {@code @Idempotent(true)} are retried; a retried submission sends the same
 * idempotency key again, so the registry answers the first filing (CAP-503). A problem of the request, such as an
 * unknown register, is a {@link RegistryProblemException}; it is neither retried nor counted by the circuit breaker. A
 * failure of the registry or of the transport is a {@link RegistryUnavailableException}. The exceptions of
 * MicroProfile Fault Tolerance reach the caller unwrapped: a {@code TimeoutException} when a call outlasts its timeout,
 * and a {@code CircuitBreakerOpenException} while the circuit is open.
 *
 * <p>
 * Each call sends the {@code Authorization} header of the incoming request, through
 * {@link AuthorizationPropagation}: the registry takes the actor from that identity (REG-025). A call outside a request
 * fails with a {@link RegistryUnavailableException}.
 *
 * <p>
 * The assembly configures the client under the key {@code registry}:
 *
 * <pre>
 * quarkus.rest-client.registry.url=https://registry.example.org
 * quarkus.rest-client.registry.connect-timeout=15000
 * quarkus.rest-client.registry.read-timeout=30000
 * quarkus.rest-client.registry.disable-default-mapper=true
 * %prod.quarkus.rest-client.registry.verify-host=true
 * </pre>
 *
 * <p>
 * The timeout of each call ({@value #CALL_TIMEOUT_SECONDS} seconds) is a backstop above the connect and read timeouts
 * of the client. MicroProfile Fault Tolerance keys, such as
 * {@code org.fpsot.psc.registry.client.RemoteFilingService/submit/Timeout/value}, change it per operation.
 */
@ApplicationScoped
@Typed(RemoteFilingService.class)
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "remote")
public class RemoteFilingService implements FilingService {

    /** The timeout of one call, in seconds: above the connect timeout plus the read timeout of the client. */
    static final long CALL_TIMEOUT_SECONDS = 50;

    private static final Logger LOG = Logger.getLogger(RemoteFilingService.class);
    private static final TypeReference<List<ChainEntry>> CHAIN = new TypeReference<>() {
    };

    /** The start of the message of the Quarkus REST client when it has no address. */
    static final String NO_ADDRESS = "Unable to determine the proper baseUrl/baseUri";

    private final FilingClient client;

    RemoteFilingService(@RestClient FilingClient client) {
        this.client = client;
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    @Retry(maxRetries = 2, delay = 200, jitter = 100, abortOn = { RegistryProblemException.class,
            IllegalArgumentException.class, NullPointerException.class })
    public SubmitResult submit(FilingRequest request, IdempotencyKey key) {
        // The same answers as the embedded service, before anything is sent.
        if (key == null) {
            return new SubmitResult.Invalid(List.of("the Idempotency-Key header is required (CAP-503)"));
        }
        if (request == null) {
            return new SubmitResult.Invalid(List.of("a filing request is required"));
        }
        byte[] body = ClientJson.write(request);
        Answer a = call(() -> client.submit(key.value(), body));
        return switch (a.status()) {
            case 201 -> new SubmitResult.Accepted(a.read(Filing.class));
            case 200 -> new SubmitResult.Duplicate(a.read(Filing.class));
            case 400 -> new SubmitResult.Invalid(a.messages());
            case 409 -> a.is(ProblemTypes.IDEMPOTENCY_KEY_IN_USE) ? new SubmitResult.InFlight(a.filingId())
                    : a.unexpected();
            case 422 -> a.is(ProblemTypes.IDEMPOTENCY_KEY_REUSED) ? new SubmitResult.Conflict(a.filingId())
                    : new SubmitResult.Invalid(a.messages());
            default -> a.unexpected();
        };
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    public CompletionResult complete(FilingId filingId, IdempotencyKey key, CompletionRequest request) {
        byte[] body = ClientJson.write(request);
        Answer a = call(() -> client.complete(filingId.value(), key.value(), body));
        if (a.status() == 200) {
            Filing filing = a.read(Filing.class);
            if (filing.processingStatus() == ProcessingStatus.REJECTED) {
                // The body is the filing plus the reason of the rejection, which the rules may have decided.
                return new CompletionResult.Rejected(filing,
                        a.tree().path(ProblemMembers.REJECTION_REASON).asText("rejected"));
            }
            return new CompletionResult.Completed(filing);
        }
        RefusalReason reason = a.refusal();
        return new CompletionResult.Refused(reason, a.detail());
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    public WithdrawResult withdraw(FilingId filingId, IdempotencyKey key) {
        // The actor is the identity of the request, which the Authorization header carries (REG-025).
        byte[] body = ClientJson.write(Map.of());
        Answer a = call(() -> client.withdraw(filingId.value(), key.value(), body));
        if (a.status() == 200) {
            return new WithdrawResult.Withdrawn(a.read(Filing.class));
        }
        RefusalReason reason = a.refusal();
        return new WithdrawResult.Refused(reason, a.detail());
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    @Retry(maxRetries = 2, delay = 200, jitter = 100, abortOn = { RegistryProblemException.class,
            IllegalArgumentException.class, NullPointerException.class })
    public Optional<FilingView> filing(FilingId filingId) {
        Answer a = call(() -> client.filing(filingId.value()));
        return switch (a.status()) {
            case 200 -> Optional.of(a.tree().has("destroyedByFiling")
                    ? new FilingView.Destroyed(a.read(Tombstone.class))
                    : new FilingView.Present(a.read(Filing.class)));
            case 404 -> Optional.empty();
            default -> a.unexpected();
        };
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    @Retry(maxRetries = 2, delay = 200, jitter = 100, abortOn = { RegistryProblemException.class,
            IllegalArgumentException.class, NullPointerException.class })
    public StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt) {
        Answer a = call(() -> client.snapshot(registerCode.value(), iso(validAt), iso(recordedAt)));
        return a.status() == 200 ? a.read(StateSnapshot.class) : a.unexpected();
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    @Retry(maxRetries = 2, delay = 200, jitter = 100, abortOn = { RegistryProblemException.class,
            IllegalArgumentException.class, NullPointerException.class })
    public List<ChainEntry> chain(RegisterCode registerCode) {
        Answer a = call(() -> client.chain(registerCode.value()));
        return a.status() == 200 ? List.copyOf(ClientJson.read(a.body(), CHAIN)) : a.unexpected();
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    public SearchRecord search(SearchRequest request, IdempotencyKey key) {
        Map<String, Object> body = new LinkedHashMap<>();
        put(body, "mode", request.mode());
        put(body, "keys", request.keys());
        put(body, "validAt", request.validAt());
        byte[] bytes = ClientJson.write(body);
        Answer a = call(() -> client.search(request.registerCode(), key.value(), bytes));
        return a.status() == 200 ? a.read(SearchRecord.class) : a.unexpected();
    }

    @Override
    @Timeout(value = CALL_TIMEOUT_SECONDS, unit = ChronoUnit.SECONDS)
    @CircuitBreaker(skipOn = { RegistryProblemException.class, IllegalArgumentException.class,
            NullPointerException.class })
    public Extract extract(ExtractRequest request, IdempotencyKey key) {
        Map<String, Object> body = new LinkedHashMap<>();
        put(body, "extractType", request.extractType());
        put(body, "subjects", request.subjects());
        put(body, "view", request.view());
        put(body, "accessPolicy", request.accessPolicy());
        put(body, "validAt", request.validAt());
        put(body, "recordedAt", request.recordedAt());
        byte[] bytes = ClientJson.write(body);
        Answer a = call(() -> client.extract(request.registerCode(), key.value(), bytes));
        return a.status() == 201 || a.status() == 200 ? a.read(Extract.class) : a.unexpected();
    }

    /** Puts a member of a body; a {@code null} value is left out, as in every body of the API. */
    private static void put(Map<String, Object> body, String name, Object value) {
        if (value != null) {
            body.put(name, value);
        }
    }

    private static String iso(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    /**
     * Makes a call and keeps the status and the body of its answer.
     *
     * <p>
     * The default exception mapper of the REST client throws for a status of 400 or more; the response of that
     * exception is read the same way, so the adapter works with the mapper on or off. A status of 500 or more is a
     * failure of the registry.
     */
    private static Answer call(Supplier<Response> call) {
        Response response;
        try {
            response = call.get();
        } catch (RegistryUnavailableException e) {
            // No credentials to send: AuthorizationPropagation refused the call before it left.
            throw e;
        } catch (ProcessingException e) {
            if (e.getCause() instanceof RegistryUnavailableException unavailable) {
                throw unavailable;
            }
            // The transport failed: a refused connection, a reset, a read timeout of the client.
            throw new RegistryUnavailableException(0, "the registry cannot be reached: " + e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            // The client could not be built without quarkus.rest-client.registry.url. Any other failure is not ours.
            if (e.getMessage() == null || !e.getMessage().startsWith(NO_ADDRESS)) {
                throw e;
            }
            throw new RegistryUnavailableException(0, "the registry client is not configured: " + e.getMessage(), e);
        } catch (WebApplicationException e) {
            response = e.getResponse();
            if (response == null) {
                throw new RegistryUnavailableException(0, "the registry gave no answer", e);
            }
        }
        try {
            int status = response.getStatus();
            byte[] body = response.hasEntity() ? response.readEntity(byte[].class) : new byte[0];
            Answer answer = new Answer(status, body);
            if (status >= 500) {
                LOG.debugf("the registry failed with %d: %s", status, answer.detail());
                throw new RegistryUnavailableException(status,
                        "the registry failed with " + status + (answer.type() == null ? "" : " " + answer.type()),
                        null);
            }
            return answer;
        } finally {
            response.close();
        }
    }

    /** The status and the body of an answer, and the problem that it may hold; the body is parsed once. */
    private static final class Answer {

        private final int status;
        private final byte[] body;
        private JsonNode tree;

        Answer(int status, byte[] body) {
            this.status = status;
            this.body = body;
        }

        int status() {
            return status;
        }

        byte[] body() {
            return body;
        }

        <T> T read(Class<T> type) {
            return ClientJson.read(body, type);
        }

        JsonNode tree() {
            if (tree == null) {
                tree = ClientJson.tree(body);
            }
            return tree;
        }

        /** The structured members of the problem that the port defines: the reason and the first filing. */
        Map<String, Object> members() {
            Map<String, Object> members = new LinkedHashMap<>();
            for (String name : List.of(ProblemMembers.REASON, ProblemMembers.FIRST_FILING_ID)) {
                JsonNode value = tree().path(name);
                if (value.isTextual()) {
                    members.put(name, value.asText());
                }
            }
            return members;
        }

        /** The name of the shared problem type, or {@code null}. */
        String type() {
            return ProblemTypes.name(tree().path("type").asText(null));
        }

        boolean is(String problemType) {
            return problemType.equals(type());
        }

        String detail() {
            JsonNode problem = tree();
            String detail = problem.path("detail").asText(null);
            return detail != null ? detail : problem.path("title").asText("the registry answered " + status);
        }

        List<String> errors() {
            List<String> errors = new ArrayList<>();
            tree().path(ProblemMembers.ERRORS).forEach(e -> errors.add(e.asText()));
            return errors;
        }

        /** The broken rules of a problem, or its detail when it lists none. */
        List<String> messages() {
            List<String> errors = errors();
            return errors.isEmpty() ? List.of(detail()) : errors;
        }

        /** The member {@link ProblemMembers#FIRST_FILING_ID} of an idempotency problem, or an empty string. */
        String filingId() {
            return tree().path(ProblemMembers.FIRST_FILING_ID).asText("");
        }

        /**
         * The refusal of a completion or a withdrawal, from the member {@link ProblemMembers#REASON}. A 409
         * {@code conflict} is a final status or an invalid transition; only the member tells them apart.
         */
        RefusalReason refusal() {
            boolean refusal = switch (status) {
                case 404 -> is(ProblemTypes.NOT_FOUND);
                case 403 -> is(ProblemTypes.FORBIDDEN);
                case 409 -> is(ProblemTypes.CONFLICT);
                default -> false;
            };
            String code = tree().path(ProblemMembers.REASON).asText(null);
            if (!refusal || code == null) {
                return unexpected();
            }
            try {
                return RefusalReason.fromCode(code);
            } catch (IllegalArgumentException e) {
                throw new RegistryUnavailableException(status, "the registry answered an unknown refusal " + code, e);
            }
        }

        /** Throws the problem of an answer that the operation has no result for. */
        <T> T unexpected() {
            if (status == 422 && is(ProblemTypes.VALIDATION_FAILED)) {
                throw new IllegalArgumentException(detail());
            }
            if (status >= 400) {
                throw new RegistryProblemException(status, type(), detail(), errors(), members());
            }
            throw new RegistryUnavailableException(status, "the registry answered an unexpected " + status, null);
        }
    }
}
