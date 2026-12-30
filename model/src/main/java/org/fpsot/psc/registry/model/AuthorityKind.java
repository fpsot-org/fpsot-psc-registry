// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code AuthorityKind} of the registry model, version 0.2.0.
 */
public enum AuthorityKind {
    /** The permissible value {@code own-behalf}. */
    OWN_BEHALF("own-behalf"),
    /** The permissible value {@code representation}. */
    REPRESENTATION("representation"),
    /** The permissible value {@code statutory-power}. */
    STATUTORY_POWER("statutory-power"),
    /** The permissible value {@code order}. */
    ORDER("order");

    private final String code;

    AuthorityKind(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code AuthorityKind}
     */
    public static AuthorityKind fromCode(String code) {
        for (AuthorityKind value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of AuthorityKind: " + code);
    }
}
