// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Instant;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import org.fpsot.psc.registry.rules.Canonical;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Reads and writes the bodies of the registry API in the canonical JSON of the rules module.
 *
 * <p>
 * The bodies follow the serialization contract of the events: enumerations as their codes, instants in ISO-8601 UTC,
 * no null member and no empty list. The capability changes nothing in the JSON mapper that an assembly shares.
 */
final class Bodies {

    private Bodies() {
    }

    static <T> T read(byte[] body, Class<T> type) throws IOException {
        if (body == null || body.length == 0) {
            throw new IOException("the request has no body");
        }
        return Canonical.reader().readValue(body, type);
    }

    static JsonNode tree(byte[] body) throws IOException {
        if (body == null || body.length == 0) {
            throw new IOException("the request has no body");
        }
        return Canonical.reader().readTree(body);
    }

    static <T> T convert(JsonNode node, Class<T> type) throws IOException {
        return Canonical.reader().treeToValue(node, type);
    }

    static Instant instant(String value) {
        return value == null || value.isBlank() ? null : Instant.parse(value);
    }

    /** Returns the JSON tree of a record with one more member, such as the reason of a rejection. */
    static JsonNode with(Object value, String name, String member) {
        try {
            ObjectNode tree = (ObjectNode) Canonical.reader().readTree(Canonical.bytes(value));
            tree.put(name, member);
            return tree;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Response ok(Object value) {
        return Response.ok(Canonical.bytes(value), MediaType.APPLICATION_JSON_TYPE).build();
    }

    static Response created(URI location, Object value) {
        return Response.created(location).type(MediaType.APPLICATION_JSON_TYPE).entity(Canonical.bytes(value)).build();
    }
}
