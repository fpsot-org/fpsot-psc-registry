// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Optional;

/**
 * Gives the actor of the current request: the principal and the roles of its security identity (REG-025, IAM-091).
 *
 * <p>
 * The registry never takes an actor from a request body. An assembly authenticates each request, through OIDC, mutual
 * TLS or a gateway, and the identity that results is the actor.
 */
public interface CurrentActor {

    /**
     * Returns the actor of the current request.
     *
     * @return the actor, or empty when no request is active or its identity is anonymous
     */
    Optional<Actor> get();
}
