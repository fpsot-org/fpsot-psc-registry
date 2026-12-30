// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code GeometryType} of the data types model, version 0.2.0.
 */
public enum GeometryType {
    /** The permissible value {@code Point}. */
    POINT("Point");

    private final String code;

    GeometryType(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code GeometryType}
     */
    public static GeometryType fromCode(String code) {
        for (GeometryType value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of GeometryType: " + code);
    }
}
