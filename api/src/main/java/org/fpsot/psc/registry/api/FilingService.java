// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;

/**
 * The port through which other capabilities file with a register and read it, in embedded and in remote mode.
 *
 * <p>
 * No operation changes the content of a filing or deletes it (REG-104). Each write states whether it is idempotent
 * with {@link Idempotent}; the reads carry no annotation and are safe to repeat (CAP-503). An implementation runs each
 * operation in its own transaction (CAP-500).
 */
public interface FilingService {

    /**
     * Stores a new filing in its initial processing status, under an idempotency key (REG-104, API-060).
     *
     * <p>
     * Idempotent: the same key with the same request returns the first result as a {@link SubmitResult.Duplicate}, and
     * the same key with another request returns a {@link SubmitResult.Conflict}.
     *
     * @param request the filing as the client submits it
     * @param key the idempotency key of the request
     * @return the result of the submission
     */
    @Idempotent(true)
    SubmitResult submit(FilingRequest request, IdempotencyKey key);

    /**
     * Brings a filing to a final processing status: completed, rejected or withdrawn (REG-024).
     *
     * <p>
     * Not idempotent: a second call finds the filing final and returns {@link CompletionResult.Refused}. Completion
     * computes the changes, assigns the sequence, seals and chains the filing, and emits its events.
     *
     * @param filingId the filing
     * @param request the final status asked for, with the registrar and the reason
     * @return the result of the transition
     */
    @Idempotent(false)
    CompletionResult complete(FilingId filingId, CompletionRequest request);

    /**
     * Withdraws a filing before its completion, by a change of processing status and never a deletion (REG-104).
     *
     * <p>
     * Not idempotent: a second call finds the filing final and returns {@link WithdrawResult.Refused}.
     *
     * @param filingId the filing
     * @return the result of the withdrawal
     */
    @Idempotent(false)
    WithdrawResult withdraw(FilingId filingId);

    /**
     * Reads a filing, or its tombstone once destroyed (REG-027, REG-094).
     *
     * @param filingId the filing
     * @return the filing or its tombstone, or empty when the register holds neither
     */
    Optional<FilingView> filing(FilingId filingId);

    /**
     * Reads the state of a register at a valid instant, as the register knew it at a record instant (REG-042).
     *
     * @param registerCode the register
     * @param validAt the instant at which the rows must hold
     * @param recordedAt the instant up to which completed filings count
     * @return the snapshot
     */
    StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt);

    /**
     * Reads the light chain of a register, in the order of the sequence (REG-030, REG-032).
     *
     * @param registerCode the register
     * @return one entry for each completed filing, the first one first
     */
    List<ChainEntry> chain(RegisterCode registerCode);

    /**
     * Searches a register by one of its search modes (REG-080 to REG-083).
     *
     * <p>
     * It changes no row, but it leaves a {@code SearchRecord} for each search, under REG-082.
     *
     * @param request the search
     * @return the search records that this search left, one in this release
     */
    List<SearchRecord> search(SearchRequest request);

    /**
     * Issues an extract of a register for a view and an access policy (REG-084).
     *
     * @param request the extract asked for
     * @return the extract, with each field the view shows and each omission
     */
    Extract extract(ExtractRequest request);
}
