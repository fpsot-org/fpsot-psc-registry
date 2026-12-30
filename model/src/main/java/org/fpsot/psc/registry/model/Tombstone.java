// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Tombstone} of the registry model, version 0.2.0.
 *
 * @param filingId the slot {@code filingId}, of LinkML type {@code Uuid}, required
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param sequence the slot {@code sequence}, of LinkML type {@code integer}, required
 * @param filingType the slot {@code filingType}, of LinkML type {@code CodeValue}, required
 * @param category the slot {@code category}, of LinkML enumeration {@code FilingCategory}, required
 * @param effectiveAt the slot {@code effectiveAt}, of LinkML type {@code Instant}, required
 * @param completedAt the slot {@code completedAt}, of LinkML type {@code Instant}, required
 * @param commitment the slot {@code commitment}, of LinkML type {@code Sha256Digest}, required
 * @param previousCommitment the slot {@code previousCommitment}, of LinkML type {@code Sha256Digest}
 * @param opened the slot {@code opened}, of LinkML class {@code RowReference}, a list that is never null
 * @param ended the slot {@code ended}, of LinkML class {@code RowReference}, a list that is never null
 * @param destroyedByFiling the slot {@code destroyedByFiling}, of LinkML type {@code Uuid}, required
 * @param corrects the slot {@code corrects}, of LinkML type {@code Uuid}
 * @param restated the slot {@code restated}, of LinkML class {@code RestatedReference}, a list that is never null
 */
public record Tombstone(String filingId, String registerCode, long sequence, String filingType, FilingCategory category,
        Instant effectiveAt, Instant completedAt, String commitment, String previousCommitment, List<RowReference> opened,
        List<RowReference> ended, String destroyedByFiling, String corrects, List<RestatedReference> restated) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Tombstone {
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingType, "filingType");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        Objects.requireNonNull(completedAt, "completedAt");
        Objects.requireNonNull(commitment, "commitment");
        Objects.requireNonNull(destroyedByFiling, "destroyedByFiling");
        opened = opened == null ? List.of() : List.copyOf(opened);
        ended = ended == null ? List.of() : List.copyOf(ended);
        restated = restated == null ? List.of() : List.copyOf(restated);
    }
}
