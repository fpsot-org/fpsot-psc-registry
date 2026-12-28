// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code LegalEffect} of the registry model, version 0.2.0.
 */
public enum LegalEffect {
    /** The permissible value {@code administrative-identification}. */
    ADMINISTRATIVE_IDENTIFICATION("administrative-identification"),
    /** The permissible value {@code notice-opposability}. */
    NOTICE_OPPOSABILITY("notice-opposability"),
    /** The permissible value {@code title}. */
    TITLE("title");

    private final String code;

    LegalEffect(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code LegalEffect}
     */
    public static LegalEffect fromCode(String code) {
        for (LegalEffect value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of LegalEffect: " + code);
    }
}
