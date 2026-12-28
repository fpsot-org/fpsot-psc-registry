// SPDX-License-Identifier: Apache-2.0
/**
 * The two business events of the registry, as plain records, and their CloudEvents envelope (REG-102, CAP-409).
 *
 * <p>
 * The payloads hold only the ids of filings and rows, codes and instants (REG-103). Their published schemas sit next to
 * the classes, under {@code org/fpsot/psc/registry/events/}, as unchanged copies of the registry specification.
 */
package org.fpsot.psc.registry.event;
