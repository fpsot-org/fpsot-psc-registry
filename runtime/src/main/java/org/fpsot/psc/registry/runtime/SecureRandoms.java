// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.security.SecureRandom;

/**
 * Holds the secure random generator of the runtime module: the salts of the commitments and the UUIDs of version 7.
 *
 * <p>
 * Quarkus initializes the classes of an application at build time. A native executable would then carry a generator
 * seeded by the build, which native-image refuses. The deployment module initializes this class at run time instead,
 * and no other class of the module keeps a static generator.
 */
final class SecureRandoms {

    /** The generator, created when the executable starts. */
    static final SecureRandom RANDOM = new SecureRandom();

    private SecureRandoms() {
    }
}
