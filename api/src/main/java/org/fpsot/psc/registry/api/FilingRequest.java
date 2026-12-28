// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.DestructionTarget;
import org.fpsot.psc.registry.model.EvidenceReference;
import org.fpsot.psc.registry.model.ExportRecord;
import org.fpsot.psc.registry.model.Extensions;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.FilingChanges;
import org.fpsot.psc.registry.model.FilingParty;
import org.fpsot.psc.registry.model.LegalSource;
import org.fpsot.psc.registry.model.MigrationSource;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RetainedFiling;
import org.fpsot.psc.registry.model.RowReference;

/**
 * A filing as a client submits it: the slots of {@code Filing} that a client may set (REG-021, REG-022).
 *
 * <p>
 * The register sets the rest: {@code createdAt}, {@code updatedAt}, {@code sequence}, {@code previousCommitment},
 * {@code completedAt} and {@code deadlineStatus}. It also sets each optional value below that the request leaves
 * {@code null}. The {@code changes} are a proposal that the register checks against the pack and the state.
 *
 * @param id the id of the filing, a lowercase UUID, or {@code null} for the register to assign one
 * @param extensions the extension slots, or {@code null}
 * @param registerCode the register, required
 * @param filingType the filing type, from the catalog of the pack, required
 * @param category the category of the filing type, required
 * @param submittedAt when the register received the filing, or {@code null} for the instant of the clock port
 * @param effectiveAt when the legal act takes effect, required
 * @param processingStatus the initial processing status, or {@code null} for {@code received}
 * @param paymentStatus the payment status, or {@code null} for the default of the profile
 * @param reviewStatus the review status, or {@code null} for the default of the profile
 * @param actorId the actor who files, an opaque identifier (IAM-091), required
 * @param onBehalfOfPartyId the party for whom the actor files, required
 * @param authority the authority under which the actor files, required
 * @param parties the parties of the filing and their roles
 * @param transferCause the cause of a transfer, or {@code null}
 * @param decisionIds the decisions that the filing already cites
 * @param evidence the evidence the filing references
 * @param corrects the filing that a correction replaces, or {@code null}
 * @param declaredFor the row that a holder declaration is for, or {@code null}
 * @param destructionTargets what a destruction filing destroys
 * @param retainedFilings the filings that a destruction filing keeps
 * @param destroys the filings that a destruction filing destroys
 * @param legalBasis the legal source of a destruction, or {@code null}
 * @param legalHoldCheckedAt when the legal holds were checked before a destruction, or {@code null}
 * @param exportsBeforeDestruction the exports made before a destruction
 * @param migratedFrom the source of a migrated filing, or {@code null}
 * @param changes the rows that the filing proposes to open, end and restate, or {@code null}
 */
public record FilingRequest(String id, Extensions extensions, String registerCode, String filingType,
        FilingCategory category, Instant submittedAt, Instant effectiveAt, ProcessingStatus processingStatus,
        String paymentStatus, String reviewStatus, String actorId, String onBehalfOfPartyId, FilingAuthority authority,
        List<FilingParty> parties, String transferCause, List<String> decisionIds, List<EvidenceReference> evidence,
        String corrects, RowReference declaredFor, List<DestructionTarget> destructionTargets,
        List<RetainedFiling> retainedFilings, List<String> destroys, LegalSource legalBasis, Instant legalHoldCheckedAt,
        List<ExportRecord> exportsBeforeDestruction, MigrationSource migratedFrom, FilingChanges changes) {

    /**
     * Creates the request: a missing required value, or an id that is not a lowercase UUID, is rejected.
     */
    public FilingRequest {
        if (id != null) {
            Codes.uuid(id, "id");
        }
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingType, "filingType");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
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
