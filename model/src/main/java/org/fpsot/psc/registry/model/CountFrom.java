// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code CountFrom} of the registry model, version 0.2.0.
 */
public enum CountFrom {
    /** The permissible value {@code effective-date}. */
    EFFECTIVE_DATE("effective-date"),
    /** The permissible value {@code submission-date}. */
    SUBMISSION_DATE("submission-date"),
    /** The permissible value {@code completion-date}. */
    COMPLETION_DATE("completion-date");

    private final String code;

    CountFrom(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code CountFrom}
     */
    public static CountFrom fromCode(String code) {
        for (CountFrom value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of CountFrom: " + code);
    }
}
