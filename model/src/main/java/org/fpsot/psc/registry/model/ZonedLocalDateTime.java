// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code ZonedLocalDateTime} of the data types model, version 0.2.0.
 *
 * @param localDateTime the slot {@code localDateTime}, of LinkML type {@code LocalDateTime}, required
 * @param timeZone the slot {@code timeZone}, of LinkML type {@code TimeZoneName}, required
 */
public record ZonedLocalDateTime(String localDateTime, String timeZone) {
}
