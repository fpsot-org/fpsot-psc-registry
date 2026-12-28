// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.LogShard;
import org.fpsot.psc.registry.model.RegistryContainer;
import org.fpsot.psc.registry.model.Tombstone;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

class ChainVerifierTest {

    private final RegistryContainer chain = Fixtures.chain();
    private final List<ChainEntry> entries = chain.chainEntries();
    private final List<Tombstone> tombstones = chain.tombstones();
    private final List<Filing> filings = Fixtures.filings();
    private final List<LogShard> log = Fixtures.log().logShards();

    private static List<String> failing(List<CheckResult> results) {
        return results.stream().filter(r -> !r.passed()).map(CheckResult::id).toList();
    }

    @Test
    void fixtureChainPassesTheNineChecks() {
        List<CheckResult> results = ChainVerifier.verify(entries, tombstones, Fixtures.salts(), filings, log);
        assertEquals(ChainVerifier.CHECKS, results.stream().map(CheckResult::id).toList());
        assertEquals(9, results.size());
        results.forEach(r -> assertTrue(r.passed(), r.id() + ": " + r.message()));
    }

    @Test
    void commitmentRecomputesFromSaltAndCanonicalBytes() {
        Filing renewal = Fixtures.filing("06-license-renewal");
        byte[] salt = Fixtures.salts().get(renewal.id());
        assertEquals(entries.get(5).commitment(), Commitment.of(salt, Canonical.bytes(renewal)).hex());
    }

    @Test
    void flippingOneByteOfASaltFailsOnlyTheCommitmentCheck() {
        Map<String, byte[]> salts = new LinkedHashMap<>(Fixtures.salts());
        byte[] salt = salts.get("019a1b2c-3d4e-7f05-8a05-000000000502").clone();
        salt[0] ^= 0x01;
        salts.put("019a1b2c-3d4e-7f05-8a05-000000000502", salt);
        assertEquals(List.of("commitment-recomputes"),
                failing(ChainVerifier.verify(entries, tombstones, salts, filings, log)));
    }

    @Test
    void aMissingTombstoneFailsTheTombstoneCheck() {
        List<String> failed = failing(
                ChainVerifier.verify(entries, tombstones.subList(1, 2), Fixtures.salts(), filings, log));
        assertTrue(failed.contains("tombstone-keeps-commitment"), failed.toString());
        assertFalse(failed.contains("commitment-recomputes"), failed.toString());
    }

    @Test
    void aGapInTheSequencesFailsTheFirstCheck() {
        List<ChainEntry> gap = new ArrayList<>(entries);
        gap.remove(3);
        assertTrue(failing(ChainVerifier.verify(gap, tombstones, Fixtures.salts(), filings, log))
                .contains("sequence-gapless"));
    }

    @Test
    void reorderedLeavesFailTheIndexCheck() {
        LogShard first = log.get(0);
        List<String> leaves = new ArrayList<>(first.leaves());
        leaves.add(0, leaves.remove(1));
        List<LogShard> swapped = List.of(new LogShard(first.origin(), leaves, first.checkpoints()), log.get(1));
        List<String> failed = failing(ChainVerifier.verify(entries, tombstones, Fixtures.salts(), filings, swapped));
        assertTrue(failed.contains("log-index-increases"), failed.toString());
        assertTrue(failed.contains("checkpoint-extends"), failed.toString());
        assertFalse(failed.contains("leaves-match-chain"), failed.toString());
    }

    @Test
    void withoutALogTheLogChecksFailAndNothingThrows() {
        List<CheckResult> results = ChainVerifier.verify(entries, tombstones, Fixtures.salts(), filings);
        assertEquals(9, results.size());
        assertEquals(List.of("commitment-in-log", "leaves-match-chain", "head-is-last-leaf"), failing(results));
        List<CheckResult> nulls = ChainVerifier.verify(null, null, null, null, null);
        assertEquals(9, nulls.size());
    }

    private static Filing edited(String name, java.util.function.Consumer<ObjectNode> edit) {
        ObjectNode node = (ObjectNode) Fixtures.tree("filings/" + name + ".json");
        edit.accept(node);
        try {
            return Canonical.reader().treeToValue(node, Filing.class);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private List<Filing> replace(String id, Filing by) {
        return filings.stream().map(f -> f.id().equals(id) ? by : f).toList();
    }

    @Test
    void aDestructionFilingThatDoesNotListItsTombstoneFailsPointFour() {
        Filing order = edited("04-destruction-order", n -> {
            ArrayNode destroys = n.putArray("destroys");
            destroys.add("019a1b2c-3d4e-7f05-8a05-000000000503");
        });
        CheckResult point4 = ChainVerifier.verify(entries, tombstones, Fixtures.salts(), replace(order.id(), order), log)
                .get(3);
        assertEquals("tombstone-keeps-commitment", point4.id());
        assertFalse(point4.passed());
        assertTrue(point4.message().contains("does not list"), point4.message());
    }

    @Test
    void aWrongPreviousCommitmentFailsPointTwo() {
        Filing renewal = edited("06-license-renewal", n -> n.put("previousCommitment", entries.get(0).commitment()));
        List<String> failed = failing(
                ChainVerifier.verify(entries, tombstones, Fixtures.salts(), replace(renewal.id(), renewal), log));
        assertTrue(failed.contains("previous-commitment"), failed.toString());
    }

    @Test
    void aHeadThatIsNotTheLastLeafFailsPointEight() {
        List<LogShard> reversed = List.of(log.get(1), log.get(0));
        List<String> failed = failing(ChainVerifier.verify(entries, tombstones, Fixtures.salts(), filings, reversed));
        assertTrue(failed.contains("head-is-last-leaf"), failed.toString());
        assertFalse(failed.contains("leaves-match-chain"), failed.toString());
    }

    private Map<String, byte[]> sealed() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        filings.forEach(f -> out.put(f.id(), Canonical.bytes(f)));
        return out;
    }

    @Test
    void storedSealedBytesVerify() {
        ChainVerifier.verifySealed(entries, tombstones, Fixtures.salts(), sealed(), log)
                .forEach(r -> assertTrue(r.passed(), r.id() + ": " + r.message()));
    }

    @Test
    void changedSealedBytesFailOnlyTheCommitmentCheck() {
        Map<String, byte[]> sealed = sealed();
        String id = "019a1b2c-3d4e-7f05-8a05-000000000506";
        sealed.put(id, new String(sealed.get(id), java.nio.charset.StandardCharsets.UTF_8)
                .replace("acct-3e90b5", "acct-3e90b6").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals(List.of("commitment-recomputes"),
                failing(ChainVerifier.verifySealed(entries, tombstones, Fixtures.salts(), sealed, log)));
    }

    @Test
    void rawFileBytesAreNotSealedBytes() {
        Map<String, byte[]> raw = new LinkedHashMap<>();
        Fixtures.FILINGS.forEach(n -> raw.put(Fixtures.filing(n).id(),
                TestResources.bytes(Fixtures.ROOT + "filings/" + n + ".json")));
        assertEquals(List.of("commitment-recomputes"),
                failing(ChainVerifier.verifySealed(entries, tombstones, Fixtures.salts(), raw, log)));
    }

    @Test
    void unreadableSealedBytesFailWithoutThrowing() {
        Map<String, byte[]> sealed = sealed();
        sealed.put("019a1b2c-3d4e-7f05-8a05-000000000506", new byte[] { '{' });
        List<String> failed = failing(ChainVerifier.verifySealed(entries, tombstones, Fixtures.salts(), sealed, log));
        assertTrue(failed.contains("commitment-recomputes"), failed.toString());
    }
}
