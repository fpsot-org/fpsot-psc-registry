// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.persistence.EntityManager;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.runtime.entity.ChainEntryEntity;
import org.fpsot.psc.registry.runtime.entity.FilingSaltEntity;
import org.fpsot.psc.registry.runtime.entity.LogCheckpointEntity;
import org.fpsot.psc.registry.runtime.entity.LogLeafEntity;
import org.fpsot.psc.registry.runtime.entity.TombstoneEntity;

import io.quarkus.hibernate.orm.PersistenceUnit;

/** The chain, the salts, the tombstones and the stand-in log in the persistence unit {@code registry}. */
@ApplicationScoped
class JpaChainStore implements ChainStore {

    private final Instance<EntityManager> em;
    private volatile EntityManager resolved;

    JpaChainStore(@PersistenceUnit("registry") Instance<EntityManager> em) {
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
    public Optional<ChainEntry> last(String registerCode) {
        return em().createQuery("select c from ChainEntryEntity c where c.id.registerCode = :r "
                + "order by c.id.sequence desc", ChainEntryEntity.class).setParameter("r", registerCode)
                .setMaxResults(1).getResultStream().findFirst().map(JpaChainStore::toEntry);
    }

    @Override
    public void append(ChainEntry entry) {
        ChainEntryEntity e = new ChainEntryEntity();
        e.id = new ChainEntryEntity.Key(entry.registerCode(), entry.sequence());
        e.filingId = UUID.fromString(entry.filingId());
        e.commitment = entry.commitment();
        em().persist(e);
    }

    @Override
    public List<ChainEntry> chain(String registerCode) {
        return em().createQuery("select c from ChainEntryEntity c where c.id.registerCode = :r order by c.id.sequence",
                ChainEntryEntity.class).setParameter("r", registerCode).getResultStream().map(JpaChainStore::toEntry)
                .toList();
    }

    @Override
    public Optional<ChainEntry> entry(String filingId) {
        return em().createQuery("select c from ChainEntryEntity c where c.filingId = :f", ChainEntryEntity.class)
                .setParameter("f", UUID.fromString(filingId)).getResultStream().findFirst()
                .map(JpaChainStore::toEntry);
    }

    @Override
    public void saveSalt(String filingId, byte[] salt) {
        FilingSaltEntity e = new FilingSaltEntity();
        e.filingId = UUID.fromString(filingId);
        e.salt = salt.clone();
        em().persist(e);
    }

    @Override
    public void addTombstone(Tombstone tombstone) {
        TombstoneEntity e = new TombstoneEntity();
        e.filingId = UUID.fromString(tombstone.filingId());
        e.registerCode = tombstone.registerCode();
        e.sequence = tombstone.sequence();
        e.destroyedByFiling = UUID.fromString(tombstone.destroyedByFiling());
        e.completedAt = tombstone.completedAt();
        e.document = Json.write(tombstone);
        em().persist(e);
    }

    @Override
    public List<Tombstone> tombstones(String registerCode) {
        return em().createQuery("select t from TombstoneEntity t where t.registerCode = :r order by t.sequence",
                TombstoneEntity.class).setParameter("r", registerCode).getResultStream()
                .map(t -> Json.read(t.document, Tombstone.class)).toList();
    }

    @Override
    public Optional<Tombstone> tombstone(String filingId) {
        return Optional.ofNullable(em().find(TombstoneEntity.class, UUID.fromString(filingId)))
                .map(t -> Json.read(t.document, Tombstone.class));
    }

    @Override
    public long appendLeaf(String shard, String commitment, String filingId) {
        long index = em().createQuery("select count(l) from LogLeafEntity l where l.id.shard = :s", Long.class)
                .setParameter("s", shard).getSingleResult();
        LogLeafEntity e = new LogLeafEntity();
        e.id = new LogLeafEntity.Key(shard, index);
        e.commitment = commitment;
        e.filingId = UUID.fromString(filingId);
        em().persist(e);
        return index;
    }

    @Override
    public List<String> leaves(String shard) {
        return em().createQuery("select l.commitment from LogLeafEntity l where l.id.shard = :s order by l.id.leafIndex",
                String.class).setParameter("s", shard).getResultList();
    }

    @Override
    public List<String> shards(String registerCode) {
        return em().createQuery("select distinct l.id.shard from LogLeafEntity l where l.id.shard like :p "
                + "order by l.id.shard", String.class).setParameter("p", "%/" + registerCode + "-%")
                .getResultList();
    }

    @Override
    public void saveCheckpoint(String shard, Checkpoint checkpoint) {
        // Two readers of the log may store the same checkpoint at once; the second insert does nothing.
        em().createNativeQuery("INSERT INTO registry.log_checkpoint (shard, tree_size, root_hash) VALUES (?1, ?2, ?3) "
                + "ON CONFLICT DO NOTHING").setParameter(1, shard).setParameter(2, checkpoint.treeSize())
                .setParameter(3, checkpoint.rootHash()).executeUpdate();
    }

    @Override
    public List<Checkpoint> checkpoints(String shard) {
        return em().createQuery("select c from LogCheckpointEntity c where c.id.shard = :s order by c.id.treeSize",
                LogCheckpointEntity.class).setParameter("s", shard).getResultStream()
                .map(c -> new Checkpoint(c.id.treeSize, c.rootHash)).toList();
    }

    private static ChainEntry toEntry(ChainEntryEntity e) {
        return new ChainEntry(e.id.registerCode, e.id.sequence, e.filingId.toString(), e.commitment);
    }
}
