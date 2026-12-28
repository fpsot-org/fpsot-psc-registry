// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.fpsot.psc.registry.model.Filing;

/**
 * The filings of the registers and the idempotency keys of the writes.
 *
 * <p>
 * Every method except {@link #reserve} runs in the transaction of its caller. The JPA implementation keeps each
 * filing in its sealed canonical form.
 */
interface FilingStore {

    /**
     * Returns a filing whose content the register holds.
     *
     * @param id the filing id
     * @return the filing, or empty when it is unknown or destroyed
     */
    Optional<Filing> find(String id);

    /**
     * Returns a filing and locks it until the end of the transaction.
     *
     * @param id the filing id
     * @return the filing, or empty when it is unknown or destroyed
     */
    Optional<Filing> findForUpdate(String id);

    /**
     * Stores a new filing.
     *
     * @param filing the filing
     * @param idempotencyKey the key of the submission
     */
    void insert(Filing filing, String idempotencyKey);

    /**
     * Replaces a stored filing.
     *
     * @param filing the new form of the filing
     * @param rejectionReason the reason of a rejection, or null
     * @param sealedBytes the exact bytes that the seal covers, for a final status, or null
     */
    void update(Filing filing, String rejectionReason, byte[] sealedBytes);

    /**
     * Returns the reason that a rejected filing was given.
     *
     * @param id the filing id
     * @return the reason, if any
     */
    Optional<String> rejectionReason(String id);

    /**
     * Destroys the content of a filing and its salt; its chain entry stays (LOG-081).
     *
     * @param id the filing id
     */
    void delete(String id);

    /**
     * Returns the completed filings of a register whose content it holds, in order of sequence.
     *
     * @param registerCode the register code
     * @return the filings
     */
    List<Filing> completed(String registerCode);

    /**
     * Serializes the completions of a register until the end of the transaction.
     *
     * @param registerCode the register code
     */
    void lockRegister(String registerCode);

    /**
     * Returns the record of an idempotency key.
     *
     * @param operation the operation, such as {@code submit}
     * @param scope the scope of the key, such as a register code or a filing id
     * @param key the key
     * @return the record, if any
     */
    Optional<KeyRecord> key(String operation, String scope, String key);

    /**
     * Reserves an idempotency key in its own transaction, so that a concurrent request sees it in flight.
     *
     * @param record the record, not done
     * @return false when the key is already reserved
     */
    boolean reserve(KeyRecord record);

    /**
     * Marks a reserved key as done, in the transaction of the caller.
     *
     * @param operation the operation
     * @param scope the scope
     * @param key the key
     * @param targetId the id of the record that the operation wrote
     * @param at the instant of the end
     */
    void finish(String operation, String scope, String key, String targetId, Instant at);

    /**
     * Releases a reserved key whose operation wrote nothing, in its own transaction.
     *
     * @param operation the operation
     * @param scope the scope
     * @param key the key
     */
    void release(String operation, String scope, String key);

    /**
     * The record of an idempotency key (CAP-503).
     *
     * @param operation the operation
     * @param scope the scope of the key
     * @param key the key
     * @param digest the SHA-256 of the canonical request, in hex
     * @param targetId the id of the record that the operation writes
     * @param done whether the operation committed
     * @param reservedAt the instant of the reservation
     */
    record KeyRecord(String operation, String scope, String key, String digest, String targetId, boolean done,
            Instant reservedAt) {

        /** Checks the required components. */
        public KeyRecord {
            Objects.requireNonNull(operation, "operation");
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(digest, "digest");
            Objects.requireNonNull(targetId, "targetId");
            Objects.requireNonNull(reservedAt, "reservedAt");
        }
    }
}
