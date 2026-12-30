// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code ProfileSource} of the data types model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code CodeValue}, required
 * @param title the slot {@code title}, of LinkML type {@code string}, required
 * @param url the slot {@code url}, of LinkML type {@code uri}
 * @param version the slot {@code version}, of LinkML type {@code string}
 * @param date the slot {@code date}, of LinkML type {@code string}
 * @param archive the slot {@code archive}, of LinkML type {@code uri}
 * @param verification the slot {@code verification}, of LinkML enumeration {@code Verification}, required
 */
public record ProfileSource(String id, String title, String url, String version, String date, String archive,
        Verification verification) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public ProfileSource {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(verification, "verification");
    }
}
