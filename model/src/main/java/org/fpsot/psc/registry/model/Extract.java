// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Extract} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param extractType the slot {@code extractType}, of LinkML type {@code CodeValue}, required
 * @param subjects the slot {@code subjects}, of LinkML class {@code RowReference}, a list that is never null
 * @param view the slot {@code view}, of LinkML enumeration {@code VisibilityClass}, required
 * @param accessPolicy the slot {@code accessPolicy}, of LinkML type {@code CodeValue}
 * @param validAt the slot {@code validAt}, of LinkML type {@code Instant}, required
 * @param recordedAt the slot {@code recordedAt}, of LinkML type {@code Instant}, required
 * @param lastFilingSequence the slot {@code lastFilingSequence}, of LinkML type {@code integer}, required
 * @param lastFilingId the slot {@code lastFilingId}, of LinkML type {@code Uuid}
 * @param fields the slot {@code fields}, of LinkML class {@code ExtractField}, a list that is never null
 * @param omissions the slot {@code omissions}, of LinkML class {@code Omission}, a list that is never null
 * @param issuedAt the slot {@code issuedAt}, of LinkML type {@code Instant}, required
 */
public record Extract(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String registerCode,
        String extractType, List<RowReference> subjects, VisibilityClass view, String accessPolicy, Instant validAt,
        Instant recordedAt, long lastFilingSequence, String lastFilingId, List<ExtractField> fields, List<Omission> omissions,
        Instant issuedAt) implements Entity {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Extract {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(extractType, "extractType");
        Objects.requireNonNull(view, "view");
        Objects.requireNonNull(validAt, "validAt");
        Objects.requireNonNull(recordedAt, "recordedAt");
        Objects.requireNonNull(issuedAt, "issuedAt");
        subjects = subjects == null ? List.of() : List.copyOf(subjects);
        fields = fields == null ? List.of() : List.copyOf(fields);
        omissions = omissions == null ? List.of() : List.copyOf(omissions);
    }
}
