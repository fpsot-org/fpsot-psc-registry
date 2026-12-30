// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.SearchRecord;

/** The search records, the extracts and the outbox of the registers. */
interface RecordStore {

    /**
     * Stores a search record (REG-080).
     *
     * @param search the record
     */
    void saveSearch(SearchRecord search);

    /**
     * Returns a search record.
     *
     * @param id the id of the record
     * @return the record, if any
     */
    Optional<SearchRecord> search(String id);

    /**
     * Stores an extract with the salt and the commitment that seal it.
     *
     * @param extract the extract
     * @param salt the salt of the commitment
     * @param commitment the commitment over the canonical extract, in hex
     */
    void saveExtract(Extract extract, byte[] salt, String commitment);

    /**
     * Returns an extract.
     *
     * @param id the id of the extract
     * @return the extract, if any
     */
    Optional<Extract> extract(String id);

    /**
     * Writes a row of the outbox, in the transaction of the caller (CAP-410).
     *
     * @param row the row
     */
    void outbox(OutboxRow row);

    /**
     * A row of the outbox, in the layout of the Debezium outbox event router.
     *
     * @param id the id of the event, which is the CloudEvents id
     * @param aggregateType the type of the aggregate, {@code filing}
     * @param aggregateId the id of the filing
     * @param type the CloudEvents type
     * @param payload the CloudEvents envelope as JSON
     * @param createdAt the instant of the write
     */
    record OutboxRow(UUID id, String aggregateType, String aggregateId, String type, String payload,
            Instant createdAt) {

        /** Checks the required components. */
        public OutboxRow {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(aggregateType, "aggregateType");
            Objects.requireNonNull(aggregateId, "aggregateId");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(payload, "payload");
            Objects.requireNonNull(createdAt, "createdAt");
        }
    }
}
