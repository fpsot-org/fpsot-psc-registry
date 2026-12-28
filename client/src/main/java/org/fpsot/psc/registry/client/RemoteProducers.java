// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;

import org.fpsot.psc.registry.api.FilingService;

import io.quarkus.arc.DefaultBean;
import io.quarkus.arc.properties.IfBuildProperty;

/**
 * Exposes the remote adapter as the filing service of the remote mode (CAP-200, CAP-501).
 *
 * <p>
 * The service is a {@code @DefaultBean} with an explicit {@code @Priority(1000)}, as the defaults of the runtime are,
 * so that an adopter replaces it in the same ways. It exists only when the build sets
 * {@code fpsot.registry.mode=remote}; the runtime provides the service in embedded mode.
 */
@Dependent
class RemoteProducers {

    /** The priority of every default bean of the capability. */
    static final int DEFAULT_PRIORITY = 1000;

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @IfBuildProperty(name = "fpsot.registry.mode", stringValue = "remote")
    FilingService filingService(RemoteFilingService remote) {
        return remote;
    }
}
