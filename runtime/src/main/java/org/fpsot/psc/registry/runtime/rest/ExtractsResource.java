// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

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
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.fpsot.psc.registry.runtime.RegistryCatalog;

import com.fasterxml.jackson.databind.JsonNode;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.security.Authenticated;

/** The extracts of a register, each sealed and kept (REG-082). */
@Authenticated
@Path("/registry/v1/registers/{registerCode}/extracts")
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class ExtractsResource {

    private final FilingService filings;
    private final RegistryCatalog catalog;

    ExtractsResource(FilingService filings, RegistryCatalog catalog) {
        this.filings = filings;
        this.catalog = catalog;
    }

    /**
     * Issues an extract of rows of a register, in a view of the profile.
     *
     * @param registerCode the register code
     * @param key the idempotency key
     * @param body the extract type, the subjects, the view, the access policy and the instants
     * @param headers the headers of the request
     * @return 201 with the extract, or a problem
     */
    @POST
    @IdempotencyKeyRequired
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Issue an extract of a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response extract(@PathParam("registerCode") String registerCode,
            @HeaderParam(IdempotencyFilter.HEADER) String key, byte[] body, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            if (catalog.register(registerCode).isEmpty()) {
                return ProblemMapper.problem(Problem.NOT_FOUND, "register " + registerCode + " is not kept here",
                        List.of(), headers.getAcceptableLanguages());
            }
            JsonNode tree = Bodies.tree(body);
            List<RowReference> subjects = new ArrayList<>();
            for (JsonNode s : tree.path("subjects")) {
                subjects.add(Bodies.convert(s, RowReference.class));
            }
            ExtractRequest request = new ExtractRequest(registerCode,
                    Bodies.required(tree, "extractType").asText(null), subjects,
                    Bodies.convert(Bodies.required(tree, "view"), VisibilityClass.class),
                    tree.path("accessPolicy").asText(null), Bodies.instant(tree.path("validAt").asText(null)),
                    Bodies.instant(tree.path("recordedAt").asText(null)));
            Extract extract = filings.extract(request, new IdempotencyKey(key));
            return Bodies.created(URI.create("/registry/v1/registers/" + registerCode + "/extracts/" + extract.id()),
                    extract);
        });
    }
}
