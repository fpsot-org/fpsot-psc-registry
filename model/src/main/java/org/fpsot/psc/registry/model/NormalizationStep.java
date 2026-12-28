// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code NormalizationStep} of the registry model, version 0.2.0.
 */
public enum NormalizationStep {
    /** The permissible value {@code upper-case}. */
    UPPER_CASE("upper-case"),
    /** The permissible value {@code remove-spaces}. */
    REMOVE_SPACES("remove-spaces"),
    /** The permissible value {@code remove-hyphens}. */
    REMOVE_HYPHENS("remove-hyphens");

    private final String code;

    NormalizationStep(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code NormalizationStep}
     */
    public static NormalizationStep fromCode(String code) {
        for (NormalizationStep value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of NormalizationStep: " + code);
    }
}
