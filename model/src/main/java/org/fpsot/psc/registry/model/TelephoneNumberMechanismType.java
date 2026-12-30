// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code TelephoneNumberMechanismType} of the party model, version 0.1.2.
 */
public enum TelephoneNumberMechanismType {
    /** The permissible value {@code telephone-number}. */
    TELEPHONE_NUMBER("telephone-number");

    private final String code;

    TelephoneNumberMechanismType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code TelephoneNumberMechanismType}
     */
    public static TelephoneNumberMechanismType fromCode(String code) {
        for (TelephoneNumberMechanismType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of TelephoneNumberMechanismType: " + code);
    }
}
