// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.constructors;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

import org.eclipse.microprofile.openapi.annotations.extensions.Extension;
import org.fpsot.psc.registry.api.FilingService;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/** The binding rules of the runtime module: transactions, injection, logging, schema and REST. */
class ArchitectureTest {

    private static final JavaClasses RUNTIME = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("org.fpsot.psc.registry.runtime");

    private static final DescribedPredicate<JavaField> RANDOM_GENERATOR = new DescribedPredicate<>(
            "hold a random generator") {
        @Override
        public boolean test(JavaField f) {
            return f.getRawType().isAssignableTo(java.util.Random.class);
        }
    };

    private static final DescribedPredicate<JavaClass> IMPLEMENTS_THE_PORT = new DescribedPredicate<>(
            "implement the port FilingService") {
        @Override
        public boolean test(JavaClass c) {
            return !c.isInterface() && c.isAssignableTo(FilingService.class);
        }
    };

    private static final DescribedPredicate<JavaClass> IMPLEMENTS_A_PROVIDER_TYPE = new DescribedPredicate<>(
            "implement a provider type of org.fpsot.psc.registry.api") {
        @Override
        public boolean test(JavaClass c) {
            return !c.isInterface() && !c.isAssignableTo(FilingService.class) && c.getAllRawInterfaces().stream()
                    .anyMatch(i -> i.getPackageName().equals("org.fpsot.psc.registry.api"));
        }
    };

    /** CAP-500: every public method of the port implementation opens its own transaction. */
    @Test
    void everyPublicMethodOfThePortImplementationRequiresANewTransaction() {
        classes().that(IMPLEMENTS_THE_PORT).should(new ArchCondition<JavaClass>(
                "carry @Transactional(REQUIRES_NEW) on every public method") {
            @Override
            public void check(JavaClass c, ConditionEvents events) {
                for (JavaMethod m : c.getMethods()) {
                    if (!m.getModifiers().contains(JavaModifier.PUBLIC) || m.getModifiers()
                            .contains(JavaModifier.STATIC) || m.getModifiers().contains(JavaModifier.SYNTHETIC)
                            || m.getModifiers().contains(JavaModifier.BRIDGE)) {
                        continue;
                    }
                    boolean ok = m.tryGetAnnotationOfType(Transactional.class)
                            .map(t -> t.value() == Transactional.TxType.REQUIRES_NEW).orElse(false);
                    if (!ok) {
                        events.add(SimpleConditionEvent.violated(m, m.getFullName()
                                + " lacks @Transactional(REQUIRES_NEW)"));
                    }
                }
            }
        }).check(RUNTIME);
    }

    /** CAP-207: a provider type joins the transaction of the port operation that calls it. */
    @Test
    void noProviderTypeDefaultOpensItsOwnTransaction() {
        classes().that(IMPLEMENTS_A_PROVIDER_TYPE).should(new ArchCondition<JavaClass>(
                "declare no @Transactional(REQUIRES_NEW)") {
            @Override
            public void check(JavaClass c, ConditionEvents events) {
                c.tryGetAnnotationOfType(Transactional.class).filter(t -> t.value() == Transactional.TxType.REQUIRES_NEW)
                        .ifPresent(t -> events.add(SimpleConditionEvent.violated(c, c.getName() + " opens its own")));
                for (JavaMethod m : c.getMethods()) {
                    m.tryGetAnnotationOfType(Transactional.class)
                            .filter(t -> t.value() == Transactional.TxType.REQUIRES_NEW)
                            .ifPresent(t -> events.add(SimpleConditionEvent.violated(m,
                                    m.getFullName() + " opens its own transaction")));
                }
            }
        }).check(RUNTIME);
        assertTrue(RUNTIME.get(StandInSealAndLog.class) != null);
    }

    /** COD-204: constructor injection only. */
    /**
     * Native: Quarkus initializes the classes of an application at build time, so a static random generator would sit
     * in the image heap with a seed fixed by the build. Only {@link SecureRandoms}, initialized at run time, holds one.
     */
    @Test
    void onlyTheRunTimeHolderKeepsAStaticRandomGenerator() {
        fields().that().areStatic().and(RANDOM_GENERATOR).should().beDeclaredIn(SecureRandoms.class)
                .allowEmptyShould(true).check(RUNTIME);
    }

    @Test
    void noFieldIsInjected() {
        noFields().should().beAnnotatedWith(Inject.class).check(RUNTIME);
    }

    /** COD-204: producer and observer methods are package-private. */
    @Test
    void producersAndObserversArePackagePrivate() {
        methods().that().areAnnotatedWith(Produces.class).should().notBePublic().andShould().notBeProtected()
                .andShould().notBePrivate().allowEmptyShould(true).check(RUNTIME);
        methods().that(new DescribedPredicate<JavaMethod>("observe an event") {
            @Override
            public boolean test(JavaMethod m) {
                return m.getParameters().stream().anyMatch(p -> p.isAnnotatedWith(Observes.class));
            }
        }).should().notBePublic().allowEmptyShould(true).check(RUNTIME);
    }

    /** COD-206: no programmatic lookup of the container. */
    @Test
    void noBeanLooksUpTheContainer() {
        noClasses().should().callMethod("jakarta.enterprise.inject.spi.CDI", "current").check(RUNTIME);
        noClasses().should().dependOnClassesThat().haveFullyQualifiedName("io.quarkus.arc.Arc").check(RUNTIME);
    }

    /** COD-213: an extension logs through the JBoss logger only. */
    @Test
    void loggingGoesThroughTheJbossLogger() {
        noClasses().should().dependOnClassesThat().haveFullyQualifiedName("io.quarkus.logging.Log").check(RUNTIME);
        noClasses().should().dependOnClassesThat().resideInAnyPackage("java.util.logging..", "org.slf4j..",
                "org.apache.logging..").check(RUNTIME);
    }

    /** CAP-401, CAP-402: every entity lives in the schema of the capability. */
    @Test
    void everyEntityLivesInTheRegistrySchema() {
        classes().that().areAnnotatedWith(Entity.class).should().resideInAPackage("..runtime.entity")
                .andShould(new ArchCondition<JavaClass>("map a table of the schema registry") {
                    @Override
                    public void check(JavaClass c, ConditionEvents events) {
                        if (!c.isAnnotatedWith(Table.class)
                                || !"registry".equals(c.getAnnotationOfType(Table.class).schema())) {
                            events.add(SimpleConditionEvent.violated(c, c.getName() + " is not in schema registry"));
                        }
                    }
                }).check(RUNTIME);
    }

    /** CAP-403, CAP-404: resources mount under /registry/v1, and every operation is in the OpenAPI profile. */
    @Test
    void everyResourceMountsUnderTheBasePathAndEveryOperationIsProfiled() {
        classes().that().areAnnotatedWith(Path.class).should(new ArchCondition<JavaClass>(
                "mount under /registry/v1") {
            @Override
            public void check(JavaClass c, ConditionEvents events) {
                if (!c.getAnnotationOfType(Path.class).value().startsWith("/registry/v1/")) {
                    events.add(SimpleConditionEvent.violated(c, c.getName() + " is outside /registry/v1"));
                }
            }
        }).check(RUNTIME);
        noClasses().should().beAssignableTo(jakarta.ws.rs.core.Application.class).check(RUNTIME);
        methods().that().areAnnotatedWith(GET.class).or().areAnnotatedWith(POST.class)
                .should(new ArchCondition<JavaMethod>("carry x-smallrye-profile-registry") {
                    @Override
                    public void check(JavaMethod m, ConditionEvents events) {
                        boolean ok = m.tryGetAnnotationOfType(Extension.class)
                                .map(e -> e.name().equals("x-smallrye-profile-registry")).orElse(false);
                        if (!ok) {
                            events.add(SimpleConditionEvent.violated(m, m.getFullName() + " is not profiled"));
                        }
                    }
                }).check(RUNTIME);
        noClasses().should().dependOnClassesThat().haveFullyQualifiedName("jakarta.ws.rs.DELETE").check(RUNTIME);
    }

    /**
     * CAP-405 and CAP-501: no bean receives the persistence unit or the datasource {@code registry} directly.
     *
     * <p>
     * Quarkus fails the startup when an inactive bean is injected directly, and a remote-mode assembly has no registry
     * database. The beans take an {@code Instance} and look it up on use.
     */
    @Test
    void noBeanReceivesThePersistenceUnitOrTheDatasourceDirectly() {
        constructors().should(new ArchCondition<JavaConstructor>("take no EntityManager or DataSource parameter") {
            @Override
            public void check(JavaConstructor c, ConditionEvents events) {
                for (JavaClass type : c.getRawParameterTypes()) {
                    if (type.isAssignableTo(jakarta.persistence.EntityManager.class)
                            || type.isAssignableTo(javax.sql.DataSource.class)) {
                        events.add(SimpleConditionEvent.violated(c, c.getFullName() + " takes " + type.getName()));
                    }
                }
            }
        }).check(RUNTIME);
    }

    /** The rules above see the classes of the module, not an empty import. */
    @Test
    void theImportHoldsTheRuntime() {
        assertTrue(RUNTIME.contain(LocalFilingService.class));
        assertTrue(RUNTIME.contain(org.fpsot.psc.registry.runtime.entity.FilingEntity.class));
    }
}
