// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * The data of the event {@code org.fpsot.registry.filing.recorded}: a filing reached a final processing status
 * (REG-102).
 *
 * <p>
 * The components are the properties of the published schema, with the same names. The optional ones are {@code null}
 * when absent, and an empty {@code destroyedFilingIds} is left out of the JSON. Enumerations serialize as their
 * {@code code()}, and instants as UTC timestamps such as {@code 2026-06-26T15:00:00Z}.
 *
 * @param filingId the id of the filing
 * @param registerCode the register
 * @param filingType the filing type, from the catalog of the pack
 * @param category the category of the filing type
 * @param sequence the number of the filing in its register, 1 or more
 * @param processingStatus the final processing status: completed, rejected or withdrawn
 * @param paymentStatus the payment status, or {@code null}
 * @param reviewStatus the review status, or {@code null}
 * @param deadlineStatus whether the filing met its deadline, or {@code null}
 * @param submittedAt when the register received the filing
 * @param effectiveAt when the legal act takes effect
 * @param completedAt when the filing reached its final status
 * @param correctsFilingId the filing that a correction replaces, or {@code null}
 * @param destroyedFilingIds the filings that a destruction filing destroyed, empty for other filings
 */
public record FilingRecordedEvent(String filingId, String registerCode, String filingType, FilingCategory category,
        long sequence, ProcessingStatus processingStatus, String paymentStatus, String reviewStatus,
        DeadlineStatus deadlineStatus, Instant submittedAt, Instant effectiveAt, Instant completedAt,
        String correctsFilingId, List<String> destroyedFilingIds) implements RegistryEvent {

    /** The CloudEvents type of this event. */
    public static final String TYPE = "org.fpsot.registry.filing.recorded";

    private static final Set<ProcessingStatus> FINAL = EnumSet.of(ProcessingStatus.COMPLETED, ProcessingStatus.REJECTED,
            ProcessingStatus.WITHDRAWN);

    /**
     * Creates the event data: a missing required value, a value outside its schema pattern, or a status that is not
     * final is rejected.
     */
    public FilingRecordedEvent {
        Checks.uuid(filingId, "filingId");
        Checks.code(registerCode, "registerCode");
        Checks.code(filingType, "filingType");
        Objects.requireNonNull(category, "category");
        Checks.sequence(sequence);
        Objects.requireNonNull(processingStatus, "processingStatus");
        if (!FINAL.contains(processingStatus)) {
            throw new IllegalArgumentException("processingStatus must be final: " + processingStatus.code());
        }
        Checks.optionalCode(paymentStatus, "paymentStatus");
        Checks.optionalCode(reviewStatus, "reviewStatus");
        Objects.requireNonNull(submittedAt, "submittedAt");
        Objects.requireNonNull(effectiveAt, "effectiveAt");
        Objects.requireNonNull(completedAt, "completedAt");
        if (correctsFilingId != null) {
            Checks.uuid(correctsFilingId, "correctsFilingId");
        }
        destroyedFilingIds = destroyedFilingIds == null ? List.of() : List.copyOf(destroyedFilingIds);
        destroyedFilingIds.forEach(id -> Checks.uuid(id, "destroyedFilingIds"));
    }

    /**
     * Builds the event data of a filing at its final status, keeping only the properties the schema allows.
     *
     * <p>
     * The parties, the actor, the evidence and the changes of the filing never reach the event (REG-103).
     *
     * @param filing a filing at a final status, with its sequence and completion instant
     * @return the event data
     */
    public static FilingRecordedEvent from(Filing filing) {
        Objects.requireNonNull(filing, "filing");
        Long sequence = Objects.requireNonNull(filing.sequence(), "sequence");
        return new FilingRecordedEvent(filing.id(), filing.registerCode(), filing.filingType(), filing.category(), sequence,
                filing.processingStatus(), filing.paymentStatus(), filing.reviewStatus(), filing.deadlineStatus(),
                filing.submittedAt(), filing.effectiveAt(), filing.completedAt(), filing.corrects(), filing.destroys());
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public String dataSchema() {
        return RegistryEvent.schemaIdOf(TYPE);
    }

    @Override
    public String schemaResource() {
        return RegistryEvent.schemaResourceOf(TYPE);
    }
}
