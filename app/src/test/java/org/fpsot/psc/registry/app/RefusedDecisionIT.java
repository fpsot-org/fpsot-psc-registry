// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Review focus 2, as corrected: a refused decision rejects the filing. The rejected filing is sequenced, sealed and
 * chained, and recorded by one event, but it opens no row and changes no state (REG-030, REG-031, REG-102).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS, initArgs = @ResourceArg(name = "fpsot.registry.decisions.refuse-filing-types", value = "license-issue"))
class RefusedDecisionIT {

    @Test
    void aRefusedDecisionLeavesTheFilingRejectedWithNoRow() throws SQLException {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
        String id = "019a1b2c-3d4e-7f05-8a05-000000000501";
        Registry.clock("2026-05-04T14:00:00Z");
        Registry.submit(FixtureRegister.ISSUE, Registry.key()).then().statusCode(201);
        Registry.clock("2026-05-04T16:00:00Z");
        Registry.complete(id, Registry.key()).then().statusCode(200).body("processingStatus", equalTo("rejected"))
                .body("sequence", equalTo(1));
        Registry.register("snapshot?validAt=2026-06-01T12:00:00Z&recordedAt=2026-06-01T12:00:00Z").then()
                .statusCode(200).body("assets", empty()).body("ownerGroups", empty())
                .body("entitlements", empty()).body("encumbrances", empty());
        Registry.register("chain").then().statusCode(200).body("$", hasSize(1)).body("[0].filingId", equalTo(id))
                .body("[0].sequence", equalTo(1)).body("[0].commitment", matchesPattern("[0-9a-f]{64}"));
        assertEquals(0, PostgresResource.count("registry.asset_version") + PostgresResource.count(
                "registry.owner_group_version") + PostgresResource.count("registry.entitlement_version"));
        assertEquals(List.of("org.fpsot.registry.filing.recorded"), outboxTypes());
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static org.hamcrest.Matcher<Object> empty() {
        return anyOf(nullValue(), (org.hamcrest.Matcher) hasSize(0));
    }

    static List<String> outboxTypes() throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = PostgresResource.connect();
                Statement s = c.createStatement();
                ResultSet r = s.executeQuery("SELECT type FROM registry.outbox_event ORDER BY created_at, id")) {
            while (r.next()) {
                out.add(r.getString(1));
            }
        }
        return out;
    }
}
