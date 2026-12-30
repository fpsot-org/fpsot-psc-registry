// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code PartyType} of the party model, version 0.1.2.
 */
public enum PartyType {
    /** The permissible value {@code person}. */
    PERSON("person"),
    /** The permissible value {@code organization}. */
    ORGANIZATION("organization");

    private final String code;

    PartyType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code PartyType}
     */
    public static PartyType fromCode(String code) {
        for (PartyType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of PartyType: " + code);
    }
}
