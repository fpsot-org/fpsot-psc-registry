// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.DecisionRequest;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.DecisionService;

/**
 * The default decision service: a stub that grants eligibility and finds nothing else to decide (REG-026).
 *
 * <p>
 * Each answer carries a new decision record id. The filing types of
 * {@code fpsot.registry.decisions.refuse-filing-types} are refused, for tests of a refused decision.
 */
@ApplicationScoped
@Typed(StubDecisionService.class)
public class StubDecisionService implements DecisionService {

    /** The decision type of eligibility. */
    public static final String ELIGIBILITY = "eligibility";

    /** The fact that names the filing type. */
    public static final String FILING_TYPE = "filingType";

    private final Set<String> refused;

    @Inject
    StubDecisionService(RegistryConfig config) {
        this(config.decisions().refuseFilingTypes().orElse(List.of()));
    }

    StubDecisionService(List<String> refuseFilingTypes) {
        this.refused = Set.copyOf(refuseFilingTypes);
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public DecisionResult decide(DecisionRequest request) {
        String id = UuidV7.next();
        if (!ELIGIBILITY.equals(request.decisionType())) {
            return new DecisionResult.NotApplicable(id);
        }
        Object type = request.facts().get(FILING_TYPE);
        return new DecisionResult.Decided(id, refused.contains(type) ? "refused" : "granted");
    }
}
