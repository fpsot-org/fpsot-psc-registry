// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code Money} of the data types model, version 0.2.0.
 *
 * @param amount the slot {@code amount}, of LinkML type {@code DecimalString}, required
 * @param currency the slot {@code currency}, of LinkML type {@code CurrencyCode}, required
 */
public record Money(String amount, String currency) {
}
