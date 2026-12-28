// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code TelephoneShortCodeMechanismType} of the party model, version 0.1.2.
 */
public enum TelephoneShortCodeMechanismType {
    /** The permissible value {@code telephone-short-code}. */
    TELEPHONE_SHORT_CODE("telephone-short-code");

    private final String code;

    TelephoneShortCodeMechanismType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code TelephoneShortCodeMechanismType}
     */
    public static TelephoneShortCodeMechanismType fromCode(String code) {
        for (TelephoneShortCodeMechanismType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of TelephoneShortCodeMechanismType: " + code);
    }
}
