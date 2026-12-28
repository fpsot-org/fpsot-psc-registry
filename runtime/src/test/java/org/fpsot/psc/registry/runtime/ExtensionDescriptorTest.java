// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.junit.jupiter.api.Test;

/** The extension descriptor that the build generates names the capability and the deployment artifact (CAP-105). */
class ExtensionDescriptorTest {

    @Test
    void theDescriptorProvidesTheCapabilityName() throws IOException {
        Properties p = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("META-INF/quarkus-extension.properties")) {
            assertNotNull(in, "the build generates META-INF/quarkus-extension.properties");
            p.load(in);
        }
        assertEquals("org.fpsot.psc.registry", p.getProperty("provides-capabilities"));
        assertEquals("org.fpsot.psc.registry:fpsot-psc-registry-deployment:0.1.0-SNAPSHOT",
                p.getProperty("deployment-artifact"));
    }

    @Test
    void theDescriptorDeclaresNoNativeField() throws IOException {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("META-INF/quarkus-extension.yaml")) {
            assertNotNull(in);
            String yaml = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertFalse(yaml.contains("native"), "CAP-603: native support is a Maven property");
        }
    }
}
