// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Checks the values of the event payloads against the patterns of their schemas.
 */
final class Checks {

    private static final Pattern UUID = Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern CODE = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private Checks() {
    }

    static String uuid(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!UUID.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " must be a lowercase UUID: " + value);
        }
        return value;
    }

    static String code(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!CODE.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " must be a lowercase code with hyphens: " + value);
        }
        return value;
    }

    static String optionalCode(String value, String name) {
        return value == null ? null : code(value, name);
    }

    static long sequence(long value) {
        if (value < 1) {
            throw new IllegalArgumentException("sequence must be 1 or more: " + value);
        }
        return value;
    }
}
