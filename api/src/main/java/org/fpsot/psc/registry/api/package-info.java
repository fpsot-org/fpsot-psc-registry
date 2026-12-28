// SPDX-License-Identifier: Apache-2.0
/**
 * The ports of the registry capability, with their requests and their sealed results.
 *
 * <p>
 * {@link org.fpsot.psc.registry.api.FilingService} is the port that other capabilities call, in embedded and remote
 * mode. The other ports are the seams of the registry to its sibling concerns: parties, decisions, seals and the log,
 * authorization, events and the clock. The runtime module ships a local default for each of them. Every operation of
 * the filing service, and every write of the other ports, carries {@link org.fpsot.psc.registry.api.Idempotent}; an
 * operation of the other ports without it only reads (CAP-503).
 */
package org.fpsot.psc.registry.api;
