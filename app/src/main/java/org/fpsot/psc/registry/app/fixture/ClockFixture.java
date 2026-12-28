// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.fixture;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.fpsot.psc.registry.runtime.SettableClock;

import io.quarkus.arc.profile.IfBuildProfile;

/**
 * A test fixture of the reference assembly: it sets the clock of the register, so a test replays the dates of the
 * fixtures (TST-029).
 *
 * <p>
 * It exists in a build of the {@code test} profile only, and answers only when the run time sets
 * {@code fpsot.app.fixtures=true}, and it is never part of a product (CAP-308). It works only
 * when {@code fpsot.registry.clock=fixed}, which the capability allows in the test and dev profiles only.
 */
@Path("/registry/test/clock")
@IfBuildProfile("test")
public class ClockFixture {

    private final SettableClock clock;
    private final boolean open;

    @Inject
    ClockFixture(SettableClock clock,
            @ConfigProperty(name = FixtureGuard.KEY, defaultValue = "false") boolean open) {
        this.clock = clock;
        this.open = open;
    }

    /**
     * Returns the instant of the clock.
     *
     * @return 200 with the instant, or 404 when the fixtures are closed
     */
    @GET
    @Operation(hidden = true)
    @Produces(MediaType.TEXT_PLAIN)
    public Response now() {
        return FixtureGuard.closed(open).orElseGet(() -> Response.ok(clock.now().toString()).build());
    }

    /**
     * Sets the clock.
     *
     * @param instant the new instant, in ISO-8601
     * @return 204, 400 for an unreadable instant, or 404 when the fixtures are closed
     */
    @PUT
    @Operation(hidden = true)
    @Consumes(MediaType.TEXT_PLAIN)
    public Response set(String instant) {
        Optional<Response> closed = FixtureGuard.closed(open);
        if (closed.isPresent()) {
            return closed.get();
        }
        try {
            clock.set(Instant.parse(instant.trim()));
            return Response.noContent().build();
        } catch (DateTimeParseException e) {
            return Response.status(400).build();
        }
    }
}
