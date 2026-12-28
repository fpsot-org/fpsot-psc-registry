// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegistryContainer;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Reads the pleasure craft fixtures of the specification, which the model module ships in its test jar.
 */
final class Fixtures {

    static final String ROOT = "fixtures/pleasure-craft/";
    static final List<String> FILINGS = List.of("02-ownership-transfer", "04-destruction-order", "05-filing-correction",
            "06-license-renewal");

    private Fixtures() {
    }

    static JsonNode tree(String path) {
        try {
            return Canonical.reader().readTree(TestResources.bytes(ROOT + path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static <T> T read(String path, Class<T> type) {
        try {
            return Canonical.reader().readValue(TestResources.bytes(ROOT + path), type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Filing filing(String name) {
        return read("filings/" + name + ".json", Filing.class);
    }

    static List<Filing> filings() {
        List<Filing> out = new ArrayList<>();
        FILINGS.forEach(n -> out.add(filing(n)));
        return out;
    }

    static RegistryContainer chain() {
        return read("chain.json", RegistryContainer.class);
    }

    static RegistryContainer log() {
        return read("log.json", RegistryContainer.class);
    }

    static Map<String, byte[]> salts() {
        Map<String, byte[]> out = new LinkedHashMap<>();
        tree("salts.json").fields().forEachRemaining(e -> out.put(e.getKey(), HexFormat.of().parseHex(e.getValue().asText())));
        return out;
    }
}
