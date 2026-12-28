// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The code of a register, such as {@code pleasure-craft-licenses} (REG-010).
 *
 * @param value lowercase letters and digits, in groups joined by hyphens
 */
public record RegisterCode(String value) {

    /**
     * Creates the code: a missing value or one outside the pattern of register codes is rejected.
     */
    public RegisterCode {
        Codes.code(value, "register code");
    }

    @Override
    public String toString() {
        return value;
    }
}
