// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.Readiness;
import org.fpsot.psc.registry.api.Actor;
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
import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.SearchRecord;
import org.fpsot.psc.registry.model.StateSnapshot;
import org.fpsot.psc.registry.runtime.LocalFilingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * CAP-206, CAP-501 and CAP-507: with {@code fpsot.registry.mode=remote} the embedded adapter and the whole server side
 * are not built: no REST route, no filter, no readiness check, no meters.
 */
class IfBuildPropertyRemoteTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.remoteExtension(FakeRemote.class);

    @Inject
    Instance<LocalFilingService> local;

    @Inject
    FilingService filings;

    @Inject
    @Any
    @Readiness
    Instance<HealthCheck> checks;

    @Test
    void theRegistryHasNoLocalReadinessCheck() {
        assertFalse(RegistryTests.hasRegistryCheck(checks));
    }

    @Test
    void theRemoteModeServesNoRegistryRoute() {
        for (String path : List.of("/registry/v1/registers/pleasure-craft-licenses/chain", "/registry/v1/openapi",
                "/registry/v1/filings/0190a5c4-0000-7000-8000-000000000001")) {
            given().redirects().follow(false).when().get(path).then().statusCode(404);
        }
        given().contentType("application/json").header("Idempotency-Key", "EX-KEY-1").body("{}").when()
                .post("/registry/v1/filings").then().statusCode(404);
    }

    @Test
    void theEmbeddedAdapterIsAbsent() {
        assertTrue(local.isUnsatisfied());
    }

    @Test
    void thePortIsTheRemoteStandIn() {
        assertTrue(filings.chain(new RegisterCode("pleasure-craft-licenses")).isEmpty());
    }

    /** Stands for the client module of remote mode. */
    @ApplicationScoped
    static class FakeRemote implements FilingService {

        @Override
        public SubmitResult submit(FilingRequest request, IdempotencyKey key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public CompletionResult complete(FilingId filingId, IdempotencyKey key, CompletionRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public WithdrawResult withdraw(FilingId filingId, IdempotencyKey key, Actor actor) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<FilingView> filing(FilingId filingId) {
            return Optional.empty();
        }

        @Override
        public StateSnapshot snapshot(RegisterCode registerCode, Instant validAt, Instant recordedAt) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ChainEntry> chain(RegisterCode registerCode) {
            return List.of();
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
