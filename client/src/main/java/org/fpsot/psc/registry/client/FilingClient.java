// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.rest.client.annotation.RegisterClientHeaders;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/**
 * The REST API of a registry, one method per endpoint (CAP-502).
 *
 * <p>
 * It is public only because the REST client of Quarkus implements it; callers use
 * {@link org.fpsot.psc.registry.api.FilingService}, which {@link RemoteFilingService} provides in remote mode.
 *
 * <p>
 * The bodies are the bytes that {@link ClientJson} writes and reads, so that the shared JSON mapper of an assembly
 * plays no part. Every method returns the raw response: its status decides the result of the port operation. A write
 * that is not idempotent carries the {@code Idempotency-Key} header (CAP-503).
 */
@RegisterRestClient(configKey = "registry")
@RegisterClientHeaders(AuthorizationPropagation.class)
@Path("/registry/v1")
@Produces({ MediaType.APPLICATION_JSON, FilingClient.PROBLEM_JSON })
public interface FilingClient {

    /** The header of the idempotency key (API-060, CAP-503). */
    String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** The media type of a problem (RFC 9457). */
    String PROBLEM_JSON = "application/problem+json";

    /**
     * Submits a filing.
     *
     * @param key the idempotency key
     * @param body the filing request, as JSON
     * @return 201 or 200 with the filing, or a problem
     */
    @POST
    @Path("/filings")
    @Consumes(MediaType.APPLICATION_JSON)
    Response submit(@HeaderParam(IDEMPOTENCY_KEY) String key, byte[] body);

    /**
     * Reads a filing or its tombstone.
     *
     * @param filingId the filing id
     * @return 200 with the filing or the tombstone, or 404
     */
    @GET
    @Path("/filings/{filingId}")
    Response filing(@PathParam("filingId") String filingId);

    /**
     * Completes or rejects a filing.
     *
     * @param filingId the filing id
     * @param key the idempotency key
     * @param body the target status and the reason, as JSON
     * @return 200 with the filing, or a problem
     */
    @POST
    @Path("/filings/{filingId}/completions")
    @Consumes(MediaType.APPLICATION_JSON)
    Response complete(@PathParam("filingId") String filingId, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    /**
     * Withdraws a filing.
     *
     * @param filingId the filing id
     * @param key the idempotency key
     * @param body an empty JSON object; the actor is the identity of the request
     * @return 200 with the filing, or a problem
     */
    @POST
    @Path("/filings/{filingId}/withdrawals")
    @Consumes(MediaType.APPLICATION_JSON)
    Response withdraw(@PathParam("filingId") String filingId, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    /**
     * Reads a bitemporal snapshot of a register.
     *
     * @param registerCode the register
     * @param validAt the valid time in ISO-8601 UTC, or {@code null}
     * @param recordedAt the record time in ISO-8601 UTC, or {@code null}
     * @return 200 with the snapshot, or a problem
     */
    @GET
    @Path("/registers/{registerCode}/snapshot")
    Response snapshot(@PathParam("registerCode") String registerCode, @QueryParam("validAt") String validAt,
            @QueryParam("recordedAt") String recordedAt);

    /**
     * Reads the chain of a register.
     *
     * @param registerCode the register
     * @return 200 with the chain entries, or a problem
     */
    @GET
    @Path("/registers/{registerCode}/chain")
    Response chain(@PathParam("registerCode") String registerCode);

    /**
     * Searches a register.
     *
     * @param registerCode the register
     * @param key the idempotency key
     * @param body the mode, the keys and the valid time, as JSON
     * @return 200 with the search record, or a problem
     */
    @POST
    @Path("/registers/{registerCode}/searches")
    @Consumes(MediaType.APPLICATION_JSON)
    Response search(@PathParam("registerCode") String registerCode, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    /**
     * Issues an extract of a register.
     *
     * @param registerCode the register
     * @param key the idempotency key
     * @param body the extract request without its register, as JSON
     * @return 201 with the extract, or a problem
     */
    @POST
    @Path("/registers/{registerCode}/extracts")
    @Consumes(MediaType.APPLICATION_JSON)
    Response extract(@PathParam("registerCode") String registerCode, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);
}
