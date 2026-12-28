// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code RowSet} of the registry model, version 0.2.0.
 *
 * @param assets the slot {@code assets}, of LinkML class {@code Asset}, a list that is never null
 * @param ownerGroups the slot {@code ownerGroups}, of LinkML class {@code OwnerGroup}, a list that is never null
 * @param entitlements the slot {@code entitlements}, of LinkML class {@code Entitlement}, a list that is never null
 * @param encumbrances the slot {@code encumbrances}, of LinkML class {@code Encumbrance}, a list that is never null
 */
public record RowSet(List<Asset> assets, List<OwnerGroup> ownerGroups, List<Entitlement> entitlements,
        List<Encumbrance> encumbrances) {

    /**
     * Creates the record; a missing list becomes an empty list.
     */
    public RowSet {
        assets = assets == null ? List.of() : List.copyOf(assets);
        ownerGroups = ownerGroups == null ? List.of() : List.copyOf(ownerGroups);
        entitlements = entitlements == null ? List.of() : List.copyOf(entitlements);
        encumbrances = encumbrances == null ? List.of() : List.copyOf(encumbrances);
    }
}
