// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code DeadlineStatus} of the registry model, version 0.2.0.
 */
public enum DeadlineStatus {
    /** The permissible value {@code met}. */
    MET("met"),
    /** The permissible value {@code missed}. */
    MISSED("missed");

    private final String code;

    DeadlineStatus(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code DeadlineStatus}
     */
    public static DeadlineStatus fromCode(String code) {
        for (DeadlineStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of DeadlineStatus: " + code);
    }
}
