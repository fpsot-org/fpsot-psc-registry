// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.ContextNotActiveException;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Typed;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.CurrentActor;

import io.quarkus.security.identity.CurrentIdentityAssociation;
import io.quarkus.security.identity.SecurityIdentity;

/**
 * The default source of the actor: the principal and the roles of the Quarkus security identity of the request
 * (REG-025, IAM-091).
 *
 * <p>
 * The capability brings no authentication mechanism. The assembly puts the API behind OIDC, mutual TLS or a gateway,
 * which produce the identity. Outside a request, or for an anonymous identity, there is no actor.
 */
@ApplicationScoped
@Typed(SecurityIdentityActor.class)
public class SecurityIdentityActor implements CurrentActor {

    private final Instance<CurrentIdentityAssociation> identities;

    SecurityIdentityActor(Instance<CurrentIdentityAssociation> identities) {
        this.identities = identities;
    }

    @Override
    public Optional<Actor> get() {
        if (!identities.isResolvable()) {
            return Optional.empty();
        }
        SecurityIdentity identity;
        try {
            identity = identities.get().getIdentity();
        } catch (ContextNotActiveException e) {
            return Optional.empty();
        }
        if (identity == null || identity.isAnonymous() || identity.getPrincipal() == null) {
            return Optional.empty();
        }
        return Optional.of(new Actor(identity.getPrincipal().getName(), identity.getRoles()));
    }
}
