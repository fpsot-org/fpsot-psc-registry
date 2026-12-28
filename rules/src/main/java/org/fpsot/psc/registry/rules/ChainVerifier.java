// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.LogShard;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.Tombstone;

/**
 * Verifies the light chain of a register and its log series, point by point (REG-032).
 *
 * <p>
 * Each of the nine points of REG-032 gives one {@link CheckResult}, in the order of the rule. The verifier never
 * throws: bad input fails the points that it touches. It checks no signature and no witness, which the signed records
 * specification owns.
 */
public final class ChainVerifier {

    /** The sequences run from 1 with no gap, and each entry names the filing that holds its sequence. */
    public static final String SEQUENCE_GAPLESS = "sequence-gapless";
    /** Each previous commitment equals the commitment of the filing before it. */
    public static final String PREVIOUS_COMMITMENT = "previous-commitment";
    /** Each filing that still has its content gives back its commitment from its salt and its sealed bytes. */
    public static final String COMMITMENT_RECOMPUTES = "commitment-recomputes";
    /** Each destroyed filing has a tombstone that keeps its commitment (REG-094). */
    public static final String TOMBSTONE_KEEPS_COMMITMENT = "tombstone-keeps-commitment";
    /** Each commitment is a leaf of the log series, with an inclusion proof (LOG-054). */
    public static final String COMMITMENT_IN_LOG = "commitment-in-log";
    /** The leaves of the series map one to one onto the chain entries and the tombstones. */
    public static final String LEAVES_MATCH_CHAIN = "leaves-match-chain";
    /** The log indexes increase with the sequence, from one shard to the next. */
    public static final String LOG_INDEX_INCREASES = "log-index-increases";
    /** The newest filing has as its commitment the last leaf of the newest checkpoint. */
    public static final String HEAD_IS_LAST_LEAF = "head-is-last-leaf";
    /** Each checkpoint extends the one before (LOG-061, OBS-115). */
    public static final String CHECKPOINT_EXTENDS = "checkpoint-extends";

    /** The names of the nine points, in the order of REG-032. */
    public static final List<String> CHECKS = List.of(SEQUENCE_GAPLESS, PREVIOUS_COMMITMENT, COMMITMENT_RECOMPUTES,
            TOMBSTONE_KEEPS_COMMITMENT, COMMITMENT_IN_LOG, LEAVES_MATCH_CHAIN, LOG_INDEX_INCREASES, HEAD_IS_LAST_LEAF,
            CHECKPOINT_EXTENDS);

    private static final Set<ProcessingStatus> FINAL = Set.of(ProcessingStatus.COMPLETED, ProcessingStatus.REJECTED,
            ProcessingStatus.WITHDRAWN);

    private final TreeMap<Long, ChainEntry> entries = new TreeMap<>();
    private final List<ChainEntry> chain;
    private final Map<String, Tombstone> tombstones = new HashMap<>();
    private final Map<String, byte[]> salts;
    private final Map<String, Filing> filings = new HashMap<>();
    private final List<LogShard> log;
    private final Map<String, byte[]> sealed = new HashMap<>();
    private final List<String> unreadable = new ArrayList<>();

    private ChainVerifier(List<ChainEntry> chain, List<Tombstone> tombstones, Map<String, byte[]> salts,
            List<Filing> filings, List<LogShard> log) {
        this.chain = nonNull(chain);
        this.salts = salts == null ? Map.of() : salts;
        this.log = nonNull(log);
        for (ChainEntry e : this.chain) {
            if (e != null) {
                entries.putIfAbsent(e.sequence(), e);
            }
        }
        for (Tombstone t : nonNull(tombstones)) {
            if (t != null) {
                this.tombstones.putIfAbsent(t.filingId(), t);
            }
        }
        for (Filing f : nonNull(filings)) {
            if (f != null) {
                this.filings.putIfAbsent(f.id(), f);
            }
        }
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    /**
     * Verifies a chain against its log series.
     *
     * @param chain the chain entries of the register
     * @param tombstones the tombstones of the destroyed filings
     * @param salts the salts of the filings that still have their content, by filing id
     * @param filings the filings that still have their content
     * @param log the shards of the log series of the register, oldest first
     * @return nine results, in the order of {@link #CHECKS}
     */
    public static List<CheckResult> verify(List<ChainEntry> chain, List<Tombstone> tombstones,
            Map<String, byte[]> salts, List<Filing> filings, List<LogShard> log) {
        return new ChainVerifier(chain, tombstones, salts, filings, log).run();
    }

    /**
     * Verifies a chain against its log series from the sealed bytes that the register stored.
     *
     * <p>
     * The commitment point hashes the stored bytes as they are; the other points read each filing from them. Bytes
     * that are not a filing, or a filing of another id, fail the commitment point.
     *
     * @param chain the chain entries of the register
     * @param tombstones the tombstones of the destroyed filings
     * @param salts the salts of the filings that still have their content, by filing id
     * @param sealedBytes the sealed bytes of the filings that still have their content, by filing id
     * @param log the shards of the log series of the register, oldest first
     * @return nine results, in the order of {@link #CHECKS}
     */
    public static List<CheckResult> verifySealed(List<ChainEntry> chain, List<Tombstone> tombstones,
            Map<String, byte[]> salts, Map<String, byte[]> sealedBytes, List<LogShard> log) {
        List<Filing> read = new ArrayList<>();
        List<String> unreadable = new ArrayList<>();
        Map<String, byte[]> sealed = sealedBytes == null ? Map.of() : sealedBytes;
        for (Map.Entry<String, byte[]> e : sealed.entrySet()) {
            try {
                Filing f = Canonical.read(e.getValue(), Filing.class);
                if (f.id().equals(e.getKey())) {
                    read.add(f);
                } else {
                    unreadable.add("the sealed bytes of filing " + e.getKey() + " hold filing " + f.id());
                }
            } catch (RuntimeException x) {
                unreadable.add("the sealed bytes of filing " + e.getKey() + " are not a filing: " + x.getMessage());
            }
        }
        ChainVerifier v = new ChainVerifier(chain, tombstones, salts, read, log);
        read.forEach(f -> v.sealed.put(f.id(), sealed.get(f.id())));
        v.unreadable.addAll(unreadable);
        return v.run();
    }

    private List<CheckResult> run() {
        ChainVerifier v = this;
        List<CheckResult> results = new ArrayList<>(CHECKS.size());
        results.add(run(SEQUENCE_GAPLESS, v::sequenceGapless, "the sequences run from 1 with no gap"));
        results.add(run(PREVIOUS_COMMITMENT, v::previousCommitment,
                "each previous commitment equals the commitment before it"));
        results.add(run(COMMITMENT_RECOMPUTES, v::commitmentRecomputes,
                "each filing with its content gives back its commitment"));
        results.add(run(TOMBSTONE_KEEPS_COMMITMENT, v::tombstoneKeepsCommitment,
                "each destroyed filing has a tombstone that keeps its commitment"));
        results.add(run(COMMITMENT_IN_LOG, v::commitmentInLog,
                "each commitment is in the log series, with an inclusion proof"));
        results.add(run(LEAVES_MATCH_CHAIN, v::leavesMatchChain,
                "the leaves map one to one onto the chain entries and the tombstones"));
        results.add(run(LOG_INDEX_INCREASES, v::logIndexIncreases, "the log indexes increase with the sequence"));
        results.add(run(HEAD_IS_LAST_LEAF, v::headIsLastLeaf,
                "the newest filing is the last leaf of the newest checkpoint"));
        results.add(run(CHECKPOINT_EXTENDS, v::checkpointExtends, "each checkpoint extends the one before"));
        return List.copyOf(results);
    }

    /**
     * Verifies a chain with no log series: the points that need the log fail.
     *
     * @param chain the chain entries of the register
     * @param tombstones the tombstones of the destroyed filings
     * @param salts the salts of the filings that still have their content, by filing id
     * @param filings the filings that still have their content
     * @return nine results, in the order of {@link #CHECKS}
     */
    public static List<CheckResult> verify(List<ChainEntry> chain, List<Tombstone> tombstones,
            Map<String, byte[]> salts, List<Filing> filings) {
        return verify(chain, tombstones, salts, filings, List.of());
    }

    private static CheckResult run(String id, Consumer<List<String>> check, String passMessage) {
        List<String> failures = new ArrayList<>();
        try {
            check.accept(failures);
        } catch (RuntimeException e) {
            failures.add("the check could not run: " + e);
        }
        return failures.isEmpty() ? new CheckResult(id, true, passMessage)
                : new CheckResult(id, false, String.join("; ", failures));
    }

    // 1. The sequences run from 1 with no gap.
    private void sequenceGapless(List<String> failures) {
        if (entries.size() != chain.size()) {
            failures.add("two chain entries hold the same sequence");
        }
        long expected = 1;
        for (long seq : entries.keySet()) {
            if (seq != expected) {
                failures.add("sequence " + expected + " is missing, the next is " + seq);
                break;
            }
            expected++;
        }
        for (ChainEntry e : entries.values()) {
            Long held = sequenceOf(e.filingId());
            if (held == null) {
                failures.add("chain entry " + e.sequence() + " names filing " + e.filingId()
                        + ", which has neither content nor tombstone");
            } else if (held != e.sequence()) {
                failures.add("chain entry " + e.sequence() + " names filing " + e.filingId() + ", which holds sequence "
                        + held);
            }
        }
        for (Filing f : filings.values()) {
            if (FINAL.contains(f.processingStatus())
                    && (f.sequence() == null || !entries.containsKey(f.sequence()))) {
                failures.add("filing " + f.id() + " has a final status but no chain entry");
            }
        }
    }

    private Long sequenceOf(String filingId) {
        Filing f = filings.get(filingId);
        if (f != null) {
            return f.sequence();
        }
        Tombstone t = tombstones.get(filingId);
        return t == null ? null : t.sequence();
    }

    // 2. Each previousCommitment equals the commitment that the filing before it got.
    private void previousCommitment(List<String> failures) {
        for (ChainEntry e : entries.values()) {
            String previous;
            if (filings.containsKey(e.filingId())) {
                previous = filings.get(e.filingId()).previousCommitment();
            } else if (tombstones.containsKey(e.filingId())) {
                previous = tombstones.get(e.filingId()).previousCommitment();
            } else {
                continue; // the first point reports it
            }
            if (e.sequence() == 1) {
                if (previous != null) {
                    failures.add("the first filing has a previous commitment");
                }
                continue;
            }
            ChainEntry before = entries.get(e.sequence() - 1);
            if (before == null || !Objects.equals(previous, before.commitment())) {
                failures.add("the previous commitment of sequence " + e.sequence()
                        + " is not the commitment of sequence " + (e.sequence() - 1));
            }
        }
    }

    // 3. Each filing that still has its content gives back its commitment.
    private void commitmentRecomputes(List<String> failures) {
        failures.addAll(unreadable);
        for (ChainEntry e : entries.values()) {
            Filing f = filings.get(e.filingId());
            if (f == null) {
                continue; // destroyed: the fourth point checks its tombstone
            }
            byte[] salt = salts.get(f.id());
            if (salt == null) {
                failures.add("the salt of filing " + f.id() + " is missing");
            } else if (!Commitment.of(salt, sealed.containsKey(f.id()) ? sealed.get(f.id()) : Canonical.bytes(f)).hex()
                    .equals(e.commitment())) {
                failures.add("the commitment of sequence " + e.sequence() + " does not match the filing and its salt");
            }
        }
    }

    // 4. Each destroyed filing has a tombstone that keeps its commitment.
    private void tombstoneKeepsCommitment(List<String> failures) {
        Map<String, String> destroyedBy = new HashMap<>();
        for (Filing f : filings.values()) {
            for (String d : f.destroys()) {
                destroyedBy.put(d, f.id());
            }
        }
        for (ChainEntry e : entries.values()) {
            if (filings.containsKey(e.filingId())) {
                continue;
            }
            Tombstone t = tombstones.get(e.filingId());
            if (t == null) {
                if (destroyedBy.containsKey(e.filingId())) {
                    failures.add("destroyed filing " + e.filingId() + " has no tombstone");
                }
                continue; // a filing that is neither held nor destroyed fails the first point
            }
            if (!t.commitment().equals(e.commitment())) {
                failures.add("the tombstone of sequence " + e.sequence() + " keeps another commitment");
            }
        }
        for (Map.Entry<String, String> d : destroyedBy.entrySet()) {
            String id = d.getKey();
            if (filings.containsKey(id) || salts.containsKey(id)) {
                failures.add("filing " + id + " must have its content and its salt destroyed together");
            }
            Tombstone t = tombstones.get(id);
            if (t == null) {
                failures.add("destroyed filing " + id + " has no tombstone");
            } else if (!d.getValue().equals(t.destroyedByFiling())) {
                failures.add("tombstone " + id + " must name the destruction filing " + d.getValue());
            }
        }
        for (Tombstone t : tombstones.values()) {
            if (t.category() == FilingCategory.CORRECTION && t.corrects() == null) {
                failures.add("the tombstone of correction " + t.filingId() + " must keep the corrected filing");
            }
            Filing by = filings.get(t.destroyedByFiling());
            if (by != null) {
                if (!by.destroys().contains(t.filingId())) {
                    failures.add("destruction filing " + by.id() + " does not list tombstone " + t.filingId());
                }
            } else if (!destroyedBy.containsKey(t.filingId())) {
                failures.add("tombstone " + t.filingId() + " names destruction filing " + t.destroyedByFiling()
                        + ", which is not given");
            }
        }
    }

    private List<String> chainCommitments() {
        return entries.values().stream().map(ChainEntry::commitment).toList();
    }

    private List<String> allLeaves() {
        List<String> leaves = new ArrayList<>();
        log.forEach(s -> leaves.addAll(s.leaves()));
        return leaves;
    }

    private static List<byte[]> data(Collection<String> leaves) {
        List<byte[]> out = new ArrayList<>(leaves.size());
        leaves.forEach(l -> out.add(HexFormat.of().parseHex(l)));
        return out;
    }

    // 5. Each commitment is in the log series, with its inclusion proof.
    private void commitmentInLog(List<String> failures) {
        for (ChainEntry e : entries.values()) {
            boolean proven = false;
            boolean found = false;
            for (LogShard shard : log) {
                int index = shard.leaves().indexOf(e.commitment());
                if (index < 0) {
                    continue;
                }
                found = true;
                if (shard.checkpoints().isEmpty()) {
                    break;
                }
                Checkpoint newest = shard.checkpoints().get(shard.checkpoints().size() - 1);
                int size = (int) Math.min(newest.treeSize(), shard.leaves().size());
                if (index < size) {
                    List<byte[]> tree = data(shard.leaves().subList(0, size));
                    proven = MerkleTree.verifyInclusion(tree.get(index), index, newest.treeSize(),
                            MerkleTree.inclusionProof(tree, index), HexFormat.of().parseHex(newest.rootHash()));
                }
                break;
            }
            if (!found) {
                failures.add("chain entry " + e.sequence() + " has no leaf in the log series");
            } else if (!proven) {
                failures.add("chain entry " + e.sequence() + " has no inclusion proof in the newest checkpoint");
            }
        }
    }

    // 6. The leaves map one to one onto the chain entries and the tombstones.
    private void leavesMatchChain(List<String> failures) {
        Map<String, Integer> count = new HashMap<>();
        chainCommitments().forEach(c -> count.merge(c, 1, Integer::sum));
        Set<String> leaves = Set.copyOf(allLeaves());
        allLeaves().forEach(l -> count.merge(l, -1, Integer::sum));
        count.forEach((commitment, n) -> {
            if (n > 0) {
                failures.add("commitment " + commitment + " has no leaf");
            } else if (n < 0) {
                failures.add("leaf " + commitment + " matches no chain entry, or appears twice");
            }
        });
        for (Tombstone t : tombstones.values()) {
            if (!leaves.contains(t.commitment())) {
                failures.add("the commitment of tombstone " + t.filingId() + " is not a leaf");
            }
        }
    }

    // 7. The log indexes increase with the sequence, from one shard to the next.
    private void logIndexIncreases(List<String> failures) {
        List<String> leaves = allLeaves();
        int last = -1;
        for (ChainEntry e : entries.values()) {
            int index = leaves.indexOf(e.commitment());
            if (index < 0) {
                continue; // the fifth point reports it
            }
            if (index <= last) {
                failures.add("sequence " + e.sequence() + " comes before the sequence before it in the log");
            }
            last = Math.max(last, index);
        }
    }

    // 8. The newest filing has as its commitment the last leaf of the newest checkpoint.
    private void headIsLastLeaf(List<String> failures) {
        if (entries.isEmpty()) {
            return;
        }
        if (log.isEmpty()) {
            failures.add("there is no log series");
            return;
        }
        LogShard newest = log.get(log.size() - 1);
        if (newest.checkpoints().isEmpty()) {
            failures.add("the newest shard has no checkpoint");
            return;
        }
        long size = newest.checkpoints().get(newest.checkpoints().size() - 1).treeSize();
        String head = entries.lastEntry().getValue().commitment();
        if (size < 1 || size > newest.leaves().size() || !newest.leaves().get((int) size - 1).equals(head)) {
            failures.add("the head of the chain is not the last leaf of the newest checkpoint");
        }
    }

    // 9. Each checkpoint extends the one before.
    private void checkpointExtends(List<String> failures) {
        for (LogShard shard : log) {
            long previous = 0;
            for (Checkpoint c : shard.checkpoints()) {
                if (c.treeSize() < previous || c.treeSize() > shard.leaves().size()) {
                    failures.add("the checkpoints of shard " + shard.origin() + " must grow and cover only its leaves");
                    break;
                }
                previous = c.treeSize();
                byte[] root = MerkleTree.root(data(shard.leaves().subList(0, (int) c.treeSize())));
                if (!HexFormat.of().formatHex(root).equals(c.rootHash())) {
                    failures.add("checkpoint " + c.treeSize() + " of shard " + shard.origin()
                            + " does not match its leaves");
                }
            }
            if (shard.checkpoints().isEmpty() || previous != shard.leaves().size()) {
                failures.add("the newest checkpoint of shard " + shard.origin() + " must cover every leaf");
            }
        }
    }
}
