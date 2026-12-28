// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The id of a filing, a lowercase UUID (REG-021).
 *
 * @param value the UUID in its lowercase text form
 */
public record FilingId(String value) {

    /**
     * Creates the id: a missing value or one that is not a lowercase UUID is rejected.
     */
    public FilingId {
        Codes.uuid(value, "filing id");
    }

    @Override
    public String toString() {
        return value;
    }
}
