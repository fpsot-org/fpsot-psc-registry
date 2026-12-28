// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.PleasureCraft;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.model.kinds.AssetKinds;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import com.fasterxml.jackson.databind.JsonNode;

/** The JSON of the client follows the serialization contract of the registry (event/package-info). */
class ClientJsonTest {

    static final List<String> FILINGS = Fixtures.FILINGS;

    @ParameterizedTest
    @FieldSource("FILINGS")
    void aFilingWritesTheBytesOfItsFixture(String name) {
        Filing filing = ClientJson.read(Fixtures.filing(name), Filing.class);
        assertEquals(Fixtures.tree(Fixtures.filing(name)), Fixtures.tree(ClientJson.write(filing)));
    }

    @Test
    void anAssetIsReadAsItsKind() {
        Filing correction = ClientJson.read(Fixtures.filing("05-filing-correction"), Filing.class);
        assertTrue(correction.changes().opens().assets().get(0) instanceof PleasureCraft);
    }

    @Test
    void anAssetKindRegisteredByAPackIsReadAsItsClass() {
        AssetKinds.register("ex-client-kind", PleasureCraft.class);
        JsonNode asset = Fixtures.tree(Fixtures.filing("05-filing-correction")).path("changes").path("opens")
                .path("assets").get(0);
        ((com.fasterxml.jackson.databind.node.ObjectNode) asset).put("assetKind", "ex-client-kind");
        Asset read = ClientJson.read(Fixtures.bytes(asset), Asset.class);
        assertEquals("ex-client-kind", assertInstanceOf(PleasureCraft.class, read).assetKind());
    }

    @Test
    void snapshotsChainEntriesAndTombstonesWriteTheirFixtures() {
        for (JsonNode s : Fixtures.tree("snapshots.json").path("snapshots")) {
            StateSnapshot snapshot = ClientJson.read(Fixtures.bytes(s), StateSnapshot.class);
            assertEquals(s, Fixtures.tree(ClientJson.write(snapshot)));
        }
        JsonNode chain = Fixtures.tree("chain.json");
        for (JsonNode c : chain.path("chainEntries")) {
            assertEquals(c, Fixtures.tree(ClientJson.write(ClientJson.read(Fixtures.bytes(c), ChainEntry.class))));
        }
        for (JsonNode t : chain.path("tombstones")) {
            assertEquals(t, Fixtures.tree(ClientJson.write(ClientJson.read(Fixtures.bytes(t), Tombstone.class))));
        }
    }

    @Test
    void extractsAndSearchRecordsWriteTheirFixtures() {
        JsonNode views = Fixtures.tree("views.json");
        for (JsonNode x : views.path("extracts")) {
            assertEquals(x, Fixtures.tree(ClientJson.write(ClientJson.read(Fixtures.bytes(x), Extract.class))));
        }
        for (JsonNode r : views.path("searchRecords")) {
            assertEquals(r,
                    Fixtures.tree(ClientJson.write(ClientJson.read(Fixtures.bytes(r), SearchRecord.class))));
        }
    }

    @Test
    void enumsAreCodesInstantsAreUtcAndNullsAndEmptyListsAreLeftOut() {
        CompletionRequest request = new CompletionRequest(ProcessingStatus.COMPLETED,
                new Actor("acct-3e90b5", Set.of()), null);
        String json = new String(ClientJson.write(request), StandardCharsets.UTF_8);
        assertEquals("{\"target\":\"completed\",\"actor\":{\"id\":\"acct-3e90b5\"}}", json);
        String instant = new String(ClientJson.write(Instant.parse("2026-06-26T15:00:00Z")), StandardCharsets.UTF_8);
        assertEquals("\"2026-06-26T15:00:00Z\"", instant);
    }

    @Test
    void anUnknownMemberIsIgnoredSoThatANewerServerStaysReadable() {
        JsonNode tree = Fixtures.tree(Fixtures.filing("02-ownership-transfer"));
        ((com.fasterxml.jackson.databind.node.ObjectNode) tree).put("addedInALaterVersion", "x");
        Filing filing = ClientJson.read(Fixtures.bytes(tree), Filing.class);
        assertFalse(new String(ClientJson.write(filing), StandardCharsets.UTF_8).contains("addedInALaterVersion"));
    }
}
