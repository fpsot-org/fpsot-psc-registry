// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code ExtractField} of the registry model, version 0.2.0.
 *
 * @param path the slot {@code path}, of LinkML type {@code FieldPath}, required
 * @param entityId the slot {@code entityId}, of LinkML type {@code Uuid}, required
 * @param value the slot {@code value}, of LinkML class {@code Any}, required
 */
public record ExtractField(String path, String entityId, Object value) {
}
