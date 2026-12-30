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
 * No operation changes the content of a filing or deletes it (REG-104). Every operation states with
 * {@link Idempotent} whether a repeated call is safe, and every operation that is not takes an
 * {@link IdempotencyKey} (CAP-503). An implementation runs each operation in its own transaction (CAP-500).
 *
 * <p>
 * No operation takes the actor from its caller. The actor and the roles are those of the security identity of the
 * current request, through {@link CurrentActor}, in embedded and in remote mode (REG-025). An operation that needs an
 * actor refuses to act without one.
 */
public interface FilingService {

    /**
     * Stores a new filing in its initial processing status, under an idempotency key (REG-104, API-060).
     *
     * <p>
     * Idempotent: the same key with the same request returns the first answer as a {@link SubmitResult.Duplicate}.
     * The same key with another request returns a {@link SubmitResult.Conflict}, and while the first request still
     * runs, a {@link SubmitResult.InFlight}.
     *
     * @param request the filing as the client submits it
     * @param key the idempotency key of the request
     * @return the result of the submission
     */
    @Idempotent(true)
    SubmitResult submit(FilingRequest request, IdempotencyKey key);

    /**
     * Completes or rejects a filing (REG-024).
     *
     * <p>
     * Not idempotent: a second call finds the filing final and returns a {@link CompletionResult.Refused}. Completion
     * computes the changes, assigns the sequence, seals and chains the filing, and emits its events.
     *
     * @param filingId the filing
     * @param key the idempotency key of the request
     * @param request the final status asked for and the reason
     * @return the result of the transition
     */
    @Idempotent(false)
    CompletionResult complete(FilingId filingId, IdempotencyKey key, CompletionRequest request);

    /**
     * Withdraws a filing before its completion, by a change of processing status and never a deletion (REG-104).
     *
     * <p>
     * Not idempotent: a second call finds the filing final and returns a {@link WithdrawResult.Refused}. The actor of
     * the request may withdraw a filing that it submitted; any other actor needs the authorization engine.
     *
     * @param filingId the filing
     * @param key the idempotency key of the request
     * @return the result of the withdrawal
     */
    @Idempotent(false)
    WithdrawResult withdraw(FilingId filingId, IdempotencyKey key);

    /**
     * Reads a filing, or its tombstone once destroyed (REG-027, REG-094).
     *
     * @param filingId the filing
     * @return the filing or its tombstone, or empty when the register holds neither
     */
    @Idempotent(true)
    Optional<FilingView> filing(FilingId filingId);

    /**
     * Reads the state of a register at a valid instant, as the register knew it at a record instant (REG-042).
     *
     * @param registerCode the register
     * @param validAt the instant at which the rows must hold
     * @param recordedAt the instant up to which completed filings count
     * @return the snapshot
     */
    @Idempotent(true)
    StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt);

    /**
     * Reads the light chain of a register, in the order of the sequence (REG-030, REG-032).
     *
     * @param registerCode the register
     * @return one entry for each completed filing, the first one first
     */
    @Idempotent(true)
    List<ChainEntry> chain(RegisterCode registerCode);

    /**
     * Searches a register by one of its search modes and records the search (REG-080 to REG-083).
     *
     * <p>
     * Not idempotent: each search leaves its own {@code SearchRecord}, under REG-082.
     *
     * @param request the search
     * @param key the idempotency key of the request
     * @return the record of the search, whose {@code resultIds} are the rows found
     */
    @Idempotent(false)
    SearchRecord search(SearchRequest request, IdempotencyKey key);

    /**
     * Issues an extract of a register for a view and an access policy (REG-084).
     *
     * <p>
     * Not idempotent: each call issues a new extract with its own id.
     *
     * @param request the extract asked for
     * @param key the idempotency key of the request
     * @return the extract, with each field the view shows and each omission
     */
    @Idempotent(false)
    Extract extract(ExtractRequest request, IdempotencyKey key);
}
