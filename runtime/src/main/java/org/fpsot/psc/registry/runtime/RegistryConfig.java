// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import io.quarkus.runtime.annotations.ConfigPhase;
import io.quarkus.runtime.annotations.ConfigRoot;
import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

/**
 * The run-time settings of the registry capability, under the prefix {@code fpsot.registry} (CAP-407, COD-203).
 *
 * <p>
 * It is the only mapping on the prefix, so that an unknown key fails the startup. A build-time root on the same prefix
 * would make Quarkus ignore every unknown key under it. The one build-time key, {@code mode}, is therefore declared
 * here too.
 */
@ConfigMapping(prefix = "fpsot.registry")
@ConfigRoot(phase = ConfigPhase.RUN_TIME)
public interface RegistryConfig {

    /**
     * The mode of the filing service port: {@code embedded} or {@code remote} (CAP-501).
     *
     * <p>
     * The build reads it: {@code embedded} builds the local adapter, and {@code remote} leaves it out for the client
     * module. A value given at run time has no effect; it is mapped here so that the validation of the prefix accepts
     * the key.
     *
     * @return the mode that the build used, when the run time sees the same configuration
     */
    @WithDefault("embedded")
    String mode();

    /**
     * The location of the registry profiles.
     *
     * <p>
     * A {@code classpath:} prefix reads resources, and anything else reads a directory. The directory holds one YAML
     * file per profile, and the {@code core} profile is required.
     *
     * @return the location of the profiles
     */
    @WithDefault("classpath:fpsot/registry/profiles/")
    String profilesLocation();

    /**
     * The location of the domain packs.
     *
     * <p>
     * A {@code classpath:} prefix reads resources, and anything else reads a directory. A pack is read from the file
     * {@code <code>.yaml}.
     *
     * @return the location of the packs
     */
    @WithDefault("classpath:fpsot/registry/packs/")
    String packsLocation();

    /**
     * The codes of the registers that this application keeps.
     *
     * <p>
     * Each code must be declared by one of the profiles.
     *
     * @return the register codes
     */
    @WithDefault("pleasure-craft-licenses")
    List<String> registerCodes();

    /**
     * The file of the parties that the local party directory knows.
     *
     * <p>
     * A {@code classpath:} prefix reads a resource, and anything else reads a file. The default is the synthetic
     * party file of the fixtures.
     *
     * @return the party file
     */
    @WithDefault("classpath:fpsot/registry/parties.json")
    String partiesFile();

    /**
     * The directory where the events are exported as CloudEvents JSON files.
     *
     * <p>
     * When it is not set, the events stay in the outbox table.
     *
     * @return the export directory, if any
     */
    Optional<Path> eventsExportDir();

    /**
     * The clock of the register.
     *
     * <p>
     * The value {@code system} reads the system clock. The value {@code fixed} starts at {@code clock-fixed-at} and
     * moves only when a test sets it (TST-029). It is for test builds only: the deployment module fails the build
     * when {@code fixed} is set in the {@code prod} profile.
     *
     * @return the clock kind
     */
    @WithDefault("system")
    ClockKind clock();

    /**
     * The instant at which a fixed clock starts.
     *
     * <p>
     * It is read only when {@code clock} is {@code fixed}, and it is then required.
     *
     * @return the start instant, if any
     */
    Optional<Instant> clockFixedAt();

    /**
     * The base path of the REST resources of the capability.
     *
     * <p>
     * The CloudEvents source of each event is this path followed by {@code /v1/filings}.
     *
     * @return the base path
     */
    @WithDefault("/registry")
    String basePath();

    /**
     * The domain that names the shards of the transparency log.
     *
     * <p>
     * A shard is named {@code <domain>/<register>-<year>} under LOG-032.
     *
     * @return the log domain
     */
    @WithDefault("registry.example.org")
    String logDomain();

    /**
     * The settings of the local authorization engine.
     *
     * @return the authorization settings
     */
    Authorization authorization();

    /**
     * The settings of the local decision service.
     *
     * @return the decision settings
     */
    Decisions decisions();

    /** The kinds of clock. */
    enum ClockKind {
        /** The system clock. */
        SYSTEM,
        /** A clock that a test build sets. */
        FIXED
    }

    /** The settings of the local authorization engine, which denies by default. */
    interface Authorization {

        /**
         * The ids of the actors that may act on every filing.
         *
         * <p>
         * An actor with the role {@code registrar} may act too. The default list is empty.
         *
         * @return the allowed actor ids
         */
        Optional<List<String>> allowActors();
    }

    /** The settings of the local decision service. */
    interface Decisions {

        /**
         * The filing types whose eligibility the local decision service refuses.
         *
         * <p>
         * It serves tests of a refused decision; the default list is empty.
         *
         * @return the refused filing types
         */
        Optional<List<String>> refuseFilingTypes();
    }
}
