// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.rules.RowVersion;

/** The four stores in memory, for the tests of the service without a database. */
final class InMemoryStores implements FilingStore, ChainStore, VersionStore, RecordStore {

    /** A failure that the next register lock throws, as a lost database connection would; null for none. */
    RuntimeException lockFailure;

    final Map<String, Filing> filings = new LinkedHashMap<>();
    final Map<String, String> rejectionReasons = new HashMap<>();
    final Map<String, KeyRecord> keys = new LinkedHashMap<>();
    final List<ChainEntry> chain = new ArrayList<>();
    final Map<String, byte[]> salts = new HashMap<>();
    final List<Tombstone> tombstones = new ArrayList<>();
    final Map<String, List<String>> leaves = new LinkedHashMap<>();
    final Map<String, List<Checkpoint>> checkpoints = new LinkedHashMap<>();
    final Map<String, List<RowVersion>> versions = new HashMap<>();
    final Map<String, SearchRecord> searches = new LinkedHashMap<>();
    final Map<String, Extract> extracts = new LinkedHashMap<>();
    final List<OutboxRow> outbox = new ArrayList<>();
    final Map<String, byte[]> sealed = new HashMap<>();
    /** The store calls that matter for the lock order, in order. */
    final List<String> calls = new ArrayList<>();
    /** Runs once inside the next findForUpdate, to stand for a concurrent request that held the row. */
    Runnable onFindForUpdate;

    @Override
    public Optional<Filing> find(String id) {
        return Optional.ofNullable(filings.get(id));
    }

    @Override
    public Optional<Filing> findForUpdate(String id) {
        calls.add("findForUpdate");
        Runnable hook = onFindForUpdate;
        onFindForUpdate = null;
        if (hook != null) {
            hook.run();
        }
        return find(id);
    }

    @Override
    public void insert(Filing filing, String idempotencyKey) {
        if (filings.putIfAbsent(filing.id(), filing) != null) {
            throw new IllegalStateException("filing " + filing.id() + " exists");
        }
    }

    @Override
    public void update(Filing filing, String rejectionReason, byte[] sealedBytes) {
        filings.put(filing.id(), filing);
        if (sealedBytes != null) {
            sealed.put(filing.id(), sealedBytes.clone());
        }
        if (rejectionReason != null) {
            rejectionReasons.put(filing.id(), rejectionReason);
        }
    }

    @Override
    public Optional<String> rejectionReason(String id) {
        return Optional.ofNullable(rejectionReasons.get(id));
    }

    @Override
    public void delete(String id) {
        filings.remove(id);
        salts.remove(id);
        sealed.remove(id);
    }

    @Override
    public List<Filing> completed(String registerCode) {
        calls.add("completed");
        return filings.values().stream()
                .filter(f -> f.registerCode().equals(registerCode)
                        && f.processingStatus() == ProcessingStatus.COMPLETED)
                .sorted(Comparator.comparing(Filing::sequence)).toList();
    }

    @Override
    public void lockRegister(String registerCode) {
        calls.add("lockRegister");
        if (lockFailure != null) {
            throw lockFailure;
        }
        Objects.requireNonNull(registerCode);
    }

    @Override
    public Optional<KeyRecord> key(String operation, String scope, String key) {
        return Optional.ofNullable(keys.get(operation + "|" + scope + "|" + key));
    }

    @Override
    public boolean reserve(KeyRecord record) {
        return keys.putIfAbsent(record.operation() + "|" + record.scope() + "|" + record.key(), record) == null;
    }

    @Override
    public void finish(String operation, String scope, String key, String targetId, Instant at) {
        String k = operation + "|" + scope + "|" + key;
        KeyRecord r = keys.get(k);
        keys.put(k, new KeyRecord(r.operation(), r.scope(), r.key(), r.digest(), targetId, true, r.reservedAt()));
    }

    @Override
    public void release(String operation, String scope, String key) {
        keys.remove(operation + "|" + scope + "|" + key);
    }

    @Override
    public Optional<ChainEntry> last(String registerCode) {
        return chain.stream().filter(e -> e.registerCode().equals(registerCode))
                .max(Comparator.comparingLong(ChainEntry::sequence));
    }

    @Override
    public void append(ChainEntry entry) {
        chain.add(entry);
    }

    @Override
    public List<ChainEntry> chain(String registerCode) {
        return chain.stream().filter(e -> e.registerCode().equals(registerCode))
                .sorted(Comparator.comparingLong(ChainEntry::sequence)).toList();
    }

    @Override
    public Optional<ChainEntry> entry(String filingId) {
        return chain.stream().filter(e -> e.filingId().equals(filingId)).findFirst();
    }

    @Override
    public void saveSalt(String filingId, byte[] salt) {
        salts.put(filingId, salt.clone());
    }

    @Override
    public void addTombstone(Tombstone tombstone) {
        tombstones.add(tombstone);
    }

    @Override
    public List<Tombstone> tombstones(String registerCode) {
        calls.add("tombstones");
        return tombstones.stream().filter(t -> t.registerCode().equals(registerCode)).toList();
    }

    @Override
    public Optional<Tombstone> tombstone(String filingId) {
        return tombstones.stream().filter(t -> t.filingId().equals(filingId)).findFirst();
    }

    @Override
    public long appendLeaf(String shard, String commitment, String filingId) {
        List<String> list = leaves.computeIfAbsent(shard, s -> new ArrayList<>());
        list.add(commitment);
        return list.size() - 1L;
    }

    @Override
    public List<String> leaves(String shard) {
        return List.copyOf(leaves.getOrDefault(shard, List.of()));
    }

    @Override
    public List<String> shards(String registerCode) {
        return leaves.keySet().stream().filter(s -> s.contains("/" + registerCode + "-")).sorted().toList();
    }

    @Override
    public void saveCheckpoint(String shard, Checkpoint checkpoint) {
        checkpoints.computeIfAbsent(shard, s -> new ArrayList<>()).add(checkpoint);
    }

    @Override
    public List<Checkpoint> checkpoints(String shard) {
        return List.copyOf(checkpoints.getOrDefault(shard, List.of()));
    }

    /** A stored version and its record times, as a row of a version table. */
    static final class StoredVersion {
        final RowVersion version;
        final Instant recordFrom;
        Instant recordTo;

        StoredVersion(RowVersion version, Instant recordFrom) {
            this.version = version;
            this.recordFrom = recordFrom;
        }
    }

    /** Every stored version, by register, as the version tables hold them. */
    final Map<String, List<StoredVersion>> history = new LinkedHashMap<>();

    @Override
    public void apply(String registerCode, List<RowVersion> opened, List<RowVersion> closed,
            java.util.Set<String> destroyedFilings, Instant recordedAt) {
        List<StoredVersion> rows = history.computeIfAbsent(registerCode, r -> new ArrayList<>());
        rows.removeIf(s -> destroyedFilings.contains(s.version.createdByFiling()));
        for (RowVersion v : closed) {
            rows.stream().filter(s -> s.recordTo == null && s.version.equals(v)).forEach(s -> s.recordTo = recordedAt);
        }
        opened.forEach(v -> rows.add(new StoredVersion(v, recordedAt)));
        versions.put(registerCode, rows.stream().filter(s -> s.recordTo == null).map(s -> s.version).toList());
    }

    @Override
    public void saveSearch(SearchRecord search) {
        searches.put(search.id(), search);
    }

    @Override
    public Optional<SearchRecord> search(String id) {
        return Optional.ofNullable(searches.get(id));
    }

    @Override
    public void saveExtract(Extract extract, byte[] salt, String commitment) {
        extracts.put(extract.id(), extract);
    }

    @Override
    public Optional<Extract> extract(String id) {
        return Optional.ofNullable(extracts.get(id));
    }

    @Override
    public void outbox(OutboxRow row) {
        outbox.add(row);
    }
}
