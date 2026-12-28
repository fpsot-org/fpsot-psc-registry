// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import org.fpsot.psc.registry.api.SealAndLog;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.LogShard;
import org.fpsot.psc.registry.model.Tombstone;

import io.smallrye.common.annotation.Identifier;

/** The public reads of a register that the filing service does not offer: tombstones and the log (REG-094, REG-032). */
@ApplicationScoped
public class RegistryReads {

    private final RegistryCatalog catalog;
    private final ChainStore chain;
    private final SealAndLog seals;

    RegistryReads(RegistryCatalog catalog, ChainStore chain, @Identifier("registry") SealAndLog seals) {
        this.catalog = catalog;
        this.chain = chain;
        this.seals = seals;
    }

    /**
     * Returns the tombstones of a register.
     *
     * @param registerCode the register code
     * @return the tombstones, in order of sequence
     */
    @Transactional
    public List<Tombstone> tombstones(String registerCode) {
        return chain.tombstones(known(registerCode));
    }

    /**
     * Returns the shard of the log of a register for a year, with its latest checkpoint.
     *
     * @param registerCode the register code
     * @param year the UTC year
     * @return the shard
     */
    @Transactional
    public LogShard log(String registerCode, int year) {
        String shard = catalog.shard(known(registerCode), year);
        List<String> leaves = chain.leaves(shard);
        List<Checkpoint> checkpoints = new ArrayList<>(chain.checkpoints(shard));
        if (!leaves.isEmpty()
                && (checkpoints.isEmpty() || checkpoints.get(checkpoints.size() - 1).treeSize() < leaves.size())) {
            checkpoints.add(seals.checkpoint(shard));
        }
        return new LogShard(shard, leaves, checkpoints);
    }

    private String known(String registerCode) {
        return catalog.register(registerCode)
                .orElseThrow(() -> new IllegalArgumentException("register " + registerCode + " is not kept here"))
                .code();
    }
}
