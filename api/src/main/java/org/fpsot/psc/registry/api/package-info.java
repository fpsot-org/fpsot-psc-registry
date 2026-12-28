// SPDX-License-Identifier: Apache-2.0
/**
 * The port of the registry capability and its provider types, with their requests and their sealed results.
 *
 * <p>
 * {@link org.fpsot.psc.registry.api.FilingService} is the port that other capabilities call, in embedded and remote
 * mode; each of its operations runs in its own transaction (CAP-500). The other interfaces are provider types
 * (CAP-207), the seams of the registry to its sibling concerns: parties, decisions, seals and the log, authorization,
 * events and the clock. Their implementations join the transaction of the port operation that calls them. The runtime
 * module ships a local default for each of them. Every operation of the filing service, and every write of a provider
 * type, carries {@link org.fpsot.psc.registry.api.Idempotent}; an operation of a provider type without it only reads
 * (CAP-503).
 */
package org.fpsot.psc.registry.api;
