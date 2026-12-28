// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.DecisionRequest;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.Resource;
import org.junit.jupiter.api.Test;

import io.quarkus.test.component.QuarkusComponentTest;
import io.quarkus.test.component.TestConfigProperty;

/** The local adapters in the component container, configured by the {@code fpsot.registry} mapping. */
@QuarkusComponentTest
@TestConfigProperty(key = "fpsot.registry.authorization.allow-actors", value = "acct-clerk")
@TestConfigProperty(key = "fpsot.registry.decisions.refuse-filing-types", value = "license-renewal")
class LocalAdaptersComponentTest {

    @Inject
    DenyByDefaultAuthorization authorization;

    @Inject
    StubDecisionService decisions;

    @Test
    void theAuthorizationDeniesByDefault() {
        Resource filing = new Resource("filing", "019a1b2c-3d4e-7f05-8a05-000000000501", "pleasure-craft-licenses");

        assertTrue(authorization.allow(new Actor("acct-clerk", Set.of()), "complete", filing));
        assertTrue(authorization.allow(new Actor("acct-x", Set.of("registrar")), "complete", filing));
        assertFalse(authorization.allow(new Actor("acct-x", Set.of()), "complete", filing));
        // REG-012: a view above the public one needs the registrar role or the allow-list.
        Resource agency = new Resource("view", "agency", "pleasure-craft-licenses");
        assertFalse(authorization.allow(new Actor("EX-clerk", Set.of("clerk")), "view", agency));
        assertTrue(authorization.allow(new Actor("EX-registrar", Set.of("registrar")), "view", agency));
        assertTrue(authorization.allow(new Actor("EX-clerk", Set.of("clerk")), "view",
                new Resource("view", "public", "pleasure-craft-licenses")));
    }

    @Test
    void theStubDecidesEligibilityAndRefusesTheConfiguredTypes() {
        DecisionResult granted = decisions.decide(new DecisionRequest("eligibility", "pleasure-craft-licenses",
                "019a1b2c-3d4e-7f05-8a05-000000000501", Map.of("filingType", "license-issue")));
        DecisionResult refused = decisions.decide(new DecisionRequest("eligibility", "pleasure-craft-licenses",
                "019a1b2c-3d4e-7f05-8a05-000000000501", Map.of("filingType", "license-renewal")));
        DecisionResult other = decisions.decide(new DecisionRequest("fee", "pleasure-craft-licenses",
                "019a1b2c-3d4e-7f05-8a05-000000000501", Map.of()));

        assertEquals("granted", assertInstanceOf(DecisionResult.Decided.class, granted).outcome());
        assertEquals("refused", assertInstanceOf(DecisionResult.Decided.class, refused).outcome());
        assertInstanceOf(DecisionResult.NotApplicable.class, other);
        assertEquals('7', granted.recordId().charAt(14));
    }
}
