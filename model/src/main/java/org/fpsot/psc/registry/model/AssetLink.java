// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code AssetLink} of the registry model, version 0.2.0.
 *
 * @param linkType the slot {@code linkType}, of LinkML type {@code CodeValue}, required
 * @param targetAssetId the slot {@code targetAssetId}, of LinkML type {@code Uuid}, required
 */
public record AssetLink(String linkType, String targetAssetId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public AssetLink {
        Objects.requireNonNull(linkType, "linkType");
        Objects.requireNonNull(targetAssetId, "targetAssetId");
    }
}
