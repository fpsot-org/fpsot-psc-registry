// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/** The binding rules of the client module: dependencies, injection and logging. */
class ArchitectureTest {

    private static final JavaClasses CLIENT = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("org.fpsot.psc.registry.client");

    /** CAP-502: the client speaks the API and the model only, never the server side or the rules. */
    @Test
    void theClientUsesNoServerSideAndNoRules() {
        noClasses().should().dependOnClassesThat()
                .resideInAnyPackage("..registry.runtime..", "..registry.deployment..", "..registry.rules..")
                .check(CLIENT);
    }

    /** COD-204: constructor injection only, and producers stay package-private. */
    @Test
    void noFieldIsInjectedAndProducersArePackagePrivate() {
        noFields().should().beAnnotatedWith(Inject.class).check(CLIENT);
        methods().that().areAnnotatedWith(Produces.class).should().notBePublic().andShould().notBeProtected()
                .andShould().notBePrivate().check(CLIENT);
    }

    /** COD-206: no programmatic lookup of the container. */
    @Test
    void noBeanLooksUpTheContainer() {
        noClasses().should().callMethod("jakarta.enterprise.inject.spi.CDI", "current").check(CLIENT);
        noClasses().should().dependOnClassesThat().haveFullyQualifiedName("io.quarkus.arc.Arc").check(CLIENT);
    }

    /** COD-213: a library logs through the JBoss logger only. */
    @Test
    void loggingGoesThroughTheJbossLogger() {
        noClasses().should().dependOnClassesThat().haveFullyQualifiedName("io.quarkus.logging.Log").check(CLIENT);
        noClasses().should().dependOnClassesThat()
                .resideInAnyPackage("java.util.logging..", "org.slf4j..", "org.apache.logging..").check(CLIENT);
    }
}
