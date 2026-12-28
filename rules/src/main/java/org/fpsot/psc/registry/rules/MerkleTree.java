// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Computes the Merkle tree hash of RFC 6962, section 2.1, and its inclusion proofs.
 *
 * <p>
 * A leaf hashes as SHA-256 of {@code 0x00} and its data, a node as SHA-256 of {@code 0x01} and its two children. The
 * data of a leaf of the log series of a register is the 32 bytes of a commitment.
 */
public final class MerkleTree {

    private MerkleTree() {
    }

    /**
     * Returns the root hash of a tree.
     *
     * @param leaves the data of the leaves, in log order
     * @return the 32 bytes of the root; the hash of no bytes for an empty tree
     */
    public static byte[] root(List<byte[]> leaves) {
        if (leaves.isEmpty()) {
            return Commitment.sha256().digest();
        }
        if (leaves.size() == 1) {
            return leafHash(leaves.get(0));
        }
        int k = split(leaves.size());
        return nodeHash(root(leaves.subList(0, k)), root(leaves.subList(k, leaves.size())));
    }

    /**
     * Returns the hash of a leaf.
     *
     * @param data the data of the leaf
     * @return SHA-256 of {@code 0x00} then the data
     */
    public static byte[] leafHash(byte[] data) {
        MessageDigest sha = Commitment.sha256();
        sha.update((byte) 0x00);
        sha.update(data);
        return sha.digest();
    }

    /**
     * Returns the hash of an inner node.
     *
     * @param left the hash of the left child
     * @param right the hash of the right child
     * @return SHA-256 of {@code 0x01}, then the left and the right hash
     */
    public static byte[] nodeHash(byte[] left, byte[] right) {
        MessageDigest sha = Commitment.sha256();
        sha.update((byte) 0x01);
        sha.update(left);
        sha.update(right);
        return sha.digest();
    }

    /**
     * Returns the audit path of a leaf, as section 2.1.1 of RFC 6962 defines it.
     *
     * @param leaves the data of the leaves of the tree
     * @param index the index of the leaf, from 0
     * @return the hashes of the path, from the leaf up
     */
    public static List<byte[]> inclusionProof(List<byte[]> leaves, int index) {
        if (index < 0 || index >= leaves.size()) {
            throw new IllegalArgumentException("leaf " + index + " is not in a tree of " + leaves.size());
        }
        List<byte[]> path = new ArrayList<>();
        path(leaves, index, path);
        return path;
    }

    private static void path(List<byte[]> leaves, int index, List<byte[]> out) {
        int n = leaves.size();
        if (n <= 1) {
            return;
        }
        int k = split(n);
        if (index < k) {
            path(leaves.subList(0, k), index, out);
            out.add(root(leaves.subList(k, n)));
        } else {
            path(leaves.subList(k, n), index - k, out);
            out.add(root(leaves.subList(0, k)));
        }
    }

    /**
     * Verifies an inclusion proof, as section 2.1.3.2 of RFC 9162 describes it.
     *
     * @param data the data of the leaf
     * @param index the index of the leaf, from 0
     * @param treeSize the size of the tree of the root
     * @param proof the audit path
     * @param root the root hash of the tree
     * @return true when the path leads from the leaf to the root
     */
    public static boolean verifyInclusion(byte[] data, long index, long treeSize, List<byte[]> proof, byte[] root) {
        if (index < 0 || index >= treeSize) {
            return false;
        }
        long fn = index;
        long sn = treeSize - 1;
        byte[] r = leafHash(data);
        for (byte[] p : proof) {
            if (sn == 0) {
                return false;
            }
            if ((fn & 1) == 1 || fn == sn) {
                r = nodeHash(p, r);
                while ((fn & 1) == 0 && fn != 0) {
                    fn >>= 1;
                    sn >>= 1;
                }
            } else {
                r = nodeHash(r, p);
            }
            fn >>= 1;
            sn >>= 1;
        }
        return sn == 0 && Arrays.equals(r, root);
    }

    /** Returns the largest power of two smaller than {@code n}, for {@code n} of two or more. */
    private static int split(int n) {
        return Integer.highestOneBit(n - 1);
    }
}
