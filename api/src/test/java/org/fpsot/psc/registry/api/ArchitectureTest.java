// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.fpsot.psc.registry.event.RegistryEvent;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Keeps the API a plain contract (CAP-102) and marks every operation of the filing service as idempotent or not
 * (CAP-503).
 */
class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(location -> !location.contains("-tests.jar"))
            .importPackages("org.fpsot.psc.registry.api", "org.fpsot.psc.registry.event",
                    "org.fpsot.psc.registry.model");

    @Test
    void apiUsesNoJakartaNoQuarkusAndNoJsonLibrary() {
        noClasses().that().resideInAnyPackage("org.fpsot.psc.registry.api..", "org.fpsot.psc.registry.event..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("jakarta..", "io.quarkus..", "com.fasterxml..", "org.yaml..")
                .check(CLASSES);
    }

    @Test
    void apiUsesOnlyTheModelOfTheCapability() {
        noClasses().that().resideInAnyPackage("org.fpsot.psc.registry.api..", "org.fpsot.psc.registry.event..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("..rules..", "..runtime..", "..client..", "..deployment..")
                .check(CLASSES);
    }

    @Test
    void everyRegistryEventLivesInTheEventPackage() {
        classes().that().implement(RegistryEvent.class).should().resideInAPackage("org.fpsot.psc.registry.event")
                .check(CLASSES);
    }

    @Test
    void everyFilingServiceMethodIsMarked() {
        methods().that().areDeclaredIn(FilingService.class)
                .should().beAnnotatedWith(Idempotent.class)
                .check(CLASSES);
    }
}
