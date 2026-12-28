// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code SealProfile} of the registry model, version 0.2.0.
 */
public enum SealProfile {
    /** The permissible value {@code seal-log}. */
    SEAL_LOG("seal-log"),
    /** The permissible value {@code seal-log-preserve}. */
    SEAL_LOG_PRESERVE("seal-log-preserve");

    private final String code;

    SealProfile(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code SealProfile}
     */
    public static SealProfile fromCode(String code) {
        for (SealProfile value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of SealProfile: " + code);
    }
}
