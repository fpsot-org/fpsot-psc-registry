// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.runtime.entity.FilingEntity;
import org.fpsot.psc.registry.runtime.entity.IdempotencyRecordEntity;

import io.quarkus.hibernate.orm.PersistenceUnit;

/** The filings and the idempotency keys in the persistence unit {@code registry}. */
@ApplicationScoped
class JpaFilingStore implements FilingStore {

    private final Instance<EntityManager> em;
    private volatile EntityManager resolved;

    JpaFilingStore(@PersistenceUnit("registry") Instance<EntityManager> em) {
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
    public Optional<Filing> find(String id) {
        return Optional.ofNullable(em().find(FilingEntity.class, UUID.fromString(id))).map(e -> toFiling(e));
    }

    @Override
    public Optional<Filing> findForUpdate(String id) {
        return Optional.ofNullable(em().find(FilingEntity.class, UUID.fromString(id), LockModeType.PESSIMISTIC_WRITE))
                .map(e -> toFiling(e));
    }

    @Override
    public void insert(Filing filing, String idempotencyKey) {
        em().persist(toEntity(filing, idempotencyKey, null, null));
    }

    @Override
    public void update(Filing filing, String rejectionReason, byte[] sealedBytes) {
        FilingEntity stored = em().find(FilingEntity.class, UUID.fromString(filing.id()));
        if (stored == null) {
            throw new IllegalStateException("no filing " + filing.id() + " to update");
        }
        em().merge(toEntity(filing, stored.idempotencyKey,
                rejectionReason != null ? rejectionReason : stored.rejectionReason, sealedBytes));
    }

    @Override
    public Optional<String> rejectionReason(String id) {
        return Optional.ofNullable(em().find(FilingEntity.class, UUID.fromString(id))).map(e -> e.rejectionReason);
    }

    @Override
    public void delete(String id) {
        UUID uuid = UUID.fromString(id);
        em().createQuery("delete from FilingSaltEntity s where s.filingId = :id").setParameter("id", uuid)
                .executeUpdate();
        em().createQuery("delete from FilingEntity f where f.id = :id").setParameter("id", uuid).executeUpdate();
    }

    @Override
    public List<Filing> completed(String registerCode) {
        return em().createQuery("select f from FilingEntity f where f.registerCode = :r and f.processingStatus = :s "
                + "order by f.sequence", FilingEntity.class).setParameter("r", registerCode)
                .setParameter("s", ProcessingStatus.COMPLETED.code()).getResultStream().map(e -> toFiling(e))
                .toList();
    }

    @Override
    public void lockRegister(String registerCode) {
        em().createNativeQuery("SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(?1, 0))) AS l")
                .setParameter(1, "registry:" + registerCode).getSingleResult();
    }

    @Override
    public Optional<KeyRecord> key(String operation, String scope, String key) {
        IdempotencyRecordEntity e = em().find(IdempotencyRecordEntity.class,
                new IdempotencyRecordEntity.Key(operation, scope, key));
        return Optional.ofNullable(e).map(r -> new KeyRecord(r.id.operation, r.id.scope, r.id.idempotencyKey,
                r.requestDigest, r.targetId, r.done, r.reservedAt));
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public boolean reserve(KeyRecord record) {
        int rows = em().createNativeQuery("INSERT INTO registry.idempotency_record (operation, scope, idempotency_key, "
                + "request_digest, target_id, done, reserved_at) VALUES (?1, ?2, ?3, ?4, ?5, false, ?6) "
                + "ON CONFLICT DO NOTHING").setParameter(1, record.operation()).setParameter(2, record.scope())
                .setParameter(3, record.key()).setParameter(4, record.digest()).setParameter(5, record.targetId())
                .setParameter(6, record.reservedAt()).executeUpdate();
        return rows == 1;
    }

    @Override
    public void finish(String operation, String scope, String key, String targetId, Instant at) {
        em().createQuery("update IdempotencyRecordEntity r set r.done = true, r.targetId = :t, r.finishedAt = :at "
                + "where r.id = :k").setParameter("t", targetId).setParameter("at", at)
                .setParameter("k", new IdempotencyRecordEntity.Key(operation, scope, key)).executeUpdate();
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public void release(String operation, String scope, String key) {
        em().createQuery("delete from IdempotencyRecordEntity r where r.id = :k")
                .setParameter("k", new IdempotencyRecordEntity.Key(operation, scope, key)).executeUpdate();
    }

    private static Filing toFiling(FilingEntity e) {
        return Json.read(e.document, Filing.class);
    }

    private static FilingEntity toEntity(Filing f, String idempotencyKey, String rejectionReason,
            byte[] sealedBytes) {
        FilingEntity e = new FilingEntity();
        e.id = UUID.fromString(f.id());
        e.registerCode = f.registerCode();
        e.sequence = f.sequence();
        e.previousCommitment = f.previousCommitment();
        e.filingType = f.filingType();
        e.category = f.category().code();
        e.processingStatus = f.processingStatus().code();
        e.paymentStatus = f.paymentStatus();
        e.reviewStatus = f.reviewStatus();
        e.submittedAt = f.submittedAt();
        e.effectiveAt = f.effectiveAt();
        e.completedAt = f.completedAt();
        e.corrects = f.corrects() == null ? null : UUID.fromString(f.corrects());
        e.actorId = f.actorId();
        e.idempotencyKey = idempotencyKey;
        e.rejectionReason = rejectionReason;
        e.document = Json.write(f);
        e.sealedBytes = sealedBytes == null ? null : sealedBytes.clone();
        return e;
    }
}
