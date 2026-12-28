// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Checks identifiers and codes against the patterns of the registry specification.
 */
final class Codes {

    private static final Pattern UUID = Pattern
            .compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    private static final Pattern CODE = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private Codes() {
    }

    static String uuid(String value, String name) {
        Objects.requireNonNull(value, name);
        if (!UUID.matcher(value).matches()) {
            throw new IllegalArgumentException(name + " must be a lowercase UUID: " + value);
        }
        return value;
    }

    static String uuidV7(String value, String name) {
        uuid(value, name);
        if (value.charAt(14) != '7') {
            throw new IllegalArgumentException(name + " must be a UUID of version 7: " + value);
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

    static String notBlank(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
