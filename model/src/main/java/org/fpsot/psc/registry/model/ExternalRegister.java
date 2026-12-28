// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code ExternalRegister} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param rightsKinds the slot {@code rightsKinds}, of LinkML type {@code CodeValue}, a list that is never null
 * @param searchKeys the slot {@code searchKeys}, of LinkML type {@code CodeValue}, a list that is never null
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}, required
 */
public record ExternalRegister(String code, MultilingualText title, List<String> rightsKinds, List<String> searchKeys,
        String sourceId) {

    /**
     * Creates the record; a missing list becomes an empty list.
     */
    public ExternalRegister {
        rightsKinds = rightsKinds == null ? List.of() : List.copyOf(rightsKinds);
        searchKeys = searchKeys == null ? List.of() : List.copyOf(searchKeys);
    }
}
