// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code FieldPolicy} of the registry model, version 0.2.0.
 *
 * @param path the slot {@code path}, of LinkML type {@code FieldPath}, required
 * @param visibility the slot {@code visibility}, of LinkML enumeration {@code VisibilityClass}, required
 * @param opposable the slot {@code opposable}, of LinkML type {@code boolean}, required
 * @param when the slot {@code when}, of LinkML class {@code FieldCondition}
 * @param otherwise the slot {@code otherwise}, of LinkML enumeration {@code VisibilityClass}
 * @param omissionReason the slot {@code omissionReason}, of LinkML enumeration {@code OmissionReason}, required
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}
 */
public record FieldPolicy(String path, VisibilityClass visibility, boolean opposable, FieldCondition when,
        VisibilityClass otherwise, OmissionReason omissionReason, String sourceId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public FieldPolicy {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(omissionReason, "omissionReason");
    }
}
