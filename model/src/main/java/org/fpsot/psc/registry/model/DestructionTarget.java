// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code DestructionTarget} of the registry model, version 0.2.0.
 *
 * @param path the slot {@code path}, of LinkML type {@code FieldPath}, required
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 */
public record DestructionTarget(String path, String id) {
}
