// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.Tombstone;

/**
 * A filing as the register holds it: the filing itself, or its tombstone once destroyed (REG-027, REG-094).
 */
public sealed interface FilingView {

    /**
     * The register holds the filing.
     *
     * @param filing the filing
     */
    record Present(Filing filing) implements FilingView {

        /**
         * Creates the view: a missing filing is rejected.
         */
        public Present {
            Objects.requireNonNull(filing, "filing");
        }
    }

    /**
     * A destruction filing destroyed the filing; its tombstone stays.
     *
     * @param tombstone the tombstone of the filing
     */
    record Destroyed(Tombstone tombstone) implements FilingView {

        /**
         * Creates the view: a missing tombstone is rejected.
         */
        public Destroyed {
            Objects.requireNonNull(tombstone, "tombstone");
        }
    }
}
