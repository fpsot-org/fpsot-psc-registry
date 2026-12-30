// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code ConditionTest} of the registry model, version 0.2.0.
 */
public enum ConditionTest {
    /** The permissible value {@code present}. */
    PRESENT("present"),
    /** The permissible value {@code absent}. */
    ABSENT("absent");

    private final String code;

    ConditionTest(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code ConditionTest}
     */
    public static ConditionTest fromCode(String code) {
        for (ConditionTest value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of ConditionTest: " + code);
    }
}
