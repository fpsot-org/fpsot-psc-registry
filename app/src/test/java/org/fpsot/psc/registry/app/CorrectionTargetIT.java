// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * I2 of the review, REG-027 and REG-040: a correction of a withdrawn filing, which the replay would never apply, is
 * rejected and sealed as such, and raises no change of state.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class CorrectionTargetIT {

    @Test
    void aCorrectionOfAWithdrawnFilingIsRejected() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
        String withdrawn = "019a1b2c-3d4e-7f05-8a05-000000000921";
        String correction = "019a1b2c-3d4e-7f05-8a05-000000000922";
        Registry.clock("2026-05-04T14:00:00Z");
        Registry.submit(FixtureRegister.ISSUE.replace("000000000501", "000000000921"), Registry.key()).then()
                .statusCode(201);
        Registry.post("/registry/v1/filings/" + withdrawn + "/withdrawals", "{}", 200);
        Registry.submit(FixtureRegister.FIRST_CORRECTION.replace("000000000503", "000000000922")
                .replace("\"corrects\": \"019a1b2c-3d4e-7f05-8a05-000000000501\"", "\"corrects\": \"" + withdrawn + "\""),
                Registry.key()).then().statusCode(201);
        Registry.clock("2026-05-04T16:00:00Z");
        Registry.complete(correction, Registry.key()).then().statusCode(200)
                .body("processingStatus", equalTo("rejected")).body("sequence", equalTo(2))
                .body("rejectionReason", containsString("withdrawn"));
    }
}
