// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.modules.syntax.ModuleRuleDefinition.modules;

import jakarta.transaction.Transactional;

import org.fpsot.psc.registry.api.FilingService;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * The rules of the whole assembly, over the classes of every module on its class path (report section 6, CAP-102,
 * CAP-500, COD-213).
 */
@AnalyzeClasses(packages = "org.fpsot.psc", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    /** The capabilities depend on each other without a cycle. */
    @ArchTest
    static final ArchRule capabilitiesHaveNoCycle = modules().definedByPackages("org.fpsot.psc.(*)..").should()
            .beFreeOfCycles();

    /** The client of remote mode never reaches into the runtime of embedded mode (CAP-501). */
    @ArchTest
    static final ArchRule theClientNeverUsesTheRuntime = noClasses().that()
            .resideInAPackage("org.fpsot.psc.registry.client..").should().dependOnClassesThat()
            .resideInAPackage("org.fpsot.psc.registry.runtime..");

    /** Another capability uses the port of the registry only, with the model types of its signatures (CAP-102). */
    @ArchTest
    static final ArchRule anotherCapabilityUsesTheApiOnly = noClasses().that()
            .resideInAPackage("org.fpsot.psc.notice..").should().dependOnClassesThat()
            .resideInAnyPackage("org.fpsot.psc.registry.runtime..", "org.fpsot.psc.registry.rules..",
                    "org.fpsot.psc.registry.client..", "org.fpsot.psc.registry.deployment..");

    /** The port implementation of the runtime opens a new transaction for each operation (CAP-500). */
    @ArchTest
    static final ArchRule thePortRunsInItsOwnTransaction = classes().that(new DescribedPredicate<JavaClass>(
            "implement FilingService in the runtime") {
        @Override
        public boolean test(JavaClass c) {
            return !c.isInterface() && c.isAssignableTo(FilingService.class)
                    && c.getPackageName().startsWith("org.fpsot.psc.registry.runtime");
        }
    }).should(new ArchCondition<JavaClass>("carry @Transactional(REQUIRES_NEW) on every public method") {
        @Override
        public void check(JavaClass c, ConditionEvents events) {
            for (JavaMethod m : c.getMethods()) {
                if (!m.getModifiers().contains(JavaModifier.PUBLIC) || m.getModifiers().contains(JavaModifier.STATIC)
                        || m.getModifiers().contains(JavaModifier.SYNTHETIC)
                        || m.getModifiers().contains(JavaModifier.BRIDGE)) {
                    continue;
                }
                boolean ok = m.tryGetAnnotationOfType(Transactional.class)
                        .map(t -> t.value() == Transactional.TxType.REQUIRES_NEW).orElse(false);
                if (!ok) {
                    events.add(SimpleConditionEvent.violated(m, m.getFullName() + " lacks REQUIRES_NEW"));
                }
            }
        }
    });

    /** The static logger of Quarkus serves the assembly only; a capability uses the JBoss logger (COD-213). */
    @ArchTest
    static final ArchRule theStaticLoggerServesTheAssemblyOnly = noClasses().that()
            .resideOutsideOfPackage("org.fpsot.psc.registry.app..").should().dependOnClassesThat()
            .haveFullyQualifiedName("io.quarkus.logging.Log");

    /** No class looks a bean up by hand (COD-206). */
    @ArchTest
    static final ArchRule noBeanLookUp = noClasses().should().callMethod("jakarta.enterprise.inject.spi.CDI", "current");

    /**
     * The fixtures of the assembly exist in a build of the test profile only (CAP-308): every resource of the fixture
     * package carries {@code @IfBuildProfile("test")}, so a prod build leaves out {@code /registry/test/*}.
     */
    @ArchTest
    static final ArchRule theFixturesNeedTheTestProfile = classes().that()
            .resideInAPackage("org.fpsot.psc.registry.app.fixture..").and().areAnnotatedWith(jakarta.ws.rs.Path.class)
            .should(new ArchCondition<JavaClass>("carry @IfBuildProfile(\"test\")") {
                @Override
                public void check(JavaClass c, ConditionEvents events) {
                    boolean ok = c.tryGetAnnotationOfType(io.quarkus.arc.profile.IfBuildProfile.class)
                            .map(a -> "test".equals(a.value())).orElse(false);
                    if (!ok) {
                        events.add(SimpleConditionEvent.violated(c, c.getName() + " is not limited to the test profile"));
                    }
                }
            });
}
