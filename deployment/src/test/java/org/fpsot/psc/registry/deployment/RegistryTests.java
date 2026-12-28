// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import java.util.Map;
import java.util.function.Consumer;

import jakarta.enterprise.inject.Instance;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.fpsot.psc.registry.api.DecisionRequest;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.DecisionService;
import org.jboss.shrinkwrap.api.spec.JavaArchive;

import io.quarkus.test.QuarkusExtensionTest;

/** The shared setup of the extension tests: the assembly keys and the archive of test beans. */
final class RegistryTests {

    /** The name of the readiness check of the capability. */
    static final String REGISTRY_CHECK = "fpsot-psc-registry";

    private RegistryTests() {
    }

    /**
     * Returns an extension test with the assembly keys and the given test beans.
     *
     * @param classes the test beans of the archive
     * @return the extension test
     */
    static QuarkusExtensionTest extension(Class<?>... classes) {
        return extension(jar -> jar.addClasses(classes));
    }

    /**
     * Returns an extension test with the assembly keys and an archive built by the caller.
     *
     * @param archive adds the test beans to the archive
     * @return the extension test
     */
    static QuarkusExtensionTest extension(Consumer<JavaArchive> archive) {
        return extension("registry-base.properties", archive);
    }

    /**
     * Returns an extension test of a remote-mode assembly, which configures no registry database at all.
     *
     * @param classes the test beans of the archive
     * @return the extension test
     */
    static QuarkusExtensionTest remoteExtension(Class<?>... classes) {
        return extension("registry-remote.properties", jar -> jar.addClasses(classes));
    }

    private static QuarkusExtensionTest extension(String configuration, Consumer<JavaArchive> archive) {
        return new QuarkusExtensionTest()
                .withApplicationRoot(jar -> {
                    jar.addClasses(RegistryTests.class, NamedDecisions.class, Throwables.class);
                    archive.accept(jar);
                })
                .withConfigurationResource(configuration);
    }

    /**
     * Asks a decision service for a decision and returns the record id, which names the bean that answered.
     *
     * @param decisions the decision service
     * @return the record id of the answer
     */
    static String whoDecides(DecisionService decisions) {
        DecisionRequest request = new DecisionRequest("renewal", "pleasure-craft-licenses", "EX-FILING-1", Map.of());
        return decisions.decide(request).recordId();
    }

    /**
     * Calls the readiness check of the capability among the given checks.
     *
     * @param checks the readiness checks of the application
     * @return the response of the check named {@code fpsot-psc-registry}
     */
    static HealthCheckResponse registryCheck(Instance<HealthCheck> checks) {
        return checks.stream().map(HealthCheck::call).filter(r -> REGISTRY_CHECK.equals(r.getName())).findFirst()
                .orElseThrow(() -> new AssertionError("no readiness check named " + REGISTRY_CHECK));
    }

    /**
     * Tells whether the readiness check of the capability is among the given checks.
     *
     * @param checks the readiness checks of the application
     * @return whether a check is named {@code fpsot-psc-registry}
     */
    static boolean hasRegistryCheck(Instance<HealthCheck> checks) {
        return checks.stream().map(HealthCheck::call).anyMatch(r -> REGISTRY_CHECK.equals(r.getName()));
    }

    /** A decision service whose answers carry its own name as the record id. */
    abstract static class NamedDecisions implements DecisionService {

        private final String name;

        NamedDecisions(String name) {
            this.name = name;
        }

        @Override
        public DecisionResult decide(DecisionRequest request) {
            return new DecisionResult.NotApplicable(name);
        }
    }
}
