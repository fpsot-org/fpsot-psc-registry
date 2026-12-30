// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

/** The address of the registry that runs in another process, for the tests of remote mode (demonstration 3). */
public final class RegistryServer {

    private static volatile String url;

    private RegistryServer() {
    }

    /**
     * Returns the base URL of the registry in another process.
     *
     * @return the URL, or null when no such registry runs
     */
    public static String url() {
        return url;
    }

    static void url(String value) {
        url = value;
    }
}
