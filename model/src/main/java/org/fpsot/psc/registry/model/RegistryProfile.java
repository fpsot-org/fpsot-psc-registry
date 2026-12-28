// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code RegistryProfile} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param version the slot {@code version}, of LinkML type {@code SemanticVersion}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param jurisdiction the slot {@code jurisdiction}, of LinkML type {@code JurisdictionCode}
 * @param sources the slot {@code sources}, of LinkML class {@code ProfileSource}, a list that is never null
 * @param defaults the slot {@code defaults}, of LinkML class {@code RegistryProfileDefaults}
 * @param registers the slot {@code registers}, of LinkML class {@code RegisterDeclaration}, a list that is never null
 */
public record RegistryProfile(String code, String version, MultilingualText title, String jurisdiction,
        List<ProfileSource> sources, RegistryProfileDefaults defaults, List<RegisterDeclaration> registers) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public RegistryProfile {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(title, "title");
        sources = sources == null ? List.of() : List.copyOf(sources);
        registers = registers == null ? List.of() : List.copyOf(registers);
    }
}
