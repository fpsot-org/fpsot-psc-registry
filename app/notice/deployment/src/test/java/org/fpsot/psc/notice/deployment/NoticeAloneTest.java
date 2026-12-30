// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.deployment;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.api.SearchRequest;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.model.AuthorityKind;
import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingAuthority;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.model.Tombstone;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * The notice capability boots alone, with no registry runtime or client on the class path: it needs the filing service
 * port of {@code -api} only (CAP-102). A fake port answers two chain entries, one completed in the period.
 */
class NoticeAloneTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = new QuarkusExtensionTest()
            .withApplicationRoot(jar -> jar.addClass(FakeFilingService.class))
            .withConfigurationResource("notice-alone.properties");

    @Test
    void theRegistryIsAbsent() {
        assertFalse(present("org.fpsot.psc.registry.runtime.LocalFilingService"));
        assertFalse(present("org.fpsot.psc.registry.client.RemoteFilingService"));
    }

    @Test
    void anUnauthenticatedCallIsUnauthorized() {
        given().auth().none().get("/notice/v1/periods").then().statusCode(401);
    }

    @Test
    void aPeriodCountsTheFilingsCompletedInIt() {
        // M8: the rejected and the withdrawn filing of June have a sequence but are not completed.
        clerk().contentType("application/json").body("{\"from\":\"2026-06-01T00:00:00Z\",\"to\":\"2026-07-01T00:00:00Z\"}")
                .post("/notice/v1/periods").then().statusCode(201).body("filingCount", equalTo(1));
        clerk().get("/notice/v1/periods").then().statusCode(200).body("filingCount", hasItem(1));
        given().get("/q/health/ready").then().statusCode(200).body("checks.name", hasItem("fpsot-psc-notice"));
    }

    @Test
    void aBadPeriodIsABadRequest() {
        clerk().contentType("application/json").body("{\"from\":\"2026-07-01T00:00:00Z\",\"to\":\"2026-06-01T00:00:00Z\"}")
                .post("/notice/v1/periods").then().statusCode(400).contentType("application/problem+json");
    }

    private static io.restassured.specification.RequestSpecification clerk() {
        return given().auth().preemptive().basic("EX-clerk", "EX-clerk-synthetic-password");
    }

    private static boolean present(String name) {
        try {
            Class.forName(name, false, Thread.currentThread().getContextClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * A filing service with four filings: one destroyed and completed in May 2026, one destroyed and completed in June,
     * and one rejected and one withdrawn in June.
     */
    @ApplicationScoped
    public static class FakeFilingService implements FilingService {

        private static final String IN = "019a1b2c-3d4e-7f05-8a05-000000000502";
        private static final String OUT = "019a1b2c-3d4e-7f05-8a05-000000000501";
        private static final String REJECTED = "019a1b2c-3d4e-7f05-8a05-000000000503";
        private static final String WITHDRAWN = "019a1b2c-3d4e-7f05-8a05-000000000504";

        @Override
        public List<ChainEntry> chain(RegisterCode registerCode) {
            return List.of(new ChainEntry(registerCode.value(), 1, OUT, "a".repeat(64)),
                    new ChainEntry(registerCode.value(), 2, IN, "b".repeat(64)),
                    new ChainEntry(registerCode.value(), 3, REJECTED, "c".repeat(64)),
                    new ChainEntry(registerCode.value(), 4, WITHDRAWN, "d".repeat(64)));
        }

        private static Filing closed(String id, long sequence, ProcessingStatus status) {
            Instant at = Instant.parse("2026-06-20T15:00:00Z");
            return new Filing(id, at, at, null, "pleasure-craft-licenses", "license-issue", FilingCategory.CHANGE,
                    sequence, "b".repeat(64), at, at, at, status, "paid", "approved", "EX-citizen",
                    "019a1b2c-3d4e-7f01-8a01-000000000101", new FilingAuthority(AuthorityKind.OWN_BEHALF, null, null,
                            null),
                    List.of(), null, null, List.of(), List.of(), null, null, List.of(), List.of(), List.of(), null,
                    null, List.of(), null, null);
        }

        @Override
        public Optional<FilingView> filing(FilingId filingId) {
            if (filingId.value().equals(REJECTED)) {
                return Optional.of(new FilingView.Present(closed(REJECTED, 3, ProcessingStatus.REJECTED)));
            }
            if (filingId.value().equals(WITHDRAWN)) {
                return Optional.of(new FilingView.Present(closed(WITHDRAWN, 4, ProcessingStatus.WITHDRAWN)));
            }
            Instant completed = filingId.value().equals(IN) ? Instant.parse("2026-06-26T15:00:00Z")
                    : Instant.parse("2026-05-04T16:00:00Z");
            return Optional.of(new FilingView.Destroyed(new Tombstone(filingId.value(), "pleasure-craft-licenses",
                    1, "license-issue", FilingCategory.CHANGE, completed, completed, "a".repeat(64), null,
                    List.of(), List.of(), "019a1b2c-3d4e-7f05-8a05-000000000504", null, List.of())));
        }

        @Override
        public SubmitResult submit(FilingRequest request, IdempotencyKey key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletionResult complete(FilingId filingId, IdempotencyKey key, CompletionRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public WithdrawResult withdraw(FilingId filingId, IdempotencyKey key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt) {
            throw new UnsupportedOperationException();
        }

        @Override
        public SearchRecord search(SearchRequest request, IdempotencyKey key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Extract extract(ExtractRequest request, IdempotencyKey key) {
            throw new UnsupportedOperationException();
        }
    }
}
