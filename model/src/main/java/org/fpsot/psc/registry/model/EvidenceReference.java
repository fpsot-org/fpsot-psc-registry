// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code EvidenceReference} of the registry model, version 0.2.0.
 *
 * @param evidenceType the slot {@code evidenceType}, of LinkML type {@code CodeValue}, required
 * @param documentId the slot {@code documentId}, of LinkML type {@code Uuid}, required
 * @param digest the slot {@code digest}, of LinkML type {@code Sha256Digest}, required
 * @param retentionClass the slot {@code retentionClass}, of LinkML type {@code CodeValue}, required
 */
public record EvidenceReference(String evidenceType, String documentId, String digest, String retentionClass) {
}
