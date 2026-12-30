// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.BuildContext;
import io.quarkus.builder.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ReflectiveClassBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * The processor indexes the plain modules and registers their records and enums for reflection, for a native build.
 */
class ReflectionRegistrationTest {

    /**
     * The system property that carries the registered class names from the build step to the test, which run in two
     * class loaders.
     */
    static final String PROPERTY = "fpsot.test.reflective-classes";

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .addBuildChainCustomizer(chain -> chain.addBuildStep(new BuildStep() {
                @Override
                public void execute(BuildContext context) {
                    Set<String> names = new TreeSet<>();
                    for (ReflectiveClassBuildItem item : context.consumeMulti(ReflectiveClassBuildItem.class)) {
                        names.addAll(item.getClassNames());
                    }
                    System.setProperty(PROPERTY, String.join(",", names));
                    context.produce(new FeatureBuildItem("reflection-probe"));
                }
            }).consumes(ReflectiveClassBuildItem.class).produces(FeatureBuildItem.class).build());

    @Test
    void theRecordsAndEnumsOfTheModelTheApiAndTheEventsAreRegistered() {
        Set<String> registered = Set.of(System.getProperty(PROPERTY, "").split(","));
        for (String name : List.of("org.fpsot.psc.registry.model.ChainEntry",
                "org.fpsot.psc.registry.api.FilingRequest",
                "org.fpsot.psc.registry.api.DecisionResult$Decided",
                "org.fpsot.psc.registry.api.RefusalReason")) {
            assertTrue(registered.contains(name), name);
        }
        assertTrue(registered.stream().anyMatch(n -> n.startsWith("org.fpsot.psc.registry.event.")),
                "an event payload");
    }
}
