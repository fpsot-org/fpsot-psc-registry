// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code MatchingRule} of the registry model, version 0.2.0.
 */
public enum MatchingRule {
    /** The permissible value {@code exact}. */
    EXACT("exact"),
    /** The permissible value {@code normalized}. */
    NORMALIZED("normalized"),
    /** The permissible value {@code similar}. */
    SIMILAR("similar");

    private final String code;

    MatchingRule(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code MatchingRule}
     */
    public static MatchingRule fromCode(String code) {
        for (MatchingRule value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of MatchingRule: " + code);
    }
}
