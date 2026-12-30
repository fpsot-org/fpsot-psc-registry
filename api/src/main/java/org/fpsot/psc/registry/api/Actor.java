// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;
import java.util.Set;

/**
 * The subject of an authorization request: the actor who acts (IAM-050, IAM-091).
 *
 * @param id the opaque identifier of the actor
 * @param roles the roles of the actor
 */
public record Actor(String id, Set<String> roles) {

    /**
     * Creates the actor: a missing id is rejected.
     */
    public Actor {
        Objects.requireNonNull(id, "id");
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }
}
