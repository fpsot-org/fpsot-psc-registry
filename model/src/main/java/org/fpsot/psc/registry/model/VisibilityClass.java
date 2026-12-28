// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code VisibilityClass} of the data types model, version 0.2.0.
 */
public enum VisibilityClass {
    /** The permissible value {@code public}. */
    PUBLIC("public"),
    /** The permissible value {@code parties}. */
    PARTIES("parties"),
    /** The permissible value {@code agency}. */
    AGENCY("agency"),
    /** The permissible value {@code restricted}. */
    RESTRICTED("restricted");

    private final String code;

    VisibilityClass(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code VisibilityClass}
     */
    public static VisibilityClass fromCode(String code) {
        for (VisibilityClass value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of VisibilityClass: " + code);
    }
}
