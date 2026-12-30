// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.LogShard;
import org.junit.jupiter.api.Test;

class MerkleTreeTest {

    private static List<byte[]> leaves(LogShard shard, int size) {
        List<byte[]> out = new ArrayList<>();
        shard.leaves().subList(0, size).forEach(l -> out.add(HexFormat.of().parseHex(l)));
        return out;
    }

    @Test
    void rootsEqualTheCheckpointsOfTheFixture() {
        int checked = 0;
        for (LogShard shard : Fixtures.log().logShards()) {
            for (Checkpoint c : shard.checkpoints()) {
                assertEquals(c.rootHash(), HexFormat.of().formatHex(MerkleTree.root(leaves(shard, (int) c.treeSize()))));
                checked++;
            }
        }
        assertEquals(3, checked);
    }

    @Test
    void emptyTreeIsTheHashOfNothing() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                HexFormat.of().formatHex(MerkleTree.root(List.of())));
    }

    @Test
    void inclusionProofsVerifyForEveryLeafAndSize() {
        List<byte[]> data = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            data.add(new byte[] { (byte) i });
        }
        for (int size = 1; size <= data.size(); size++) {
            byte[] root = MerkleTree.root(data.subList(0, size));
            for (int i = 0; i < size; i++) {
                List<byte[]> proof = MerkleTree.inclusionProof(data.subList(0, size), i);
                assertTrue(MerkleTree.verifyInclusion(data.get(i), i, size, proof, root), size + "/" + i);
                assertFalse(MerkleTree.verifyInclusion(new byte[] { 99 }, i, size, proof, root), size + "/" + i);
            }
        }
    }
}
