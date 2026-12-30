// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code PersonPartyType} of the party model, version 0.1.2.
 */
public enum PersonPartyType {
    /** The permissible value {@code person}. */
    PERSON("person");

    private final String code;

    PersonPartyType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code PersonPartyType}
     */
    public static PersonPartyType fromCode(String code) {
        for (PersonPartyType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of PersonPartyType: " + code);
    }
}
