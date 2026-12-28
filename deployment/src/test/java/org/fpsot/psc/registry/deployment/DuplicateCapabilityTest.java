// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.builder.BuildContext;
import io.quarkus.builder.BuildStep;
import io.quarkus.deployment.builditem.CapabilityBuildItem;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * CAP-105, demonstration 1 (negative): a second provider of {@code org.fpsot.psc.registry} fails the build.
 *
 * <p>
 * The runtime jar declares the name in its extension descriptor. The second provider is a build step that the test
 * adds to the build chain, as a second extension would. A jar with only a descriptor, added as an additional
 * dependency of the test, is not read as an extension by the test bootstrap.
 */
class DuplicateCapabilityTest {

    /** The name of the second provider in the failure report. */
    static final String SECOND_PROVIDER = "org.example:duplicate-registry";

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .addBuildChainCustomizer(chain -> chain.addBuildStep(new BuildStep() {
                @Override
                public void execute(BuildContext context) {
                    context.produce(new CapabilityBuildItem("org.fpsot.psc.registry", SECOND_PROVIDER));
                }
            }).produces(CapabilityBuildItem.class).build())
            .assertException(t -> {
                Throwable state = Throwables.find(t, IllegalStateException.class);
                assertInstanceOf(IllegalStateException.class, state, () -> Throwables.describe(t));
                Throwable capabilities = Throwables.withMessage(t,
                        "Please make sure there is only one provider of the following capabilities:");
                assertTrue(capabilities != null
                        && capabilities.getMessage().contains("capability org.fpsot.psc.registry is provided by:")
                        && capabilities.getMessage().contains(SECOND_PROVIDER),
                        () -> Throwables.describe(t));
                Throwables.record("duplicate-capability", t);
            });

    @Test
    void neverRuns() {
        fail("the build must fail before this test runs");
    }
}
