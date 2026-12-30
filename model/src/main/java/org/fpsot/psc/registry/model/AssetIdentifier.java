// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code AssetIdentifier} of the registry model, version 0.2.0.
 *
 * @param scheme the slot {@code scheme}, of LinkML type {@code CodeValue}, required
 * @param value the slot {@code value}, of LinkML type {@code string}, required
 * @param searchKey the slot {@code searchKey}, of LinkML type {@code string}, required
 */
public record AssetIdentifier(String scheme, String value, String searchKey) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public AssetIdentifier {
        Objects.requireNonNull(scheme, "scheme");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(searchKey, "searchKey");
    }
}
