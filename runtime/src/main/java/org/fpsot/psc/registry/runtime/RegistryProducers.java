// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.CurrentActor;
import org.fpsot.psc.registry.api.DecisionService;
import org.fpsot.psc.registry.api.EventPublisher;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.PartyDirectory;
import org.fpsot.psc.registry.api.SealAndLog;

import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.arc.DefaultBean;
import io.quarkus.arc.properties.IfBuildProperty;
import io.smallrye.common.annotation.Identifier;

/**
 * Exposes the defaults of the ports (CAP-200).
 *
 * <p>
 * Each default is a {@code @DefaultBean} with an explicit {@code @Priority(1000)}, so that an adopter replaces it by a
 * bean of the same type and qualifier, or by an alternative. The beans that another capability might also expose carry
 * {@code @Identifier("registry")} (CAP-408). The filing service is the port that other capabilities call, so it stays
 * unqualified; it exists in embedded mode only, and the client module provides it in remote mode (CAP-501). The meters
 * exist in embedded mode only too: remote mode holds no server side (CAP-507).
 */
@Dependent
class RegistryProducers {

    /** The priority of every default bean of the capability. */
    static final int DEFAULT_PRIORITY = 1000;

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
    FilingService filingService(LocalFilingService local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    PartyDirectory partyDirectory(InMemoryPartyDirectory local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    DecisionService decisionService(StubDecisionService local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    SealAndLog sealAndLog(StandInSealAndLog local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    AuthorizationEngine authorizationEngine(DenyByDefaultAuthorization local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    CurrentActor currentActor(SecurityIdentityActor local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    EventPublisher eventPublisher(OutboxEventPublisher local) {
        return local;
    }

    @Produces
    @DefaultBean
    @Priority(DEFAULT_PRIORITY)
    @Identifier("registry")
    Clock clock(RegistryConfig config, SystemClock system, SettableClock settable) {
        return config.clock() == RegistryConfig.ClockKind.FIXED ? settable : system;
    }

    @Produces
    @Singleton
    RegistryCatalog catalog(RegistryConfig config) {
        return RegistryCatalog.load(config);
    }

    @Produces
    @Singleton
    @IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
    RegistryMetrics metrics(MeterRegistry registry) {
        return new RegistryMetrics(registry);
    }
}
