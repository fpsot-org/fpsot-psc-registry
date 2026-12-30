// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code RowKind} of the registry model, version 0.2.0.
 */
public enum RowKind {
    /** The permissible value {@code asset}. */
    ASSET("asset"),
    /** The permissible value {@code owner-group}. */
    OWNER_GROUP("owner-group"),
    /** The permissible value {@code entitlement}. */
    ENTITLEMENT("entitlement"),
    /** The permissible value {@code encumbrance}. */
    ENCUMBRANCE("encumbrance");

    private final String code;

    RowKind(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code RowKind}
     */
    public static RowKind fromCode(String code) {
        for (RowKind value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of RowKind: " + code);
    }
}
