// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code FilingAuthority} of the registry model, version 0.2.0.
 *
 * @param kind the slot {@code kind}, of LinkML enumeration {@code AuthorityKind}, required
 * @param representationId the slot {@code representationId}, of LinkML type {@code Uuid}
 * @param legalSource the slot {@code legalSource}, of LinkML class {@code LegalSource}
 * @param orderReference the slot {@code orderReference}, of LinkML type {@code string}
 */
public record FilingAuthority(AuthorityKind kind, String representationId, LegalSource legalSource, String orderReference) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public FilingAuthority {
        Objects.requireNonNull(kind, "kind");
    }
}
