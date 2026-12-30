// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.Optional;

import org.eclipse.microprofile.config.ConfigProvider;

import io.quarkus.runtime.annotations.Recorder;
import io.quarkus.runtime.configuration.ConfigurationException;

/** The run-time checks that the build steps of the capability record (CAP-203). */
@Recorder
public class RegistryRecorder {

    /** The key of the address of the registry that the client of remote mode calls. */
    public static final String CLIENT_URL = "quarkus.rest-client.registry.url";

    /** The message of the startup failure of a remote assembly without the address of the registry. */
    public static final String NO_CLIENT_URL = "fpsot.registry.mode is remote but " + CLIENT_URL + " is not set";

    /** Creates the recorder; Quarkus creates it for the build steps. */
    public RegistryRecorder() {
    }

    /**
     * Fails the startup of a remote assembly that does not set the address of the registry, so that a misconfigured
     * deployment never passes its readiness check.
     */
    public void checkRemoteClient() {
        Optional<String> url = ConfigProvider.getConfig().getOptionalValue(CLIENT_URL, String.class);
        if (url.isEmpty() || url.get().isBlank()) {
            throw new ConfigurationException(NO_CLIENT_URL);
        }
    }
}
