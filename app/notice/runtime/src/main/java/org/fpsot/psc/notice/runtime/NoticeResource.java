// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.extensions.Extension;
import org.fpsot.psc.notice.runtime.entity.NoticePeriodEntity;
import org.fpsot.psc.registry.api.ProblemTypes;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.RegistryUnavailableException;
import org.jboss.logging.Logger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.quarkus.security.Authenticated;

/** The periods of the notice capability: each one counts the filings that the registry completed in it. */
@Authenticated
@Path("/notice/v1/periods")
public class NoticeResource {

    private static final Logger LOG = Logger.getLogger(NoticeResource.class);
    private static final String PROBLEM_JSON = "application/problem+json";
    private static final ObjectMapper JSON = new ObjectMapper();

    private final NoticePeriods periods;
    private final PeriodCounter counter;
    private final NoticeConfig config;

    @Inject
    NoticeResource(NoticePeriods periods, PeriodCounter counter, NoticeConfig config) {
        this.periods = periods;
        this.counter = counter;
        this.config = config;
    }

    /**
     * Lists the periods.
     *
     * @return 200 with the periods
     */
    @GET
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "List the periods")
    @Extension(name = "x-smallrye-profile-notice", value = "")
    public Response list() {
        ArrayNode out = JSON.createArrayNode();
        periods.list().forEach(p -> out.add(json(p)));
        return Response.ok(bytes(out), MediaType.APPLICATION_JSON).build();
    }

    /**
     * Creates a period and counts the filings that the registry completed in it.
     *
     * @param body the period, {@code {"from": ..., "to": ...}}
     * @return 201 with the period, 400 for a bad body, or 503 when the registry cannot answer
     */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, PROBLEM_JSON })
    @Operation(summary = "Create a period and count its filings")
    @Extension(name = "x-smallrye-profile-notice", value = "")
    public Response create(byte[] body) {
        Instant from;
        Instant to;
        try {
            JsonNode node = JSON.readTree(body);
            from = Instant.parse(node.path("from").asText());
            to = Instant.parse(node.path("to").asText());
        } catch (IOException | DateTimeParseException e) {
            return problem(400, "The period needs from and to as ISO-8601 instants");
        }
        if (!from.isBefore(to)) {
            return problem(400, "The period must start before it ends");
        }
        int count;
        try {
            count = counter.count(config.registerCode(), from, to);
        } catch (RegistryUnavailableException | RegistryProblemException e) {
            LOG.warnf("the registry did not answer the count: %s", e.getMessage());
            return problem(503, "The registry cannot answer for now. Try again later.");
        }
        NoticePeriodEntity period = new NoticePeriodEntity();
        period.registerCode = config.registerCode();
        period.from = from;
        period.to = to;
        period.filingCount = count;
        period.countedAt = Instant.now();
        return Response.status(201).entity(bytes(json(periods.add(period)))).type(MediaType.APPLICATION_JSON).build();
    }

    private static ObjectNode json(NoticePeriodEntity p) {
        ObjectNode o = JSON.createObjectNode();
        o.put("id", p.id);
        o.put("registerCode", p.registerCode);
        o.put("from", p.from.toString());
        o.put("to", p.to.toString());
        o.put("filingCount", p.filingCount);
        return o;
    }

    private static Response problem(int status, String detail) {
        ObjectNode o = JSON.createObjectNode();
        // API-031, API-032: the shared types, never about:blank, and no class name in the detail.
        o.put("type", ProblemTypes.uri(status == 400 ? ProblemTypes.MALFORMED_REQUEST : ProblemTypes.UNAVAILABLE));
        o.put("status", status);
        o.put("title", status == 400 ? "The request is malformed" : "The server cannot answer for now");
        o.put("detail", detail);
        return Response.status(status).entity(bytes(o)).type(PROBLEM_JSON).build();
    }

    private static byte[] bytes(JsonNode node) {
        try {
            return JSON.writeValueAsBytes(node);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

}
