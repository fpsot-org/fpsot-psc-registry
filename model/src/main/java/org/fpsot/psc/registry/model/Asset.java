// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code Asset} of the registry model, version 0.2.0.
 *
 * <p>
 * The class is the parent of a class of a domain pack, so it maps to an interface. It stays open on purpose: a domain pack adds
 * asset kinds in another jar, and readers dispatch on {@code assetKind}.
 */
public interface Asset extends Entity, HistoryRow {
    /**
     * Returns the slot {@code assetKind}, of LinkML type {@code CodeValue}, required.
     *
     * @return the value
     */
    String assetKind();

    /**
     * Returns the slot {@code identifiers}, of LinkML class {@code AssetIdentifier}, a list that is never null.
     *
     * @return the value
     */
    List<AssetIdentifier> identifiers();

    /**
     * Returns the slot {@code links}, of LinkML class {@code AssetLink}, a list that is never null.
     *
     * @return the value
     */
    List<AssetLink> links();
}
