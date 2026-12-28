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

import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/**
 * The REST API of a registry, one method per endpoint (CAP-502).
 *
 * <p>
 * The bodies are the bytes that {@link ClientJson} writes and reads, so that the shared JSON mapper of an assembly
 * plays no part. Every method returns the raw response: its status decides the result of the port operation. A write
 * that is not idempotent carries the {@code Idempotency-Key} header (CAP-503).
 */
@RegisterRestClient(configKey = "registry")
@Path("/registry/v1")
@Produces({ MediaType.APPLICATION_JSON, FilingClient.PROBLEM_JSON })
interface FilingClient {

    /** The header of the idempotency key (API-060, CAP-503). */
    String IDEMPOTENCY_KEY = "Idempotency-Key";

    /** The media type of a problem (RFC 9457). */
    String PROBLEM_JSON = "application/problem+json";

    @POST
    @Path("/filings")
    @Consumes(MediaType.APPLICATION_JSON)
    Response submit(@HeaderParam(IDEMPOTENCY_KEY) String key, byte[] body);

    @GET
    @Path("/filings/{filingId}")
    Response filing(@PathParam("filingId") String filingId);

    @POST
    @Path("/filings/{filingId}/completions")
    @Consumes(MediaType.APPLICATION_JSON)
    Response complete(@PathParam("filingId") String filingId, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    @POST
    @Path("/filings/{filingId}/withdrawals")
    @Consumes(MediaType.APPLICATION_JSON)
    Response withdraw(@PathParam("filingId") String filingId, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    @GET
    @Path("/registers/{registerCode}/snapshot")
    Response snapshot(@PathParam("registerCode") String registerCode, @QueryParam("validAt") String validAt,
            @QueryParam("recordedAt") String recordedAt);

    @GET
    @Path("/registers/{registerCode}/chain")
    Response chain(@PathParam("registerCode") String registerCode);

    @POST
    @Path("/registers/{registerCode}/searches")
    @Consumes(MediaType.APPLICATION_JSON)
    Response search(@PathParam("registerCode") String registerCode, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);

    @POST
    @Path("/registers/{registerCode}/extracts")
    @Consumes(MediaType.APPLICATION_JSON)
    Response extract(@PathParam("registerCode") String registerCode, @HeaderParam(IDEMPOTENCY_KEY) String key,
            byte[] body);
}
