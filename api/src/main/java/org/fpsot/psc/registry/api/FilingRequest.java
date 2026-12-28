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
 * The register sets the rest: {@code createdAt}, {@code updatedAt}, {@code submittedAt} from the clock port (REG-023),
 * {@code sequence}, {@code previousCommitment}, {@code completedAt}, {@code deadlineStatus}, and {@code decisionIds}
 * from the decision port (REG-026). It also sets each optional value below that the request leaves {@code null}. The
 * {@code changes} are a proposal that the register checks against the pack and the state. Use {@link #builder} for the
 * common case.
 *
 * @param id the id of the filing, a UUID of version 7, or {@code null} for the register to generate one; the register
 *        checks that it is unique
 * @param extensions the extension slots, or {@code null}
 * @param registerCode the register, required
 * @param filingType the filing type, from the catalog of the pack, required
 * @param category the category of the filing type, required
 * @param effectiveAt when the legal act takes effect, required
 * @param processingStatus the initial processing status, or {@code null} for {@code received}
 * @param paymentStatus the payment status, or {@code null} for the default of the profile
 * @param reviewStatus the review status, or {@code null} for the default of the profile
 * @param actorId the actor who files, an opaque identifier (IAM-091), required
 * @param onBehalfOfPartyId the party for whom the actor files, required
 * @param authority the authority under which the actor files, required
 * @param parties the parties of the filing and their roles
 * @param transferCause the cause of a transfer, or {@code null}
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
        FilingCategory category, Instant effectiveAt, ProcessingStatus processingStatus, String paymentStatus,
        String reviewStatus, String actorId, String onBehalfOfPartyId, FilingAuthority authority,
        List<FilingParty> parties, String transferCause, List<EvidenceReference> evidence, String corrects,
        RowReference declaredFor, List<DestructionTarget> destructionTargets, List<RetainedFiling> retainedFilings,
        List<String> destroys, LegalSource legalBasis, Instant legalHoldCheckedAt,
        List<ExportRecord> exportsBeforeDestruction, MigrationSource migratedFrom, FilingChanges changes) {

    /**
     * Creates the request: a missing required value, or an id that is not a lowercase UUID of version 7, is rejected.
     */
    public FilingRequest {
        if (id != null) {
            Codes.uuidV7(id, "id");
        }
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingType, "filingType");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(onBehalfOfPartyId, "onBehalfOfPartyId");
        Objects.requireNonNull(authority, "authority");
        parties = parties == null ? List.of() : List.copyOf(parties);
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        destructionTargets = destructionTargets == null ? List.of() : List.copyOf(destructionTargets);
        retainedFilings = retainedFilings == null ? List.of() : List.copyOf(retainedFilings);
        destroys = destroys == null ? List.of() : List.copyOf(destroys);
        exportsBeforeDestruction = exportsBeforeDestruction == null ? List.of() : List.copyOf(exportsBeforeDestruction);
    }

    /**
     * Starts a request with its required values; every other value starts empty.
     *
     * @param registerCode the register
     * @param filingType the filing type
     * @param category the category of the filing type
     * @param effectiveAt when the legal act takes effect
     * @param actorId the actor who files
     * @param onBehalfOfPartyId the party for whom the actor files
     * @param authority the authority under which the actor files
     * @return a builder
     */
    public static Builder builder(String registerCode, String filingType, FilingCategory category, Instant effectiveAt,
            String actorId, String onBehalfOfPartyId, FilingAuthority authority) {
        return new Builder(registerCode, filingType, category, effectiveAt, actorId, onBehalfOfPartyId, authority);
    }

    /**
     * Builds a {@link FilingRequest}; each setter returns the builder, and {@link #build()} runs the checks.
     */
    public static final class Builder {

        private final String registerCode;
        private final String filingType;
        private final FilingCategory category;
        private final Instant effectiveAt;
        private final String actorId;
        private final String onBehalfOfPartyId;
        private final FilingAuthority authority;
        private String id;
        private Extensions extensions;
        private ProcessingStatus processingStatus;
        private String paymentStatus;
        private String reviewStatus;
        private List<FilingParty> parties;
        private String transferCause;
        private List<EvidenceReference> evidence;
        private String corrects;
        private RowReference declaredFor;
        private List<DestructionTarget> destructionTargets;
        private List<RetainedFiling> retainedFilings;
        private List<String> destroys;
        private LegalSource legalBasis;
        private Instant legalHoldCheckedAt;
        private List<ExportRecord> exportsBeforeDestruction;
        private MigrationSource migratedFrom;
        private FilingChanges changes;

        private Builder(String registerCode, String filingType, FilingCategory category, Instant effectiveAt,
                String actorId, String onBehalfOfPartyId, FilingAuthority authority) {
            this.registerCode = registerCode;
            this.filingType = filingType;
            this.category = category;
            this.effectiveAt = effectiveAt;
            this.actorId = actorId;
            this.onBehalfOfPartyId = onBehalfOfPartyId;
            this.authority = authority;
        }

        /**
         * Sets the id of the filing.
         *
         * @param value a UUID of version 7
         * @return this builder
         */
        public Builder id(String value) {
            this.id = value;
            return this;
        }

        /**
         * Sets the extension slots.
         *
         * @param value the extensions
         * @return this builder
         */
        public Builder extensions(Extensions value) {
            this.extensions = value;
            return this;
        }

        /**
         * Sets the initial processing status.
         *
         * @param value the status
         * @return this builder
         */
        public Builder processingStatus(ProcessingStatus value) {
            this.processingStatus = value;
            return this;
        }

        /**
         * Sets the payment status.
         *
         * @param value the status code
         * @return this builder
         */
        public Builder paymentStatus(String value) {
            this.paymentStatus = value;
            return this;
        }

        /**
         * Sets the review status.
         *
         * @param value the status code
         * @return this builder
         */
        public Builder reviewStatus(String value) {
            this.reviewStatus = value;
            return this;
        }

        /**
         * Sets the parties of the filing.
         *
         * @param value the parties and their roles
         * @return this builder
         */
        public Builder parties(List<FilingParty> value) {
            this.parties = value;
            return this;
        }

        /**
         * Sets the cause of a transfer.
         *
         * @param value the cause code
         * @return this builder
         */
        public Builder transferCause(String value) {
            this.transferCause = value;
            return this;
        }

        /**
         * Sets the evidence the filing references.
         *
         * @param value the evidence references
         * @return this builder
         */
        public Builder evidence(List<EvidenceReference> value) {
            this.evidence = value;
            return this;
        }

        /**
         * Sets the filing that a correction replaces.
         *
         * @param value the id of the corrected filing
         * @return this builder
         */
        public Builder corrects(String value) {
            this.corrects = value;
            return this;
        }

        /**
         * Sets the row that a holder declaration is for.
         *
         * @param value the row
         * @return this builder
         */
        public Builder declaredFor(RowReference value) {
            this.declaredFor = value;
            return this;
        }

        /**
         * Sets what a destruction filing destroys.
         *
         * @param value the destruction targets
         * @return this builder
         */
        public Builder destructionTargets(List<DestructionTarget> value) {
            this.destructionTargets = value;
            return this;
        }

        /**
         * Sets the filings that a destruction filing keeps.
         *
         * @param value the retained filings
         * @return this builder
         */
        public Builder retainedFilings(List<RetainedFiling> value) {
            this.retainedFilings = value;
            return this;
        }

        /**
         * Sets the filings that a destruction filing destroys.
         *
         * @param value the ids of the destroyed filings
         * @return this builder
         */
        public Builder destroys(List<String> value) {
            this.destroys = value;
            return this;
        }

        /**
         * Sets the legal source of a destruction.
         *
         * @param value the legal source
         * @return this builder
         */
        public Builder legalBasis(LegalSource value) {
            this.legalBasis = value;
            return this;
        }

        /**
         * Sets when the legal holds were checked before a destruction.
         *
         * @param value the instant
         * @return this builder
         */
        public Builder legalHoldCheckedAt(Instant value) {
            this.legalHoldCheckedAt = value;
            return this;
        }

        /**
         * Sets the exports made before a destruction.
         *
         * @param value the export records
         * @return this builder
         */
        public Builder exportsBeforeDestruction(List<ExportRecord> value) {
            this.exportsBeforeDestruction = value;
            return this;
        }

        /**
         * Sets the source of a migrated filing.
         *
         * @param value the migration source
         * @return this builder
         */
        public Builder migratedFrom(MigrationSource value) {
            this.migratedFrom = value;
            return this;
        }

        /**
         * Sets the rows that the filing proposes to open, end and restate.
         *
         * @param value the proposed changes
         * @return this builder
         */
        public Builder changes(FilingChanges value) {
            this.changes = value;
            return this;
        }

        /**
         * Builds the request and runs its checks.
         *
         * @return the request
         */
        public FilingRequest build() {
            return new FilingRequest(id, extensions, registerCode, filingType, category, effectiveAt, processingStatus,
                    paymentStatus, reviewStatus, actorId, onBehalfOfPartyId, authority, parties, transferCause, evidence,
                    corrects, declaredFor, destructionTargets, retainedFilings, destroys, legalBasis,
                    legalHoldCheckedAt, exportsBeforeDestruction, migratedFrom, changes);
        }
    }
}
