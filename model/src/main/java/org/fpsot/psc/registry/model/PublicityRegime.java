// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code PublicityRegime} of the registry model, version 0.2.0.
 */
public enum PublicityRegime {
    /** The permissible value {@code public}. */
    PUBLIC("public"),
    /** The permissible value {@code public-with-exceptions}. */
    PUBLIC_WITH_EXCEPTIONS("public-with-exceptions"),
    /** The permissible value {@code gated}. */
    GATED("gated"),
    /** The permissible value {@code closed}. */
    CLOSED("closed");

    private final String code;

    PublicityRegime(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code PublicityRegime}
     */
    public static PublicityRegime fromCode(String code) {
        for (PublicityRegime value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of PublicityRegime: " + code);
    }
}
