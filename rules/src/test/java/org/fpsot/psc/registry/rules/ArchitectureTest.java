// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Keeps the rules and the model plain Java (CAP-102).
 */
class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            // The fixtures come from the test jar of the model module, whose test classes are not under rule.
            .withImportOption(location -> !location.contains("-tests.jar"))
            .importPackages("org.fpsot.psc.registry.rules", "org.fpsot.psc.registry.model");

    @Test
    void rulesAndModelUseNoJakartaAndNoQuarkus() {
        noClasses().that().resideInAnyPackage("org.fpsot.psc.registry.rules..", "org.fpsot.psc.registry.model..")
                .should().dependOnClassesThat().resideInAnyPackage("jakarta..", "io.quarkus..")
                .check(CLASSES);
    }

    @Test
    void rulesUseNoOtherModuleOfTheCapability() {
        noClasses().that().resideInAPackage("org.fpsot.psc.registry.rules..")
                .should().dependOnClassesThat().resideInAnyPackage("..runtime..", "..client..", "..deployment..")
                .check(CLASSES);
    }

    @Test
    void jsonAndYamlLibrariesStayBehindThreeClasses() {
        noClasses().that().resideInAPackage("org.fpsot.psc.registry.rules..")
                .and().haveNameNotMatching("org\\.fpsot\\.psc\\.registry\\.rules\\.(Canonical|ModelModule|Yaml)(\\$.*)?")
                .should().dependOnClassesThat().resideInAnyPackage("com.fasterxml..", "org.yaml..")
                .check(CLASSES);
    }

    @Test
    void modelUsesNoLibrary() {
        noClasses().that().resideInAPackage("org.fpsot.psc.registry.model..")
                .should().dependOnClassesThat().resideInAnyPackage("com.fasterxml..", "org.yaml..",
                        "org.fpsot.psc.registry.rules..")
                .check(CLASSES);
    }
}
