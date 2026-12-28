// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.Seal;
import org.fpsot.psc.registry.api.SealAndLog;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.rules.Commitment;
import org.fpsot.psc.registry.rules.MerkleTree;

import io.smallrye.common.annotation.Identifier;

/**
 * The default seal and log: the stand-in of the fixtures (REG-031, REG-032).
 *
 * <p>
 * The sealed bytes are the canonical bytes. The commitment is SHA-256 over a salt of 32 bytes from a secure random
 * generator, then those bytes. The log is an RFC 6962 tree for each shard {@code <domain>/<register>-<year>}, with
 * unsigned checkpoints. It claims no profile of the log specification.
 *
 * <p>
 * A provider type (CAP-207): it joins the transaction of the port operation that calls it, so the leaf commits or rolls
 * back with the chain entry of its filing, and no leaf is ever left without one.
 */
@ApplicationScoped
@Typed(StandInSealAndLog.class)
public class StandInSealAndLog implements SealAndLog {

    private final FilingStore filings;
    private final ChainStore chain;
    private final RegistryCatalog catalog;
    private final Clock clock;

    @Inject
    StandInSealAndLog(FilingStore filings, ChainStore chain, RegistryCatalog catalog,
            @Identifier("registry") Clock clock) {
        this.filings = filings;
        this.chain = chain;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Seal seal(String filingId, byte[] canonical) {
        Filing filing = filings.find(filingId)
                .orElseThrow(() -> new IllegalArgumentException("no filing " + filingId + " to seal"));
        byte[] salt = new byte[Seal.MIN_SALT_LENGTH];
        SecureRandoms.RANDOM.nextBytes(salt);
        String commitment = Commitment.of(salt, canonical).hex();
        // The leaf goes to the shard of the completion instant of the sealed filing, the instant that the register read
        // under its lock, never a second reading of the clock (REG-030).
        String shard = catalog.shard(filing.registerCode(), completedAt(canonical));
        long index = chain.appendLeaf(shard, commitment, filingId);
        return new Seal(salt, commitment, shard + "/" + index);
    }

    private Instant completedAt(byte[] canonical) {
        try {
            Instant at = Canonical.reader().readValue(canonical, Filing.class).completedAt();
            return at != null ? at : clock.now();
        } catch (IOException e) {
            throw new IllegalArgumentException("the sealed bytes are not a filing", e);
        }
    }

    @Override
    @Transactional
    public Checkpoint checkpoint(String shard) {
        List<String> leaves = chain.leaves(shard);
        HexFormat hex = HexFormat.of();
        Checkpoint c = new Checkpoint(leaves.size(),
                hex.formatHex(MerkleTree.root(leaves.stream().map(hex::parseHex).toList())));
        List<Checkpoint> known = chain.checkpoints(shard);
        if (!leaves.isEmpty() && (known.isEmpty() || known.get(known.size() - 1).treeSize() < c.treeSize())) {
            chain.saveCheckpoint(shard, c);
        }
        return c;
    }
}
