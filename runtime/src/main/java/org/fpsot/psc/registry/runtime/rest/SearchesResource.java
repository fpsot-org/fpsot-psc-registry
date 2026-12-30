// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.ws.rs.Consumes;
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
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SearchRequest;
import org.fpsot.psc.registry.runtime.RegistryCatalog;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.security.Authenticated;

/** The searches of a register, each kept as a search record (API-049, REG-080). */
@Authenticated
@Path("/registry/v1/registers/{registerCode}/searches")
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class SearchesResource {

    private final FilingService filings;
    private final RegistryCatalog catalog;

    SearchesResource(FilingService filings, RegistryCatalog catalog) {
        this.filings = filings;
        this.catalog = catalog;
    }

    /**
     * Runs a search in a mode of the profile and keeps its record.
     *
     * @param registerCode the register code
     * @param key the idempotency key
     * @param body the mode, the keys by scheme and the instant of the state
     * @param headers the headers of the request
     * @return 200 with the search record, or a problem
     */
    @POST
    @IdempotencyKeyRequired
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Search a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response search(@PathParam("registerCode") String registerCode,
            @HeaderParam(IdempotencyFilter.HEADER) String key, byte[] body, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            if (catalog.register(registerCode).isEmpty()) {
                return ProblemMapper.problem(Problem.NOT_FOUND, "register " + registerCode + " is not kept here",
                        List.of(), headers.getAcceptableLanguages());
            }
            JsonNode tree = Bodies.tree(body);
            Map<String, String> keys = new LinkedHashMap<>();
            tree.path("keys").properties().forEach(e -> keys.put(e.getKey(), e.getValue().asText()));
            SearchRequest request = new SearchRequest(registerCode, tree.path("mode").asText(null), keys,
                    Bodies.instant(tree.path("validAt").asText(null)));
            return Bodies.ok(filings.search(request, new IdempotencyKey(key)));
        });
    }
}
