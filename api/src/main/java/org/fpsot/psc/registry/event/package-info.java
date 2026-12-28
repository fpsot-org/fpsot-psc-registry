// SPDX-License-Identifier: Apache-2.0
/**
 * The two business events of the registry, as plain records, and their CloudEvents envelope (REG-102, CAP-409).
 *
 * <p>
 * The payloads hold only the ids of filings and rows, codes and instants (REG-103). Their published schemas sit next to
 * the classes, under {@code org/fpsot/psc/registry/events/}, as unchanged copies of the registry specification.
 *
 * <p>
 * The serialization contract of every JSON mapper of these records is fixed. Enumerations are written as their
 * {@code code()}, such as {@code owner-group}. Instants are ISO-8601 timestamps in UTC, such as
 * {@code 2026-06-26T15:00:00Z}, never numbers. Inclusion is {@code NON_EMPTY}: a {@code null} optional property and an
 * empty list are left out. The component names are the property names of the schemas and of CloudEvents. With these
 * settings the records serialize as the events of the fixtures.
 */
package org.fpsot.psc.registry.event;
