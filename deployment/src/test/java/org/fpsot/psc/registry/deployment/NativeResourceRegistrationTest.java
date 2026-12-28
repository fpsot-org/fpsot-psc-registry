// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.BuildContext;
import io.quarkus.builder.BuildStep;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourceBundleBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourcePatternsBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * The processor registers the resources that the capability reads at run time, so a native executable holds them
 * (CAP-604).
 */
class NativeResourceRegistrationTest {

    /** The system property that carries the include patterns from the build step to the test. */
    static final String PATTERNS = "fpsot.test.native-resource-patterns";

    /** The system property that carries the resource bundles from the build step to the test. */
    static final String BUNDLES = "fpsot.test.native-resource-bundles";

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .addBuildChainCustomizer(chain -> chain.addBuildStep(new BuildStep() {
                @Override
                public void execute(BuildContext context) {
                    List<String> patterns = new ArrayList<>();
                    for (NativeImageResourcePatternsBuildItem item : context
                            .consumeMulti(NativeImageResourcePatternsBuildItem.class)) {
                        patterns.addAll(item.getIncludePatterns());
                    }
                    List<String> bundles = new ArrayList<>();
                    for (NativeImageResourceBundleBuildItem item : context
                            .consumeMulti(NativeImageResourceBundleBuildItem.class)) {
                        bundles.add(item.getBundleName());
                    }
                    System.setProperty(PATTERNS, String.join("\n", patterns));
                    System.setProperty(BUNDLES, String.join("\n", bundles));
                    context.produce(new FeatureBuildItem("native-resource-probe"));
                }
            }).consumes(NativeImageResourcePatternsBuildItem.class).consumes(NativeImageResourceBundleBuildItem.class)
                    .produces(FeatureBuildItem.class).build());

    @Test
    void theProfilesPacksPartiesAndEventSchemasAreIncluded() {
        List<Pattern> patterns = System.getProperty(PATTERNS, "").lines().map(Pattern::compile).toList();
        for (String resource : List.of("fpsot/registry/profiles/core.yaml", "fpsot/registry/profiles/ca-qc.yaml",
                "fpsot/registry/packs/pleasure-craft.yaml", "fpsot/registry/parties.json",
                "org/fpsot/psc/registry/events/org.fpsot.registry.filing.recorded.schema.json",
                "org/fpsot/psc/registry/events/org.fpsot.registry.state.changed.schema.json")) {
            assertTrue(patterns.stream().anyMatch(p -> p.matcher(resource).matches()), resource);
        }
    }

    @Test
    void theMessagesOfTheProblemsAreABundle() {
        List<String> bundles = System.getProperty(BUNDLES, "").lines().toList();
        assertTrue(bundles.contains("org.fpsot.psc.registry.runtime.rest.messages"), String.join(",", bundles));
    }
}
