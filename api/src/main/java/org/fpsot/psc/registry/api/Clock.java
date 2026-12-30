// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;

/**
 * The provider type that tells a register the current instant (REG-023).
 *
 * <p>
 * The default reads the system clock. A test build may set it, as the repository declares under TST-029, to replay
 * the dates of the fixtures. The time zone comes from the profile, not from this provider type.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface Clock {

    /**
     * Returns the current instant.
     *
     * @return the instant, in UTC
     */
    Instant now();
}
