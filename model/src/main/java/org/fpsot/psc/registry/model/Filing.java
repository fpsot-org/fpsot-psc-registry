// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Filing} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param filingType the slot {@code filingType}, of LinkML type {@code CodeValue}, required
 * @param category the slot {@code category}, of LinkML enumeration {@code FilingCategory}, required
 * @param sequence the slot {@code sequence}, of LinkML type {@code integer}
 * @param previousCommitment the slot {@code previousCommitment}, of LinkML type {@code Sha256Digest}
 * @param submittedAt the slot {@code submittedAt}, of LinkML type {@code Instant}, required
 * @param effectiveAt the slot {@code effectiveAt}, of LinkML type {@code Instant}, required
 * @param completedAt the slot {@code completedAt}, of LinkML type {@code Instant}
 * @param processingStatus the slot {@code processingStatus}, of LinkML enumeration {@code ProcessingStatus}, required
 * @param paymentStatus the slot {@code paymentStatus}, of LinkML type {@code CodeValue}, required
 * @param reviewStatus the slot {@code reviewStatus}, of LinkML type {@code CodeValue}, required
 * @param actorId the slot {@code actorId}, of LinkML type {@code OpaqueId}, required
 * @param onBehalfOfPartyId the slot {@code onBehalfOfPartyId}, the identifier of a {@code Party}, required
 * @param authority the slot {@code authority}, of LinkML class {@code FilingAuthority}, required
 * @param parties the slot {@code parties}, of LinkML class {@code FilingParty}, a list that is never null
 * @param transferCause the slot {@code transferCause}, of LinkML type {@code CodeValue}
 * @param deadlineStatus the slot {@code deadlineStatus}, of LinkML enumeration {@code DeadlineStatus}
 * @param decisionIds the slot {@code decisionIds}, of LinkML type {@code Uuid}, a list that is never null
 * @param evidence the slot {@code evidence}, of LinkML class {@code EvidenceReference}, a list that is never null
 * @param corrects the slot {@code corrects}, of LinkML type {@code Uuid}
 * @param declaredFor the slot {@code declaredFor}, of LinkML class {@code RowReference}
 * @param destructionTargets the slot {@code destructionTargets}, of LinkML class {@code DestructionTarget}, a list that is
 *        never null
 * @param retainedFilings the slot {@code retainedFilings}, of LinkML class {@code RetainedFiling}, a list that is never null
 * @param destroys the slot {@code destroys}, of LinkML type {@code Uuid}, a list that is never null
 * @param legalBasis the slot {@code legalBasis}, of LinkML class {@code LegalSource}
 * @param legalHoldCheckedAt the slot {@code legalHoldCheckedAt}, of LinkML type {@code Instant}
 * @param exportsBeforeDestruction the slot {@code exportsBeforeDestruction}, of LinkML class {@code ExportRecord}, a list that
 *        is never null
 * @param migratedFrom the slot {@code migratedFrom}, of LinkML class {@code MigrationSource}
 * @param changes the slot {@code changes}, of LinkML class {@code FilingChanges}
 */
public record Filing(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String registerCode,
        String filingType, FilingCategory category, Long sequence, String previousCommitment, Instant submittedAt,
        Instant effectiveAt, Instant completedAt, ProcessingStatus processingStatus, String paymentStatus, String reviewStatus,
        String actorId, String onBehalfOfPartyId, FilingAuthority authority, List<FilingParty> parties, String transferCause,
        DeadlineStatus deadlineStatus, List<String> decisionIds, List<EvidenceReference> evidence, String corrects,
        RowReference declaredFor, List<DestructionTarget> destructionTargets, List<RetainedFiling> retainedFilings,
        List<String> destroys, LegalSource legalBasis, Instant legalHoldCheckedAt, List<ExportRecord> exportsBeforeDestruction,
        MigrationSource migratedFrom, FilingChanges changes) implements Entity {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Filing {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingType, "filingType");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(submittedAt, "submittedAt");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        Objects.requireNonNull(processingStatus, "processingStatus");
        Objects.requireNonNull(paymentStatus, "paymentStatus");
        Objects.requireNonNull(reviewStatus, "reviewStatus");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(onBehalfOfPartyId, "onBehalfOfPartyId");
        Objects.requireNonNull(authority, "authority");
        parties = parties == null ? List.of() : List.copyOf(parties);
        decisionIds = decisionIds == null ? List.of() : List.copyOf(decisionIds);
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        destructionTargets = destructionTargets == null ? List.of() : List.copyOf(destructionTargets);
        retainedFilings = retainedFilings == null ? List.of() : List.copyOf(retainedFilings);
        destroys = destroys == null ? List.of() : List.copyOf(destroys);
        exportsBeforeDestruction = exportsBeforeDestruction == null ? List.of() : List.copyOf(exportsBeforeDestruction);
    }
}
