// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

/** The mode of the build under test, which Failsafe passes from the Maven build (CAP-501). */
public final class Modes {

    private Modes() {
    }

    /**
     * Tells whether the assembly under test was built in embedded mode.
     *
     * @return true for embedded mode
     */
    public static boolean embedded() {
        return !remote();
    }

    /**
     * Tells whether the assembly under test was built in remote mode.
     *
     * @return true for remote mode
     */
    public static boolean remote() {
        return "remote".equals(System.getProperty("fpsot.registry.mode"));
    }
}
