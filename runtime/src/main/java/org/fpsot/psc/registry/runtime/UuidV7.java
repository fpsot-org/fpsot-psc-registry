// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;

/** Makes the UUIDs of version 7 of RFC 9562 that name the records of a register. */
final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private UuidV7() {
    }

    /**
     * Returns a new id for the current system time.
     *
     * @return a lowercase UUID of version 7
     */
    static String next() {
        return of(Instant.now()).toString();
    }

    /**
     * Returns a new id for an instant.
     *
     * @param at the instant whose milliseconds lead the id
     * @return a UUID of version 7
     */
    static UUID of(Instant at) {
        long millis = at.toEpochMilli() & 0xFFFF_FFFF_FFFFL;
        long high = (millis << 16) | 0x7000L | (RANDOM.nextInt() & 0x0FFFL);
        long low = (RANDOM.nextLong() & 0x3FFF_FFFF_FFFF_FFFFL) | 0x8000_0000_0000_0000L;
        return new UUID(high, low);
    }
}
