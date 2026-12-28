// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code RestatedReference} of the registry model, version 0.2.0.
 *
 * @param filingId the slot {@code filingId}, of LinkML type {@code Uuid}, required
 * @param kind the slot {@code kind}, of LinkML enumeration {@code RowKind}, required
 * @param entityId the slot {@code entityId}, of LinkML type {@code Uuid}, required
 */
public record RestatedReference(String filingId, RowKind kind, String entityId) {
}
