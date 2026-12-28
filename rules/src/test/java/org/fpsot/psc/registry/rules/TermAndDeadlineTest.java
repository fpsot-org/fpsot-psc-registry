// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;

import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.EntitlementTerm;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.junit.jupiter.api.Test;

class TermAndDeadlineTest {

    private final RegisterDeclaration register = TestResources.pleasureCraft();
    private final ZoneId zone = ZoneId.of(register.timeZone());

    private EntitlementTerm term() {
        return register.terms().stream()
                .filter(t -> t.entitlementClass().equals("pleasure-craft-license")
                        && t.startsWith().contains("license-issue"))
                .findFirst().orElseThrow();
    }

    private Deadline deadline(String filingType) {
        return register.deadlines().stream().filter(d -> d.filingType().equals(filingType)).findFirst().orElseThrow();
    }

    @Test
    void licenseIssueRunsFiveYearsUnderCaFederal() {
        EntitlementTerm term = term();
        assertEquals(Period.ofYears(5), term.term());
        Validity v = TermCalculator.validity(LocalDate.of(2031, 5, 20), term, zone);
        assertEquals(new Validity(LocalDate.of(2031, 5, 20), LocalDate.of(2036, 5, 20)), v);
    }

    @Test
    void effectiveInstantCountsInTheZoneOfTheRegister() {
        // 2031-05-21T02:00Z is still 2031-05-20 in Toronto.
        Validity v = TermCalculator.validity(Instant.parse("2031-05-21T02:00:00Z"), term(), zone);
        assertEquals(LocalDate.of(2031, 5, 20), v.from());
        assertEquals(LocalDate.of(2036, 5, 20), v.to());
    }

    @Test
    void leapDayStartClampsToTheEndOfFebruary() {
        Validity five = TermCalculator.validity(LocalDate.of(2028, 2, 29), term(), zone);
        assertEquals(LocalDate.of(2033, 2, 28), five.to());
        EntitlementTerm oneYear = new EntitlementTerm("pleasure-craft-license", term().startsWith(), term().countFrom(),
                Period.ofYears(1), term().validity(), term().sourceId());
        assertEquals(LocalDate.of(2029, 2, 28), TermCalculator.validity(LocalDate.of(2028, 2, 29), oneYear, zone).to());
    }

    @Test
    void termInForceFollowsItsValidity() {
        assertTrue(TermCalculator.inForce(term().validity(), LocalDate.of(2025, 12, 31)));
        assertFalse(TermCalculator.inForce(term().validity(), LocalDate.of(2025, 12, 30)));
    }

    @Test
    void transferFiled31DaysAfterTheEventIsMissedButNotBarred() {
        Deadline d = deadline("ownership-transfer");
        assertFalse(d.lateFilingBarred());
        Instant event = Instant.parse("2031-05-20T16:00:00Z");
        Instant submitted = Instant.parse("2031-06-20T16:00:00Z");
        assertEquals(DeadlineStatus.MISSED, DeadlineCalculator.status(submitted, event, d, zone));
        assertFalse(DeadlineCalculator.mayReject(submitted, event, d, zone));
    }

    @Test
    void transferFiledOnThe30thDayMeetsTheDeadline() {
        Deadline d = deadline("ownership-transfer");
        Instant event = Instant.parse("2031-05-20T16:00:00Z");
        // 2031-06-20T03:00Z is 2031-06-19 in Toronto, day 30.
        assertEquals(DeadlineStatus.MET,
                DeadlineCalculator.status(Instant.parse("2031-06-20T03:00:00Z"), event, d, zone));
        assertEquals(DeadlineStatus.MISSED,
                DeadlineCalculator.status(Instant.parse("2031-06-20T03:00:00Z"), event, d, ZoneId.of("UTC")));
    }

    @Test
    void aBarringDeadlineMayRejectOnlyALateFiling() {
        Deadline open = deadline("ownership-transfer");
        Deadline barred = new Deadline(open.filingType(), open.within(), open.countFrom(), open.validity(), true,
                open.sourceId());
        Instant event = Instant.parse("2031-05-20T16:00:00Z");
        assertTrue(DeadlineCalculator.mayReject(Instant.parse("2031-06-20T16:00:00Z"), event, barred, zone));
        assertFalse(DeadlineCalculator.mayReject(Instant.parse("2031-06-01T16:00:00Z"), event, barred, zone));
    }

    @Test
    void fixtureTransferMetItsDeadline() {
        // Filing 02: sale on 2026-06-10, submitted on 2026-06-25.
        assertEquals(DeadlineStatus.MET, DeadlineCalculator.status(Instant.parse("2026-06-25T15:00:00Z"),
                Instant.parse("2026-06-10T16:00:00Z"), deadline("ownership-transfer"), zone));
    }
}
