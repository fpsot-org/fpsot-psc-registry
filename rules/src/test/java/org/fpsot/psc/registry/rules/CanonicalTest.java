// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.PleasureCraft;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.node.ObjectNode;

class CanonicalTest {

    static final List<String> FILINGS = Fixtures.FILINGS;

    @ParameterizedTest
    @FieldSource("FILINGS")
    void recordGivesTheBytesOfItsJson(String name) {
        String raw = new String(Canonical.bytes(Fixtures.tree("filings/" + name + ".json")), StandardCharsets.UTF_8);
        String fromRecord = new String(Canonical.bytes(Fixtures.filing(name)), StandardCharsets.UTF_8);
        assertEquals(raw, fromRecord);
    }

    @Test
    void assetIsReadAsItsKind() {
        Filing correction = Fixtures.filing("05-filing-correction");
        PleasureCraft craft = (PleasureCraft) correction.changes().opens().assets().get(0);
        assertEquals("67.1", craft.enginePowerKw());
    }

    @Test
    void writesWhatPythonJsonDumpsWrites() {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("z", List.of());
        doc.put("b", "é \"q\" \\ \n \u0001 /\u2028");
        doc.put("a", Map.of("y", 1, "x", true));
        doc.put("n", null);
        doc.put("f", List.of(1.0, 0.1, 1e16, 1.5e-5, 123456789.25, -2.5));
        // json.dumps(doc, sort_keys=True, separators=(",", ":"), ensure_ascii=False)
        String python = "{\"a\":{\"x\":true,\"y\":1},\"b\":\"é \\\"q\\\" \\\\ \\n \\u0001 /\u2028\","
                + "\"f\":[1.0,0.1,1e+16,1.5e-05,123456789.25,-2.5],\"n\":null,\"z\":[]}";
        assertEquals(python, new String(Canonical.bytes(doc), StandardCharsets.UTF_8));
    }

    @Test
    void keysSortByCodePoint() {
        Map<String, Object> doc = new LinkedHashMap<>();
        doc.put("！", 1);
        doc.put("😀", 2);
        doc.put("B", 3);
        doc.put("a", 4);
        assertEquals("{\"B\":3,\"a\":4,\"！\":1,\"😀\":2}",
                new String(Canonical.bytes(doc), StandardCharsets.UTF_8));
    }

    @Test
    void explicitEmptyListsNullsAndOtherInstantSpellingsGiveTheSameSealedBytes() throws Exception {
        ObjectNode variant = (ObjectNode) Fixtures.tree("filings/02-ownership-transfer.json");
        variant.putArray("destroys");
        variant.putNull("corrects");
        variant.put("submittedAt", "2026-06-25T15:00:00.000Z");
        variant.put("effectiveAt", "2026-06-10T16:00:00+00:00");
        Filing fromVariant = Canonical.reader().treeToValue(variant, Filing.class);
        assertEquals(new String(Canonical.bytes(Fixtures.filing("02-ownership-transfer")), StandardCharsets.UTF_8),
                new String(Canonical.bytes(fromVariant), StandardCharsets.UTF_8));
    }

    @Test
    void readerIsImmutable() {
        ObjectReader reader = Canonical.reader();
        assertEquals(ObjectReader.class, reader.getClass());
    }
}
