// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * A search of a register by one of the search modes its profile declares (REG-080 to REG-083).
 *
 * <p>
 * The register normalizes the values by the matching rule of the mode and leaves a {@code SearchRecord}.
 *
 * @param registerCode the register
 * @param mode the code of the search mode
 * @param keys each key of the mode, with the value searched for, at least one
 * @param validAt the instant at which the rows must hold, or {@code null} for the instant of the clock port
 */
public record SearchRequest(String registerCode, String mode, Map<String, String> keys, Instant validAt) {

    /**
     * Creates the request: a missing value, an invalid code or an empty map of keys is rejected.
     */
    public SearchRequest {
        Codes.code(registerCode, "registerCode");
        Codes.code(mode, "mode");
        keys = Map.copyOf(Objects.requireNonNull(keys, "keys"));
        if (keys.isEmpty()) {
            throw new IllegalArgumentException("keys must hold at least one key");
        }
    }
}
