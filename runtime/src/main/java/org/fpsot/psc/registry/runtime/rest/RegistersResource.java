// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.util.List;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.extensions.Extension;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.runtime.RegistryCatalog;
import org.fpsot.psc.registry.runtime.RegistryReads;

import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.security.Authenticated;

/** The public reads of a register: its bitemporal snapshot, its chain, its tombstones and its log. */
@Authenticated
@Path("/registry/v1/registers/{registerCode}")
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class RegistersResource {

    private final FilingService filings;
    private final RegistryReads reads;
    private final RegistryCatalog catalog;

    RegistersResource(FilingService filings, RegistryReads reads, RegistryCatalog catalog) {
        this.filings = filings;
        this.reads = reads;
        this.catalog = catalog;
    }

    /**
     * Returns the state of a register as of an instant, as recorded at another (REG-040, REG-042).
     *
     * @param registerCode the register code
     * @param validAt the instant of the state, now when absent
     * @param recordedAt the record time, now when absent
     * @param headers the headers of the request
     * @return 200 with the snapshot, or a problem
     */
    @GET
    @Path("/snapshot")
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Read a bitemporal snapshot of a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response snapshot(@PathParam("registerCode") String registerCode, @QueryParam("validAt") String validAt,
            @QueryParam("recordedAt") String recordedAt, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Response missing = known(registerCode, headers);
            return missing != null ? missing
                    : Bodies.ok(filings.snapshot(new RegisterCode(registerCode), Bodies.instant(validAt),
                            Bodies.instant(recordedAt)));
        });
    }

    /**
     * Returns the chain of a register (REG-030).
     *
     * @param registerCode the register code
     * @param headers the headers of the request
     * @return 200 with the chain entries, or a problem
     */
    @GET
    @Path("/chain")
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Read the chain of a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response chain(@PathParam("registerCode") String registerCode, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Response missing = known(registerCode, headers);
            return missing != null ? missing : Bodies.ok(filings.chain(new RegisterCode(registerCode)));
        });
    }

    /**
     * Returns the tombstones of the destroyed filings of a register (REG-094).
     *
     * @param registerCode the register code
     * @param headers the headers of the request
     * @return 200 with the tombstones, or a problem
     */
    @GET
    @Path("/tombstones")
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Read the tombstones of a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response tombstones(@PathParam("registerCode") String registerCode, @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Response missing = known(registerCode, headers);
            return missing != null ? missing : Bodies.ok(reads.tombstones(registerCode));
        });
    }

    /**
     * Returns the shard of the log of a register for a year, with its checkpoints (REG-032).
     *
     * @param registerCode the register code
     * @param year the UTC year
     * @param headers the headers of the request
     * @return 200 with the shard, or a problem
     */
    @GET
    @Path("/log/{year}")
    @Produces({ MediaType.APPLICATION_JSON, ProblemMapper.PROBLEM_JSON })
    @Operation(summary = "Read a yearly shard of the log of a register")
    @Extension(name = "x-smallrye-profile-registry", value = "")
    public Response log(@PathParam("registerCode") String registerCode, @PathParam("year") int year,
            @Context HttpHeaders headers) {
        return ProblemMapper.guard(headers, () -> {
            Response missing = known(registerCode, headers);
            return missing != null ? missing : Bodies.ok(reads.log(registerCode, year));
        });
    }

    /** Returns a 404 problem when the application does not keep the register, or null. */
    private Response known(String registerCode, HttpHeaders headers) {
        return catalog.register(registerCode).isPresent() ? null
                : ProblemMapper.problem(Problem.NOT_FOUND, "register " + registerCode + " is not kept here",
                        List.of(), headers.getAcceptableLanguages());
    }
}
