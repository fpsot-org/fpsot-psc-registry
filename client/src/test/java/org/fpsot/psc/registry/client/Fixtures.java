// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Reads the fixtures of the registry specification from the test jar of the model module. */
final class Fixtures {

    static final List<String> FILINGS = List.of("02-ownership-transfer", "04-destruction-order",
            "05-filing-correction", "06-license-renewal");

    private static final ObjectMapper PLAIN = new ObjectMapper();

    private Fixtures() {
    }

    static byte[] bytes(String path) {
        try (InputStream in = Fixtures.class.getClassLoader()
                .getResourceAsStream("fixtures/pleasure-craft/" + path)) {
            if (in == null) {
                throw new IllegalStateException("no fixture " + path);
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static JsonNode tree(String path) {
        return tree(bytes(path));
    }

    static JsonNode tree(byte[] json) {
        try {
            return PLAIN.readTree(json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static byte[] bytes(JsonNode node) {
        try {
            return PLAIN.writeValueAsBytes(node);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static byte[] filing(String name) {
        return bytes("filings/" + name + ".json");
    }
}
