// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.rules.ProfileLoader;
import org.fpsot.psc.registry.rules.Validity;
import org.junit.jupiter.api.Test;

class DefaultRulesTest {

    private final RegisterDeclaration register = ProfileLoader.loadDefaults().register("pleasure-craft-licenses")
            .orElseThrow();
    private final ZoneId zone = ZoneId.of(register.timeZone());

    @Test
    void defaultTermRuleUsesTheTermOfTheProfile() {
        TermRule rule = new DefaultTermRule();
        assertEquals(new Validity(LocalDate.of(2031, 5, 20), LocalDate.of(2036, 5, 20)),
                rule.validity(Instant.parse("2031-05-20T16:00:00Z"), register.terms().get(0), zone));
    }

    @Test
    void defaultDeadlineRuleUsesTheDeadlineOfTheProfile() {
        DeadlineRule rule = new DefaultDeadlineRule();
        assertEquals(DeadlineStatus.MISSED, rule.status(Instant.parse("2031-06-20T16:00:00Z"),
                Instant.parse("2031-05-20T16:00:00Z"), register.deadlines().get(0), zone));
    }

    @Test
    void defaultEligibilityRuleAddsNoCondition() throws IOException {
        Filing transfer;
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("fixtures/pleasure-craft/filings/02-ownership-transfer.json")) {
            transfer = Canonical.mapper().readValue(in, Filing.class);
        }
        assertEquals(Optional.empty(), new DefaultEligibilityRule().refusal(transfer, register));
    }
}
