// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code DomainPack} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param version the slot {@code version}, of LinkML type {@code SemanticVersion}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param schema the slot {@code schema}, of LinkML type {@code string}, required
 * @param assetKinds the slot {@code assetKinds}, of LinkML class {@code AssetKind}, a list that is never null
 * @param identifierSchemes the slot {@code identifierSchemes}, of LinkML class {@code IdentifierScheme}, a list that is never
 *        null
 * @param filingTypes the slot {@code filingTypes}, of LinkML class {@code FilingTypeDeclaration}, a list that is never null
 * @param entitlementClasses the slot {@code entitlementClasses}, of LinkML class {@code EntitlementClassDeclaration}, a list
 *        that is never null
 * @param paymentStatuses the slot {@code paymentStatuses}, of LinkML type {@code CodeValue}, a list that is never null
 * @param reviewStatuses the slot {@code reviewStatuses}, of LinkML type {@code CodeValue}, a list that is never null
 * @param partyRoles the slot {@code partyRoles}, of LinkML type {@code CodeValue}, a list that is never null
 * @param evidenceTypes the slot {@code evidenceTypes}, of LinkML type {@code CodeValue}, a list that is never null
 * @param linkTypes the slot {@code linkTypes}, of LinkML type {@code CodeValue}, a list that is never null
 * @param fieldDefaults the slot {@code fieldDefaults}, of LinkML class {@code FieldPolicy}, a list that is never null
 */
public record DomainPack(String code, String version, MultilingualText title, String schema, List<AssetKind> assetKinds,
        List<IdentifierScheme> identifierSchemes, List<FilingTypeDeclaration> filingTypes,
        List<EntitlementClassDeclaration> entitlementClasses, List<String> paymentStatuses, List<String> reviewStatuses,
        List<String> partyRoles, List<String> evidenceTypes, List<String> linkTypes, List<FieldPolicy> fieldDefaults) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public DomainPack {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(schema, "schema");
        assetKinds = assetKinds == null ? List.of() : List.copyOf(assetKinds);
        identifierSchemes = identifierSchemes == null ? List.of() : List.copyOf(identifierSchemes);
        filingTypes = filingTypes == null ? List.of() : List.copyOf(filingTypes);
        entitlementClasses = entitlementClasses == null ? List.of() : List.copyOf(entitlementClasses);
        paymentStatuses = paymentStatuses == null ? List.of() : List.copyOf(paymentStatuses);
        reviewStatuses = reviewStatuses == null ? List.of() : List.copyOf(reviewStatuses);
        partyRoles = partyRoles == null ? List.of() : List.copyOf(partyRoles);
        evidenceTypes = evidenceTypes == null ? List.of() : List.copyOf(evidenceTypes);
        linkTypes = linkTypes == null ? List.of() : List.copyOf(linkTypes);
        fieldDefaults = fieldDefaults == null ? List.of() : List.copyOf(fieldDefaults);
    }
}
