// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code RegistryContainer} of the registry model, version 0.2.0.
 *
 * @param filings the slot {@code filings}, of LinkML class {@code Filing}, a list that is never null
 * @param chainEntries the slot {@code chainEntries}, of LinkML class {@code ChainEntry}, a list that is never null
 * @param tombstones the slot {@code tombstones}, of LinkML class {@code Tombstone}, a list that is never null
 * @param snapshots the slot {@code snapshots}, of LinkML class {@code StateSnapshot}, a list that is never null
 * @param extracts the slot {@code extracts}, of LinkML class {@code Extract}, a list that is never null
 * @param logShards the slot {@code logShards}, of LinkML class {@code LogShard}, a list that is never null
 * @param searchRecords the slot {@code searchRecords}, of LinkML class {@code SearchRecord}, a list that is never null
 */
public record RegistryContainer(List<Filing> filings, List<ChainEntry> chainEntries, List<Tombstone> tombstones,
        List<StateSnapshot> snapshots, List<Extract> extracts, List<LogShard> logShards, List<SearchRecord> searchRecords) {

    /**
     * Creates the record: a missing list becomes an empty list.
     */
    public RegistryContainer {
        filings = filings == null ? List.of() : List.copyOf(filings);
        chainEntries = chainEntries == null ? List.of() : List.copyOf(chainEntries);
        tombstones = tombstones == null ? List.of() : List.copyOf(tombstones);
        snapshots = snapshots == null ? List.of() : List.copyOf(snapshots);
        extracts = extracts == null ? List.of() : List.copyOf(extracts);
        logShards = logShards == null ? List.of() : List.copyOf(logShards);
        searchRecords = searchRecords == null ? List.of() : List.copyOf(searchRecords);
    }
}
