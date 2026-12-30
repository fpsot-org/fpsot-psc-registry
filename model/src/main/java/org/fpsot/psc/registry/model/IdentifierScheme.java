// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code IdentifierScheme} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param issuer the slot {@code issuer}, of LinkML type {@code string}, required
 * @param format the slot {@code format}, of LinkML type {@code string}
 * @param formatVerified the slot {@code formatVerified}, of LinkML type {@code boolean}, required
 * @param checkDigit the slot {@code checkDigit}, of LinkML type {@code CodeValue}, required
 * @param uniquenessScope the slot {@code uniquenessScope}, of LinkML enumeration {@code UniquenessScope}, required
 * @param normalization the slot {@code normalization}, of LinkML enumeration {@code NormalizationStep}, a list that is never
 *        null
 */
public record IdentifierScheme(String code, MultilingualText title, String issuer, String format, boolean formatVerified,
        String checkDigit, UniquenessScope uniquenessScope, List<NormalizationStep> normalization) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public IdentifierScheme {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(checkDigit, "checkDigit");
        Objects.requireNonNull(uniquenessScope, "uniquenessScope");
        normalization = normalization == null ? List.of() : List.copyOf(normalization);
    }
}
