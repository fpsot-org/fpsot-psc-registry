// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code PackStatus} of the registry model, version 0.2.0.
 */
public enum PackStatus {
    /** The permissible value {@code published}. */
    PUBLISHED("published"),
    /** The permissible value {@code planned}. */
    PLANNED("planned");

    private final String code;

    PackStatus(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code PackStatus}
     */
    public static PackStatus fromCode(String code) {
        for (PackStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of PackStatus: " + code);
    }
}
