// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code Fraction} of the registry model, version 0.2.0.
 *
 * @param numerator the slot {@code numerator}, of LinkML type {@code integer}, required
 * @param denominator the slot {@code denominator}, of LinkML type {@code integer}, required
 */
public record Fraction(long numerator, long denominator) {
}
