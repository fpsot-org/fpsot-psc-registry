// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code RegistryProfileDefaults} of the registry model, version 0.2.0.
 *
 * @param sealProfile the slot {@code sealProfile}, of LinkML enumeration {@code SealProfile}, required
 * @param unlistedFieldVisibility the slot {@code unlistedFieldVisibility}, of LinkML enumeration {@code VisibilityClass},
 *        required
 * @param unlistedFieldOpposable the slot {@code unlistedFieldOpposable}, of LinkML type {@code boolean}, required
 * @param tenancies the slot {@code tenancies}, of LinkML type {@code CodeValue}, a list that is never null
 */
public record RegistryProfileDefaults(SealProfile sealProfile, VisibilityClass unlistedFieldVisibility,
        boolean unlistedFieldOpposable, List<String> tenancies) {

    /**
     * Creates the record; a missing list becomes an empty list.
     */
    public RegistryProfileDefaults {
        tenancies = tenancies == null ? List.of() : List.copyOf(tenancies);
    }
}
