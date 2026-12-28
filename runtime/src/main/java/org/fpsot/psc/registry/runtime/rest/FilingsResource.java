// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.extensions.Extension;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.security.Authenticated;

/** The filings of the registers: submission, reading, completion and withdrawal (REG-104: no DELETE). */
@Authenticated
@Path("/registry/v1/filings")
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class FilingsResource {

    /** The base path of a filing, for the Location header. */
    static final String BASE = "/registry/v1/filings/";

    private final FilingService filings;

    /** Reads a filing id from the path; a value that is not a lowercase UUID names no filing. */
    private static Optional<FilingId> id(String value) {
        try {
            return Optional.of(new FilingId(value));
        } catch (IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static Response unknown(String filingId, HttpHeaders headers) {
        return ProblemMapper.problem(Problem.NOT_FOUND, "no filing " + filingId, List.of(),
                headers.getAcceptableLanguages());
    }

    FilingsResource(FilingService filings) {
        this.filings = filings;
    }

    /**
     * Submits a filing, which the register stores as received.
     *
     * @param key the idempotency key
     * @param body the filing request
     * @param headers the headers of the request
     * @return 201 with the stored filing, 200 for a replay, or a problem
     */
    @POST
    @IdempotencyKeyRequired
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Submit a filing")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response submit(@HeaderParam(IdempotencyFilter.HEADER) String key, byte[] body,
            @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            SubmitResult r = filings.submit(Bodies.read(body, FilingRequest.class), new IdempotencyKey(key));
            List<java.util.Locale> languages = headers.getAcceptableLanguages();
            return switch (r) {
                case SubmitResult.Accepted a -> Bodies.created(URI.create(BASE + a.stored().id()), a.stored());
                case SubmitResult.Duplicate d -> Bodies.ok(d.stored());
                case SubmitResult.Conflict c -> ProblemMapper.problem(Problem.IDEMPOTENCY_KEY_REUSED,
                        "the key was used for filing " + c.firstFilingId() + " with another body", List.of(),
                        Map.of(ProblemMembers.FIRST_FILING_ID, c.firstFilingId()), languages);
                case SubmitResult.InFlight f -> ProblemMapper.problem(Problem.IDEMPOTENCY_KEY_IN_USE,
                        "filing " + f.firstFilingId() + " is still being submitted with this key", List.of(),
                        Map.of(ProblemMembers.FIRST_FILING_ID, f.firstFilingId()), languages);
                case SubmitResult.Invalid i -> ProblemMapper.problem(Problem.VALIDATION_FAILED,
                        "the filing breaks " + i.problems().size() + " rule(s)", i.problems(), languages);
            };
        });
    }

    /**
     * Returns a filing, or the tombstone of a destroyed filing.
     *
     * @param filingId the filing id
     * @param headers the headers of the request
     * @return 200 with the filing or the tombstone, or 404
     */
    @GET
    @Path("/{filingId}")
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Read a filing or its tombstone")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response filing(@PathParam("filingId") String filingId, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Optional<FilingId> id = id(filingId);
            if (id.isEmpty()) {
                return unknown(filingId, headers);
            }
            Optional<FilingView> view = filings.filing(id.get());
            if (view.isEmpty()) {
                return unknown(filingId, headers);
            }
            return switch (view.get()) {
                case FilingView.Present p -> Bodies.ok(p.filing());
                case FilingView.Destroyed d -> Bodies.ok(d.tombstone());
            };
        });
    }

    /**
     * Completes or rejects a filing: the register computes, seals, logs and emits.
     *
     * @param filingId the filing id
     * @param key the idempotency key
     * @param body the target status and the reason of a rejection; the actor is the identity of the request
     * @param headers the headers of the request
     * @return 200 with the filing, or a problem
     */
    @POST
    @Path("/{filingId}/completions")
    @IdempotencyKeyRequired
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Complete or reject a filing")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response complete(@PathParam("filingId") String filingId,
            @HeaderParam(IdempotencyFilter.HEADER) String key, byte[] body, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Optional<FilingId> id = id(filingId);
            if (id.isEmpty()) {
                return unknown(filingId, headers);
            }
            CompletionResult r = filings.complete(id.get(), new IdempotencyKey(key),
                    Bodies.read(body, CompletionRequest.class));
            return switch (r) {
                case CompletionResult.Completed c -> Bodies.ok(c.filing());
                case CompletionResult.Rejected j -> Bodies.ok(Bodies.with(j.filing(),
                        ProblemMembers.REJECTION_REASON, j.reason()));
                case CompletionResult.Refused f -> ProblemMapper.problem(ProblemMapper.of(f.reason()), f.message(),
                        List.of(), ProblemMapper.members(f.reason()), headers.getAcceptableLanguages());
            };
        });
    }

    /**
     * Withdraws a filing before its completion.
     *
     * @param filingId the filing id
     * @param key the idempotency key
     * @param body empty, or an empty JSON object; the actor is the identity of the request
     * @param headers the headers of the request
     * @return 200 with the withdrawn filing, or a problem
     */
    @POST
    @Path("/{filingId}/withdrawals")
    @IdempotencyKeyRequired
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Withdraw a filing")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response withdraw(@PathParam("filingId") String filingId,
            @HeaderParam(IdempotencyFilter.HEADER) String key, byte[] body, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Optional<FilingId> id = id(filingId);
            if (id.isEmpty()) {
                return unknown(filingId, headers);
            }
            if (body != null && body.length > 0) {
                JsonNode tree = Bodies.tree(body);
                if (!tree.isObject() || !tree.isEmpty()) {
                    // The actor comes from the identity of the request, never from the body (REG-025).
                    String field = tree.isObject() ? tree.fieldNames().next() : "";
                    throw new Bodies.BadMember(field, "a withdrawal takes no member in its body");
                }
            }
            WithdrawResult r = filings.withdraw(id.get(), new IdempotencyKey(key));
            return switch (r) {
                case WithdrawResult.Withdrawn w -> Bodies.ok(w.filing());
                case WithdrawResult.Refused f -> ProblemMapper.problem(ProblemMapper.of(f.reason()), f.message(),
                        List.of(), ProblemMapper.members(f.reason()), headers.getAcceptableLanguages());
            };
        });
    }
}
