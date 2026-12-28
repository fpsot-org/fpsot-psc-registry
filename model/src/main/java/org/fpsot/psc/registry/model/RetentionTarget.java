// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML enumeration {@code RetentionTarget} of the registry model, version 0.2.0.
 */
public enum RetentionTarget {
    /** The permissible value {@code filing-type}. */
    FILING_TYPE("filing-type"),
    /** The permissible value {@code evidence-type}. */
    EVIDENCE_TYPE("evidence-type");

    private final String code;

    RetentionTarget(String code) {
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
     * @throws IllegalArgumentException when the value is not one of {@code RetentionTarget}
     */
    public static RetentionTarget fromCode(String code) {
        for (RetentionTarget value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Not a value of RetentionTarget: " + code);
    }
}
