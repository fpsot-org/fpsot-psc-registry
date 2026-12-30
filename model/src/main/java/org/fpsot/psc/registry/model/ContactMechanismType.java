// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code ContactMechanismType} of the party model, version 0.1.2.
 */
public enum ContactMechanismType {
    /** The permissible value {@code postal-address}. */
    POSTAL_ADDRESS("postal-address"),
    /** The permissible value {@code telephone-number}. */
    TELEPHONE_NUMBER("telephone-number"),
    /** The permissible value {@code telephone-short-code}. */
    TELEPHONE_SHORT_CODE("telephone-short-code"),
    /** The permissible value {@code email-address}. */
    EMAIL_ADDRESS("email-address");

    private final String code;

    ContactMechanismType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code ContactMechanismType}
     */
    public static ContactMechanismType fromCode(String code) {
        for (ContactMechanismType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of ContactMechanismType: " + code);
    }
}
