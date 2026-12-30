// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code PostalAddressMechanismType} of the party model, version 0.1.2.
 */
public enum PostalAddressMechanismType {
    /** The permissible value {@code postal-address}. */
    POSTAL_ADDRESS("postal-address");

    private final String code;

    PostalAddressMechanismType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code PostalAddressMechanismType}
     */
    public static PostalAddressMechanismType fromCode(String code) {
        for (PostalAddressMechanismType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of PostalAddressMechanismType: " + code);
    }
}
