// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.BuildContext;
import io.quarkus.builder.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.RuntimeInitializedClassBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * The processor initializes the holder of the secure random generator at run time, so a native executable seeds it
 * at startup rather than at build time.
 */
class RunTimeInitializationTest {

    /** The system property that carries the class names from the build step to the test. */
    static final String PROPERTY = "fpsot.test.runtime-initialized-classes";

    /** The holder of the random generator of the runtime module. */
    static final String HOLDER = "org.fpsot.psc.registry.runtime.SecureRandoms";

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .addBuildChainCustomizer(chain -> chain.addBuildStep(new BuildStep() {
                @Override
                public void execute(BuildContext context) {
                    Set<String> names = new TreeSet<>();
                    for (RuntimeInitializedClassBuildItem item : context
                            .consumeMulti(RuntimeInitializedClassBuildItem.class)) {
                        names.add(item.getClassName());
                    }
                    System.setProperty(PROPERTY, String.join(",", names));
                    context.produce(new FeatureBuildItem("runtime-initialization-probe"));
                }
            }).consumes(RuntimeInitializedClassBuildItem.class).produces(FeatureBuildItem.class).build());

    @Test
    void theHolderOfTheRandomGeneratorIsInitializedAtRunTime() {
        List<String> names = List.of(System.getProperty(PROPERTY, "").split(","));
        assertTrue(names.contains(HOLDER), String.join(",", names));
    }

    @Test
    void theHolderExists() {
        assertDoesNotThrow(() -> Class.forName(HOLDER, false, getClass().getClassLoader()));
    }
}
