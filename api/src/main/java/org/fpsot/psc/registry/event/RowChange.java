// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import java.util.Objects;

import org.fpsot.psc.registry.model.RowKind;

/**
 * One row that a filing opened, ended or left destroyed, named by its kind and entity id only (REG-102, REG-103).
 *
 * @param kind the kind of the row
 * @param entityId the id of the entity of the row
 * @param change what the filing did to the row
 */
public record RowChange(RowKind kind, String entityId, Change change) {

    /**
     * Creates the row change: a missing value or an entity id that is not a lowercase UUID is rejected.
     */
    public RowChange {
        Objects.requireNonNull(kind, "kind");
        Checks.uuid(entityId, "entityId");
        Objects.requireNonNull(change, "change");
    }

    /**
     * What a filing did to a row, with the permissible values of the schema.
     */
    public enum Change {
        /** The permissible value {@code opened}. */
        OPENED("opened"),
        /** The permissible value {@code ended}. */
        ENDED("ended"),
        /** The permissible value {@code destroyed}. */
        DESTROYED("destroyed");

        private final String code;

        Change(String code) {
            this.code = code;
        }

        /**
         * Returns the permissible value, as the schema writes it.
         *
         * @return the permissible value
         */
        public String code() {
            return code;
        }

        /**
         * Returns the constant of a permissible value.
         *
         * @param code the permissible value
         * @return the constant
         * @throws IllegalArgumentException when the value is not permissible
         */
        public static Change fromCode(String code) {
            for (Change value : values()) {
                if (value.code.equals(code)) {
                    return value;
                }
            }
            throw new IllegalArgumentException("Not a value of RowChange.Change: " + code);
        }
    }
}
