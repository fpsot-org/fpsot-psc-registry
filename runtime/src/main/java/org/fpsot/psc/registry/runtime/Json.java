// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.fpsot.psc.registry.rules.Canonical;

/** Writes and reads the canonical JSON that the stores keep in their {@code jsonb} columns. */
final class Json {

    private Json() {
    }

    static String write(Object value) {
        return new String(Canonical.bytes(value), StandardCharsets.UTF_8);
    }

    static <T> T read(String json, Class<T> type) {
        try {
            return Canonical.reader().readValue(json, type);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read a stored " + type.getSimpleName(), e);
        }
    }
}
