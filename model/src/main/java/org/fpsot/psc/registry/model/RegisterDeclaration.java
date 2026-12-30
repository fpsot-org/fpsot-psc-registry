// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code RegisterDeclaration} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param pack the slot {@code pack}, of LinkML class {@code PackReference}, required
 * @param legalInstruments the slot {@code legalInstruments}, of LinkML type {@code CodeValue}, a list that is never null
 * @param legalEffect the slot {@code legalEffect}, of LinkML enumeration {@code LegalEffect}, required
 * @param legalEffectSources the slot {@code legalEffectSources}, of LinkML type {@code CodeValue}, a list that is never null
 * @param publicityRegime the slot {@code publicityRegime}, of LinkML enumeration {@code PublicityRegime}, required
 * @param publicitySources the slot {@code publicitySources}, of LinkML type {@code CodeValue}, a list that is never null
 * @param sealProfile the slot {@code sealProfile}, of LinkML enumeration {@code SealProfile}, required
 * @param timeZone the slot {@code timeZone}, of LinkML type {@code TimeZoneName}, required
 * @param tenancies the slot {@code tenancies}, of LinkML type {@code CodeValue}, a list that is never null
 * @param externalRightsRegisters the slot {@code externalRightsRegisters}, of LinkML class {@code ExternalRegister}, a list
 *        that is never null
 * @param fieldPolicies the slot {@code fieldPolicies}, of LinkML class {@code FieldPolicy}, a list that is never null
 * @param accessPolicies the slot {@code accessPolicies}, of LinkML class {@code AccessPolicy}, a list that is never null
 * @param searchModes the slot {@code searchModes}, of LinkML class {@code SearchMode}, a list that is never null
 * @param retentionClasses the slot {@code retentionClasses}, of LinkML class {@code RetentionClass}, a list that is never null
 * @param terms the slot {@code terms}, of LinkML class {@code EntitlementTerm}, a list that is never null
 * @param deadlines the slot {@code deadlines}, of LinkML class {@code Deadline}, a list that is never null
 * @param scheduledExpiries the slot {@code scheduledExpiries}, of LinkML class {@code ScheduledExpiry}, a list that is never
 *        null
 */
public record RegisterDeclaration(String code, MultilingualText title, PackReference pack, List<String> legalInstruments,
        LegalEffect legalEffect, List<String> legalEffectSources, PublicityRegime publicityRegime,
        List<String> publicitySources, SealProfile sealProfile, String timeZone, List<String> tenancies,
        List<ExternalRegister> externalRightsRegisters, List<FieldPolicy> fieldPolicies, List<AccessPolicy> accessPolicies,
        List<SearchMode> searchModes, List<RetentionClass> retentionClasses, List<EntitlementTerm> terms,
        List<Deadline> deadlines, List<ScheduledExpiry> scheduledExpiries) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public RegisterDeclaration {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(legalEffect, "legalEffect");
        Objects.requireNonNull(publicityRegime, "publicityRegime");
        Objects.requireNonNull(sealProfile, "sealProfile");
        Objects.requireNonNull(timeZone, "timeZone");
        legalInstruments = legalInstruments == null ? List.of() : List.copyOf(legalInstruments);
        legalEffectSources = legalEffectSources == null ? List.of() : List.copyOf(legalEffectSources);
        publicitySources = publicitySources == null ? List.of() : List.copyOf(publicitySources);
        tenancies = tenancies == null ? List.of() : List.copyOf(tenancies);
        externalRightsRegisters = externalRightsRegisters == null ? List.of() : List.copyOf(externalRightsRegisters);
        fieldPolicies = fieldPolicies == null ? List.of() : List.copyOf(fieldPolicies);
        accessPolicies = accessPolicies == null ? List.of() : List.copyOf(accessPolicies);
        searchModes = searchModes == null ? List.of() : List.copyOf(searchModes);
        retentionClasses = retentionClasses == null ? List.of() : List.copyOf(retentionClasses);
        terms = terms == null ? List.of() : List.copyOf(terms);
        deadlines = deadlines == null ? List.of() : List.copyOf(deadlines);
        scheduledExpiries = scheduledExpiries == null ? List.of() : List.copyOf(scheduledExpiries);
    }
}
