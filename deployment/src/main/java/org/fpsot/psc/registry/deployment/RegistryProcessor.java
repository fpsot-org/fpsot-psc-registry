// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import jakarta.enterprise.inject.UnsatisfiedResolutionException;

import org.eclipse.microprofile.config.ConfigProvider;
import org.fpsot.psc.registry.api.AuthorizationEngine;
import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.DecisionService;
import org.fpsot.psc.registry.api.EventPublisher;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.PartyDirectory;
import org.fpsot.psc.registry.api.SealAndLog;
import org.fpsot.psc.registry.runtime.RegistryRecorder;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;

import io.quarkus.arc.deployment.BeanDiscoveryFinishedBuildItem;
import io.quarkus.arc.deployment.UnremovableBeanBuildItem;
import io.quarkus.arc.deployment.ValidationPhaseBuildItem;
import io.quarkus.arc.deployment.ValidationPhaseBuildItem.ValidationErrorBuildItem;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.ExecutionTime;
import io.quarkus.deployment.annotations.Record;
import io.quarkus.deployment.builditem.CombinedIndexBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.IndexDependencyBuildItem;
import io.quarkus.deployment.builditem.LaunchModeBuildItem;
import io.quarkus.deployment.builditem.RunTimeConfigurationDefaultBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourceBundleBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourcePatternsBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ReflectiveClassBuildItem;
import io.quarkus.deployment.builditem.nativeimage.RuntimeInitializedClassBuildItem;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.configuration.ConfigurationException;

/**
 * The build steps of the registry capability.
 *
 * <p>
 * They name the feature, index the plain modules, register the serialized types and resources for a native build, keep
 * the port defaults, and fail the build when the port has no provider or when a production build uses a fixed clock.
 */
public class RegistryProcessor {

    /** The feature name of the capability (CAP-105); the capability name is in the extension descriptor. */
    static final String FEATURE = "fpsot-psc-registry";

    /** The message of the build failure when no bean provides the filing service port (CAP-203). */
    static final String NO_FILING_SERVICE = "fpsot-psc-registry: no FilingService provider; "
            + "set fpsot.registry.mode to embedded or remote, or add fpsot-psc-registry-client";

    /** The message of the build failure when a production build sets a fixed clock (TST-029). */
    static final String FIXED_CLOCK_IN_PROD = "fpsot.registry.clock=fixed is allowed in test and dev builds only";

    /** The build-time key of the mode (CAP-501). */
    static final String MODE_KEY = "fpsot.registry.mode";

    /** The mode in which the port runs in this process, the default. */
    static final String EMBEDDED = "embedded";

    /** The mode in which the client module calls a registry in another process. */
    static final String REMOTE = "remote";

    /** The run-time key of the clock, read at build time for the production guard only. */
    static final String CLOCK_KEY = "fpsot.registry.clock";

    /** The run-time keys that remote mode defaults to {@code false}. */
    static final List<String> REMOTE_INACTIVE_KEYS = List.of("quarkus.datasource.registry.active",
            "quarkus.hibernate-orm.registry.active", "quarkus.flyway.registry.active");

    private static final String GROUP_ID = "org.fpsot.psc.registry";

    private static final List<String> PLAIN_MODULES = List.of("fpsot-psc-registry-model",
            "fpsot-psc-registry-rules", "fpsot-psc-registry-api");

    /** The packages whose records and enums are serialized or read reflectively. */
    private static final Set<String> SERIALIZED_PACKAGES = Set.of("org.fpsot.psc.registry.model",
            "org.fpsot.psc.registry.api", "org.fpsot.psc.registry.event");

    /** The holder of the random generator of the runtime module, a package-private class. */
    static final String SECURE_RANDOMS = "org.fpsot.psc.registry.runtime.SecureRandoms";

    private static final DotName FILING_SERVICE = DotName.createSimple(FilingService.class);

    /** Creates the processor; Quarkus calls it when it loads the build steps. */
    public RegistryProcessor() {
    }

    /**
     * Records the startup check of remote mode: without the address of the registry, the assembly fails to start
     * (CAP-203).
     *
     * @param recorder the recorder of the runtime module
     */
    @BuildStep
    @Record(ExecutionTime.RUNTIME_INIT)
    void checkRemoteClient(RegistryRecorder recorder) {
        if (REMOTE.equals(mode())) {
            recorder.checkRemoteClient();
        }
    }

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    @BuildStep
    void indexPlainModules(BuildProducer<IndexDependencyBuildItem> index) {
        for (String artifactId : PLAIN_MODULES) {
            index.produce(new IndexDependencyBuildItem(GROUP_ID, artifactId));
        }
    }

    @BuildStep
    void registerForReflection(CombinedIndexBuildItem combined, BuildProducer<ReflectiveClassBuildItem> reflective) {
        String[] names = combined.getIndex().getKnownClasses().stream()
                .filter(c -> c.isRecord() || c.isEnum())
                .filter(c -> SERIALIZED_PACKAGES.contains(c.name().packagePrefix()))
                .map(ClassInfo::name)
                .map(DotName::toString)
                .sorted()
                .toArray(String[]::new);
        if (names.length > 0) {
            reflective.produce(ReflectiveClassBuildItem.builder(names).methods().fields().build());
        }
    }

    /**
     * Fails the build when the mode is unknown or when no bean provides the filing service port, then keeps the port
     * and its provider types.
     *
     * <p>
     * The check runs after bean discovery and before ArC validates the injection points: the REST resources of the
     * runtime module inject the port, so ArC would otherwise fail first with one generic "Unsatisfied dependency" per
     * resource. A {@code ValidationErrorBuildItem} comes too late for that reason. The kept item makes ArC wait for this
     * step.
     *
     * <p>
     * The mode is read from the build-time view of the configuration, as {@code @IfBuildProperty} reads it. There is
     * no build-time root on {@code fpsot.registry}: such a root would make Quarkus ignore every unknown key under the
     * prefix at run time, and CAP-407 wants a typo to fail the startup. The run-time mapping of the runtime module
     * declares the key, so that its validation accepts it.
     *
     * @param discovery the beans found
     * @return the port and provider types that unused-bean removal keeps
     */
    @BuildStep
    UnremovableBeanBuildItem checkPortProvider(BeanDiscoveryFinishedBuildItem discovery) {
        String mode = mode();
        if (!EMBEDDED.equals(mode) && !REMOTE.equals(mode)) {
            throw new ConfigurationException("fpsot.registry.mode must be embedded or remote, not " + mode,
                    Set.of(MODE_KEY));
        }
        if (discovery.beanStream().withBeanType(FILING_SERVICE).isEmpty()) {
            throw new UnsatisfiedResolutionException(NO_FILING_SERVICE);
        }
        return UnremovableBeanBuildItem.beanTypes(FilingService.class, PartyDirectory.class, DecisionService.class,
                SealAndLog.class, AuthorizationEngine.class, EventPublisher.class, Clock.class);
    }

    @BuildStep
    void nativeResources(BuildProducer<NativeImageResourcePatternsBuildItem> patterns,
            BuildProducer<NativeImageResourceBundleBuildItem> bundles) {
        patterns.produce(NativeImageResourcePatternsBuildItem.builder()
                .includeGlobs("fpsot/registry/profiles/*.yaml", "fpsot/registry/packs/*.yaml",
                        "fpsot/registry/parties.json", "org/fpsot/psc/registry/events/*.schema.json")
                .build());
        bundles.produce(new NativeImageResourceBundleBuildItem("org.fpsot.psc.registry.runtime.rest.messages"));
    }

    /**
     * Initializes the holder of the secure random generator at run time.
     *
     * <p>
     * Quarkus initializes the classes of an application at build time, and native-image refuses a generator seeded
     * by the build in the image heap. The holder is the only class of the runtime module that keeps one.
     *
     * @return the class to initialize when the executable starts
     */
    @BuildStep
    RuntimeInitializedClassBuildItem initializeTheRandomGeneratorAtRunTime() {
        return new RuntimeInitializedClassBuildItem(SECURE_RANDOMS);
    }

    /**
     * In remote mode, defaults the run-time keys that deactivate the registry datasource, persistence unit and Flyway.
     *
     * <p>
     * Remote mode holds no server side and no registry database (CAP-507), so an assembly need not set these keys.
     * They are defaults: the configuration of the assembly still wins.
     *
     * @param defaults the run-time defaults
     */
    @BuildStep
    void deactivateTheDatabaseInRemoteMode(BuildProducer<RunTimeConfigurationDefaultBuildItem> defaults) {
        if (REMOTE.equals(mode())) {
            for (String key : REMOTE_INACTIVE_KEYS) {
                defaults.produce(new RunTimeConfigurationDefaultBuildItem(key, "false"));
            }
        }
    }

    /**
     * Fails a production build that sets a fixed clock.
     *
     * <p>
     * The key is a run-time key of the runtime module, so it is read from the build-time view of the configuration
     * rather than from a build-time root. A value given only at run time, such as an environment variable of the
     * production host, escapes this check.
     *
     * @param phase the validation phase of ArC
     * @param launchMode the launch mode of the build
     * @param errors the validation errors
     */
    @BuildStep
    void guardFixedClock(ValidationPhaseBuildItem phase, LaunchModeBuildItem launchMode,
            BuildProducer<ValidationErrorBuildItem> errors) {
        Optional<String> clock = ConfigProvider.getConfig().getOptionalValue(CLOCK_KEY, String.class);
        if (fixedClockInProduction(clock, launchMode.getLaunchMode())) {
            errors.produce(new ValidationErrorBuildItem(
                    new ConfigurationException(FIXED_CLOCK_IN_PROD, Set.of(CLOCK_KEY))));
        }
    }

    private static String mode() {
        return ConfigProvider.getConfig().getOptionalValue(MODE_KEY, String.class).orElse(EMBEDDED);
    }

    /**
     * Tells whether a build sets a fixed clock for production.
     *
     * @param clock the value of {@code fpsot.registry.clock} that the build sees
     * @param launchMode the launch mode of the build
     * @return whether the build must fail
     */
    static boolean fixedClockInProduction(Optional<String> clock, LaunchMode launchMode) {
        return launchMode == LaunchMode.NORMAL
                && clock.map(c -> c.trim().toLowerCase(Locale.ROOT)).filter("fixed"::equals).isPresent();
    }
}
