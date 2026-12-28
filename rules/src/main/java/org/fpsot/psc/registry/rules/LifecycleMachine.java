// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.EntitlementClassDeclaration;
import org.fpsot.psc.registry.model.LifecycleTransition;

/**
 * Runs the lifecycle of the entitlement classes of a domain pack, which the pack holds as data (REG-045).
 */
public final class LifecycleMachine {

    private final List<EntitlementClassDeclaration> classes;

    /**
     * Creates the machine of a pack.
     *
     * @param pack the domain pack
     */
    public LifecycleMachine(DomainPack pack) {
        this.classes = Objects.requireNonNull(pack, "pack").entitlementClasses();
    }

    /**
     * Returns the state that a filing type leads to.
     *
     * @param entitlementClass the code of the entitlement class
     * @param state the current state of the entitlement
     * @param filingType the code of the filing type
     * @return the next state, or empty when no transition of the pack names that filing type from that state
     */
    public Optional<String> next(String entitlementClass, String state, String filingType) {
        return find(entitlementClass, state, t -> Objects.equals(t.filingType(), filingType));
    }

    /**
     * Returns the state that a scheduled event leads to.
     *
     * @param entitlementClass the code of the entitlement class
     * @param state the current state of the entitlement
     * @param event the scheduled event, such as {@code validity-ended}
     * @return the next state, or empty when no transition of the pack names that event from that state
     */
    public Optional<String> onScheduledEvent(String entitlementClass, String state, String event) {
        return find(entitlementClass, state, t -> Objects.equals(t.scheduledEvent(), event));
    }

    private Optional<String> find(String entitlementClass, String state,
            Predicate<LifecycleTransition> cause) {
        return classes.stream().filter(c -> c.code().equals(entitlementClass))
                .flatMap(c -> c.transitions().stream())
                .filter(t -> t.from().equals(state) && cause.test(t))
                .map(LifecycleTransition::to).findFirst();
    }
}
