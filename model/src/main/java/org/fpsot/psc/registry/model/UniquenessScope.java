// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code UniquenessScope} of the registry model, version 0.2.0.
 */
public enum UniquenessScope {
    /** The permissible value {@code register-forever}. */
    REGISTER_FOREVER("register-forever"),
    /** The permissible value {@code register-while-active}. */
    REGISTER_WHILE_ACTIVE("register-while-active"),
    /** The permissible value {@code issuer-global}. */
    ISSUER_GLOBAL("issuer-global");

    private final String code;

    UniquenessScope(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code UniquenessScope}
     */
    public static UniquenessScope fromCode(String code) {
        for (UniquenessScope value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of UniquenessScope: " + code);
    }
}
