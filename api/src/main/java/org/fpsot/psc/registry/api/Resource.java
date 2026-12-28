// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;

/**
 * The resource of an authorization request, such as a filing, a view or an extract (IAM-050).
 *
 * @param kind the kind of resource, such as {@code filing}
 * @param id the id of the resource, or {@code null} for a collection
 * @param registerCode the register of the resource, or {@code null} when none applies
 */
public record Resource(String kind, String id, String registerCode) {

    /**
     * Creates the resource: a missing kind is rejected.
     */
    public Resource {
        Objects.requireNonNull(kind, "kind");
    }
}
