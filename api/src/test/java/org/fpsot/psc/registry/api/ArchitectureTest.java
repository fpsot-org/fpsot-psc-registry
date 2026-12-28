// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Keeps the API a plain contract (CAP-102) and marks every write of a port as idempotent or not (CAP-503).
 */
class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .withImportOption(location -> !location.contains("-tests.jar"))
            .importPackages("org.fpsot.psc.registry.api", "org.fpsot.psc.registry.event",
                    "org.fpsot.psc.registry.model");

    private static final DescribedPredicate<JavaMethod> RETURNS_A_RESULT = DescribedPredicate.describe(
            "return a *Result", method -> method.getRawReturnType().getSimpleName().endsWith("Result"));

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
    void eventsLiveInTheEventPackage() {
        classes().that().haveSimpleNameEndingWith("Event").should().resideInAPackage("org.fpsot.psc.registry.event")
                .check(CLASSES);
    }

    @Test
    void everyFilingServiceMethodThatReturnsAResultIsMarked() {
        methods().that().areDeclaredIn(FilingService.class).and(RETURNS_A_RESULT)
                .should().beAnnotatedWith(Idempotent.class)
                .check(CLASSES);
    }

    @Test
    void theReadsOfTheFilingServiceAreNotMarked() {
        noMethods().that().areDeclaredIn(FilingService.class).and(DescribedPredicate.not(RETURNS_A_RESULT))
                .should().beAnnotatedWith(Idempotent.class)
                .check(CLASSES);
    }

    @Test
    void everyPortWriteIsMarked() {
        methods().that().areDeclaredInClassesThat().areInterfaces()
                .and().areDeclaredInClassesThat().resideInAPackage("org.fpsot.psc.registry.api")
                .and().arePublic().and().areNotStatic()
                .and(DescribedPredicate.describe("return void, a *Result or a Seal",
                        (JavaMethod method) -> RETURNS_A_RESULT.test(method)
                                || method.getRawReturnType().getName().equals("void")
                                || method.getRawReturnType().isEquivalentTo(Seal.class)))
                .should().beAnnotatedWith(Idempotent.class)
                .check(CLASSES);
    }
}
