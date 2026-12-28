// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.Resource;

/**
 * The default authorization engine: it denies every action, except to a registrar and to the actors of
 * {@code fpsot.registry.authorization.allow-actors} (REG-025).
 */
@ApplicationScoped
@Typed(DenyByDefaultAuthorization.class)
public class DenyByDefaultAuthorization implements AuthorizationEngine {

    /** The role that may act on every filing. */
    public static final String REGISTRAR = "registrar";

    private final Set<String> allowed;

    @Inject
    DenyByDefaultAuthorization(RegistryConfig config) {
        this(config.authorization().allowActors().orElse(List.of()));
    }

    DenyByDefaultAuthorization(List<String> allowActors) {
        this.allowed = Set.copyOf(allowActors);
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public boolean allow(Actor actor, String action, Resource resource) {
        return actor != null && (allowed.contains(actor.id()) || actor.roles().contains(REGISTRAR));
    }
}
