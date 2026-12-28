// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnTransformer;

/** A row of the outbox, in the layout of the Debezium outbox event router (CAP-410). */
@Entity
@Table(name = "outbox_event", schema = "registry")
public class OutboxEventEntity {

    /** Creates an empty entity, for JPA. */
    public OutboxEventEntity() {
    }

    /** The id of the event, which is the CloudEvents id. */
    @Id
    public UUID id;

    /** The aggregate type. */
    @Column(name = "aggregatetype", nullable = false)
    public String aggregateType;

    /** The aggregate id: the filing id. */
    @Column(name = "aggregateid", nullable = false)
    public String aggregateId;

    /** The CloudEvents type. */
    @Column(name = "type", nullable = false)
    public String type;

    /** The CloudEvents envelope, as JSON. */
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String payload;

    /** The instant of the write. */
    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    /** The instant the relay published the event. */
    @Column(name = "published_at")
    public Instant publishedAt;
}
