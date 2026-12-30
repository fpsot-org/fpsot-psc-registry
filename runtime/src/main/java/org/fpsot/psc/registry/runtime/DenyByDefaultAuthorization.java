// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.Resource;

/**
 * The default authorization engine: it denies every action, except to a registrar and to the actors of
 * {@code fpsot.registry.authorization.allow-actors} (REG-025).
 *
 * <p>
 * The action {@code view} on the public view is always allowed; every view above it follows the same rule as the
 * other actions, so only a registrar or an allowed actor reads it (REG-012).
 */
@ApplicationScoped
@Typed(DenyByDefaultAuthorization.class)
public class DenyByDefaultAuthorization implements AuthorizationEngine {

    /** The role that may act on every filing. */
    public static final String REGISTRAR = "registrar";

    /** The action of reading a view of a register. */
    static final String VIEW = "view";

    /** The code of the public view, which every actor may read. */
    static final String PUBLIC_VIEW = "public";

    private final Set<String> allowed;

    @Inject
    DenyByDefaultAuthorization(RegistryConfig config) {
        this(config.authorization().allowActors().orElse(List.of()));
    }

    DenyByDefaultAuthorization(List<String> allowActors) {
        this.allowed = Set.copyOf(allowActors);
    }

    @Override
    public boolean allow(Actor actor, String action, Resource resource) {
        if (VIEW.equals(action) && resource != null && PUBLIC_VIEW.equals(resource.id())) {
            return true;
        }
        return actor != null && (allowed.contains(actor.id()) || actor.roles().contains(REGISTRAR));
    }
}
