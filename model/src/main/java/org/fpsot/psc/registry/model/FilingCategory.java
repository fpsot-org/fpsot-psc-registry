// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code FilingCategory} of the registry model, version 0.2.0.
 */
public enum FilingCategory {
    /** The permissible value {@code change}. */
    CHANGE("change"),
    /** The permissible value {@code correction}. */
    CORRECTION("correction"),
    /** The permissible value {@code destruction}. */
    DESTRUCTION("destruction"),
    /** The permissible value {@code holder-declaration}. */
    HOLDER_DECLARATION("holder-declaration");

    private final String code;

    FilingCategory(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code FilingCategory}
     */
    public static FilingCategory fromCode(String code) {
        for (FilingCategory value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of FilingCategory: " + code);
    }
}
