// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

/**
 * Demonstration 1, the static part: the two capabilities of the assembly declare different capability names and
 * different configuration prefixes in their extension descriptors (CAP-105, CAP-407).
 */
class DescriptorsTest {

    @Test
    void theTwoCapabilitiesHaveTheirOwnNameAndPrefix() throws IOException {
        Set<String> capabilities = new TreeSet<>();
        for (URL url : Collections.list(getClass().getClassLoader()
                .getResources("META-INF/quarkus-extension.properties"))) {
            Properties p = new Properties();
            try (InputStream in = url.openStream()) {
                p.load(in);
            }
            String provides = p.getProperty("provides-capabilities", "");
            if (provides.startsWith("org.fpsot.psc.")) {
                capabilities.add(provides);
            }
        }
        assertEquals(Set.of("org.fpsot.psc.notice", "org.fpsot.psc.registry"), capabilities);

        List<String> prefixes = new ArrayList<>();
        for (URL url : Collections.list(getClass().getClassLoader().getResources("META-INF/quarkus-extension.yaml"))) {
            try (InputStream in = url.openStream()) {
                String yaml = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                yaml.lines().map(String::trim).filter(l -> l.startsWith("- \"fpsot.")).forEach(prefixes::add);
            }
        }
        assertEquals(2, prefixes.size(), prefixes::toString);
        assertNotEquals(prefixes.get(0), prefixes.get(1));
    }
}
