// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Runs the feature files in English and in French against the launched assembly, with one step package for both
 * languages (TST-035, TST-065). Cucumber JVM runs from here, with the address of the launched assembly that the
 * integration test sets. Each language writes its JSON report under {@code target/cucumber/}.
 *
 * <p>
 * The embedded build runs every scenario except those of remote mode; the remote build runs the scenarios of the port
 * (CAP-501, CAP-507) against the registry of the embedded build in another process.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
@WithTestResource(value = RegistryServerResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class CucumberIT {

    @Test
    void english() {
        assertEquals(0, run("en"), "Cucumber failed in English; see target/cucumber/en.json");
    }

    @Test
    void french() {
        assertEquals(0, run("fr"), "Cucumber failed in French; see target/cucumber/fr.json");
    }

    private static byte run(String language) {
        if (Modes.remote()) {
            assumeTrue(RegistryServerResource.running(), "the image is absent and -Dfpsot.app.allow-missing-image=true");
        }
        String tags = Modes.remote() ? "(@CAP-501 or @CAP-507) and not @mode-embedded" : "not @mode-remote";
        Path report = Path.of(System.getProperty("fpsot.app.basedir", "."), "target", "cucumber",
                language + (Modes.remote() ? "-remote" : "") + ".json");
        return io.cucumber.core.cli.Main.run(new String[] { "--glue", "org.fpsot.psc.registry.app.steps", "--plugin",
                "json:" + report, "--plugin", "summary", "--plugin", "progress", "--tags", tags, "--fail-if-no-tests",
                "classpath:features/" + language }, Thread.currentThread().getContextClassLoader());
    }
}
