// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code ProcessingStatus} of the registry model, version 0.2.0.
 */
public enum ProcessingStatus {
    /** The permissible value {@code received}. */
    RECEIVED("received"),
    /** The permissible value {@code in-progress}. */
    IN_PROGRESS("in-progress"),
    /** The permissible value {@code completed}. */
    COMPLETED("completed"),
    /** The permissible value {@code rejected}. */
    REJECTED("rejected"),
    /** The permissible value {@code withdrawn}. */
    WITHDRAWN("withdrawn");

    private final String code;

    ProcessingStatus(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code ProcessingStatus}
     */
    public static ProcessingStatus fromCode(String code) {
        for (ProcessingStatus value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of ProcessingStatus: " + code);
    }
}
