// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.fixture;

import java.util.Optional;

import jakarta.ws.rs.core.Response;

/**
 * The run-time guard of the fixtures: a fixture answers only when the run time sets {@code fpsot.app.fixtures=true}.
 *
 * <p>
 * The build-time guard is {@code @IfBuildProfile("test")}. This second guard keeps a test build closed when it runs
 * without the test resources, such as a test image started by hand.
 */
final class FixtureGuard {

    /** The run-time key that opens the fixtures. */
    static final String KEY = "fpsot.app.fixtures";

    private FixtureGuard() {
    }

    /**
     * Returns a 404 answer when the fixtures are closed.
     *
     * @param open the value of {@code fpsot.app.fixtures}
     * @return 404 when closed, or nothing when open
     */
    static Optional<Response> closed(boolean open) {
        return open ? Optional.empty() : Optional.of(Response.status(Response.Status.NOT_FOUND).build());
    }
}
