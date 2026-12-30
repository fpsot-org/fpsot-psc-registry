// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.persistence.EntityManager;

import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.runtime.entity.ExtractEntity;
import org.fpsot.psc.registry.runtime.entity.OutboxEventEntity;
import org.fpsot.psc.registry.runtime.entity.SearchRecordEntity;

import io.quarkus.hibernate.orm.PersistenceUnit;

/** The search records, the extracts and the outbox in the persistence unit {@code registry}. */
@ApplicationScoped
class JpaRecordStore implements RecordStore {

    private final Instance<EntityManager> em;
    private volatile EntityManager resolved;

    JpaRecordStore(@PersistenceUnit("registry") Instance<EntityManager> em) {
        this.em = em;
    }

    /** Looks the persistence unit up on first use, so that the bean exists while the unit is inactive. */
    private EntityManager em() {
        EntityManager e = resolved;
        if (e == null) {
            e = em.get();
            resolved = e;
        }
        return e;
    }

    @Override
    public void saveSearch(SearchRecord search) {
        SearchRecordEntity e = new SearchRecordEntity();
        e.id = UUID.fromString(search.id());
        e.registerCode = search.registerCode();
        e.mode = search.mode();
        e.executedAt = search.executedAt();
        e.lastFilingSequence = search.lastFilingSequence();
        e.document = Json.write(search);
        em().persist(e);
    }

    @Override
    public Optional<SearchRecord> search(String id) {
        return Optional.ofNullable(em().find(SearchRecordEntity.class, UUID.fromString(id)))
                .map(e -> Json.read(e.document, SearchRecord.class));
    }

    @Override
    public void saveExtract(Extract extract, byte[] salt, String commitment) {
        ExtractEntity e = new ExtractEntity();
        e.id = UUID.fromString(extract.id());
        e.registerCode = extract.registerCode();
        e.extractType = extract.extractType();
        e.issuedAt = extract.issuedAt();
        e.salt = salt.clone();
        e.commitment = commitment;
        e.document = Json.write(extract);
        em().persist(e);
    }

    @Override
    public Optional<Extract> extract(String id) {
        return Optional.ofNullable(em().find(ExtractEntity.class, UUID.fromString(id)))
                .map(e -> Json.read(e.document, Extract.class));
    }

    @Override
    public void outbox(OutboxRow row) {
        OutboxEventEntity e = new OutboxEventEntity();
        e.id = row.id();
        e.aggregateType = row.aggregateType();
        e.aggregateId = row.aggregateId();
        e.type = row.type();
        e.payload = row.payload();
        e.createdAt = row.createdAt();
        em().persist(e);
    }
}
