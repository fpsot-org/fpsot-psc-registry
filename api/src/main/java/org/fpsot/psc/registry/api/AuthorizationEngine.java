// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The provider type of the authorization engine that a register asks before it acts (REG-025, REG-075, IAM-050).
 *
 * <p>
 * The engine denies by default (IAM-051). The local default of this release allows only the actors of a configured
 * list and the actors with the role {@code registrar}.
 *
 * <p>
 * The register asks for the actions {@code complete} and {@code withdraw} on a resource of kind {@code filing}, and
 * for the action {@code view} on a resource of kind {@code view} whose id is the code of a visibility class above
 * {@code public}, such as {@code agency} (REG-012). The public view needs no decision.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface AuthorizationEngine {

    /**
     * Tells whether an actor may take an action on a resource.
     *
     * @param actor the actor
     * @param action the action, such as {@code complete}, {@code withdraw} or {@code view}
     * @param resource the resource
     * @return {@code true} when the engine allows it, {@code false} otherwise
     */
    boolean allow(Actor actor, String action, Resource resource);
}
