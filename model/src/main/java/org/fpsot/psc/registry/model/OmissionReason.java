// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code OmissionReason} of the registry model, version 0.2.0.
 */
public enum OmissionReason {
    /** The permissible value {@code not-public-by-law}. */
    NOT_PUBLIC_BY_LAW("not-public-by-law"),
    /** The permissible value {@code withheld-on-application}. */
    WITHHELD_ON_APPLICATION("withheld-on-application"),
    /** The permissible value {@code unknown-to-register}. */
    UNKNOWN_TO_REGISTER("unknown-to-register"),
    /** The permissible value {@code destroyed}. */
    DESTROYED("destroyed");

    private final String code;

    OmissionReason(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code OmissionReason}
     */
    public static OmissionReason fromCode(String code) {
        for (OmissionReason value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of OmissionReason: " + code);
    }
}
