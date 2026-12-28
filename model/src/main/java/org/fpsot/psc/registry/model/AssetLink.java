// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code AssetLink} of the registry model, version 0.2.0.
 *
 * @param linkType the slot {@code linkType}, of LinkML type {@code CodeValue}, required
 * @param targetAssetId the slot {@code targetAssetId}, of LinkML type {@code Uuid}, required
 */
public record AssetLink(String linkType, String targetAssetId) {
}
