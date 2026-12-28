// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code Verification} of the data types model, version 0.2.0.
 */
public enum Verification {
    /** The permissible value {@code read}. */
    READ("read"),
    /** The permissible value {@code to-be-verified}. */
    TO_BE_VERIFIED("to-be-verified");

    private final String code;

    Verification(String code) {
        this.code = code;
    }

    /**
     * Returns the permissible value, as the LinkML model writes it.
     *
     * @return the permissible value
     */
    public String code() {
        return code;
    }

    /**
     * Returns the constant of a permissible value.
     *
     * @param code the permissible value, as the LinkML model writes it
     * @return the constant
     * @throws IllegalArgumentException when the value is not one of {@code Verification}
     */
    public static Verification fromCode(String code) {
        for (Verification value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of Verification: " + code);
    }
}
