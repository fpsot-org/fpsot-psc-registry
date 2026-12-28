// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code FilingTypeDeclaration} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param category the slot {@code category}, of LinkML enumeration {@code FilingCategory}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param mayOpen the slot {@code mayOpen}, of LinkML enumeration {@code RowKind}, a list that is never null
 * @param mayEnd the slot {@code mayEnd}, of LinkML enumeration {@code RowKind}, a list that is never null
 * @param transferCauses the slot {@code transferCauses}, of LinkML type {@code CodeValue}, a list that is never null
 * @param retroactive the slot {@code retroactive}, of LinkML type {@code boolean}, required
 */
public record FilingTypeDeclaration(String code, FilingCategory category, MultilingualText title, List<RowKind> mayOpen,
        List<RowKind> mayEnd, List<String> transferCauses, boolean retroactive) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public FilingTypeDeclaration {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(title, "title");
        mayOpen = mayOpen == null ? List.of() : List.copyOf(mayOpen);
        mayEnd = mayEnd == null ? List.of() : List.copyOf(mayEnd);
        transferCauses = transferCauses == null ? List.of() : List.copyOf(transferCauses);
    }
}
