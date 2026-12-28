// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Files the six filings of the pleasure craft fixture through the API, each at the instants of the fixture.
 *
 * <p>
 * Sequences 1 and 3 are synthetic: the fixture keeps only their tombstones, so the content is rebuilt from what the rest
 * of the fixture implies, as the replay tests of the rules module do. Filing 04 destroys them. The other four requests
 * are the fixture filings without the values that the register sets.
 */
public final class FixtureRegister {

    /** The ids of the six filings, in the order of their sequences. */
    public static final List<String> IDS = List.of("019a1b2c-3d4e-7f05-8a05-000000000501",
            "019a1b2c-3d4e-7f05-8a05-000000000502", "019a1b2c-3d4e-7f05-8a05-000000000503",
            "019a1b2c-3d4e-7f05-8a05-000000000504", "019a1b2c-3d4e-7f05-8a05-000000000505",
            "019a1b2c-3d4e-7f05-8a05-000000000506");

    private static final ObjectMapper JSON = new ObjectMapper();

    private static final List<String> SET_BY_REGISTER = List.of("createdAt", "updatedAt", "sequence", "submittedAt",
            "completedAt", "processingStatus", "deadlineStatus", "decisionIds", "previousCommitment");

    private static final String ASSET = """
            {"id": "019a1b2c-3d4e-7f02-8a02-000000000201", "assetKind": "pleasure-craft",
             "identifiers": [{"scheme": "hull-serial-number", "value": "%s", "searchKey": "%s"}],
             "propulsion": "engine", "enginePowerKw": "67.1", "lengthMeters": "5.80"}""";

    private static final String OWNER_GROUP = """
            {"id": "019a1b2c-3d4e-7f03-8a03-000000000301", "assetId": "019a1b2c-3d4e-7f02-8a02-000000000201",
             "tenancy": "sole", "interest": {"numerator": 1, "denominator": 1},
             "members": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101"}]}""";

    private static final String ENTITLEMENT = """
            {"id": "019a1b2c-3d4e-7f04-8a04-000000000401", "entitlementClass": "pleasure-craft-license",
             "number": {"scheme": "pleasure-craft-license-number", "value": "EX 000001", "searchKey": "EX000001"},
             "validity": {"start": "%s", "end": "%s"}, "lifecycleState": "active",
             "parties": [{"partyId": "%s", "role": "holder"}],
             "assetIds": ["019a1b2c-3d4e-7f02-8a02-000000000201"]}""";

    private static final String IDENTITY_DOCUMENT = """
            {"evidenceType": "identity-document", "documentId": "019a1b2c-3d4e-7f07-8a07-000000000702",
             "digest": "%s", "retentionClass": "license-evidence"}""";

    /** Sequence 1: the issue, with a transposed hull serial number. */
    static final String ISSUE = """
            {"id": "019a1b2c-3d4e-7f05-8a05-000000000501", "registerCode": "pleasure-craft-licenses",
             "filingType": "license-issue", "category": "change", "effectiveAt": "2026-05-04T16:00:00Z",
             "paymentStatus": "paid", "reviewStatus": "approved", "actorId": "acct-3e90b5",
             "onBehalfOfPartyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "authority": {"kind": "own-behalf"},
             "parties": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "role": "applicant"}],
             "evidence": [%s],
             "changes": {"opens": {"assets": [%s], "ownerGroups": [%s], "entitlements": [%s]}}}
            """.formatted(IDENTITY_DOCUMENT.formatted("1".repeat(64)), ASSET.formatted("EXA 12345 B626", "EXA12345B626"),
            OWNER_GROUP, ENTITLEMENT.formatted("2026-05-04", "2031-05-04", "019a1b2c-3d4e-7f01-8a01-000000000101"));

    /** Sequence 3: the first correction, as filing 05 states it again, with the identity document. */
    static final String FIRST_CORRECTION = """
            {"id": "019a1b2c-3d4e-7f05-8a05-000000000503", "registerCode": "pleasure-craft-licenses",
             "filingType": "filing-correction", "category": "correction", "effectiveAt": "2026-05-04T16:00:00Z",
             "paymentStatus": "not-required", "reviewStatus": "approved", "actorId": "acct-3e90b5",
             "onBehalfOfPartyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "authority": {"kind": "own-behalf"},
             "parties": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "role": "applicant"}],
             "corrects": "019a1b2c-3d4e-7f05-8a05-000000000501",
             "evidence": [%s],
             "changes": {"opens": {"assets": [%s], "ownerGroups": [%s], "entitlements": [%s]},
               "restates": [{"filingId": "019a1b2c-3d4e-7f05-8a05-000000000502",
                 "opens": {"entitlements": [%s]}}]}}
            """.formatted(IDENTITY_DOCUMENT.formatted("3".repeat(64)), ASSET.formatted("EXA 12354 B626", "EXA12354B626"),
            OWNER_GROUP, ENTITLEMENT.formatted("2026-05-04", "2031-05-04", "019a1b2c-3d4e-7f01-8a01-000000000101"),
            ENTITLEMENT.formatted("2026-06-10", "2031-06-10", "019a1b2c-3d4e-7f01-8a01-000000000102"));

    /** One step: the request, the instant of its submission and the instant of its completion. */
    record Step(String body, String submittedAt, String completedAt) {
    }

    private FixtureRegister() {
    }

    /**
     * Returns the six steps of the fixture, in the order of their sequences.
     *
     * @return the steps
     */
    static List<Step> steps() {
        return List.of(new Step(ISSUE, "2026-05-04T14:00:00Z", "2026-05-04T16:00:00Z"),
                new Step(fixture("02-ownership-transfer"), "2026-06-25T15:00:00Z", "2026-06-26T15:00:00Z"),
                new Step(FIRST_CORRECTION, "2026-07-14T15:00:00Z", "2026-07-15T15:00:00Z"),
                new Step(fixture("04-destruction-order"), "2026-08-03T15:00:00Z", "2026-08-04T15:00:00Z"),
                new Step(fixture("05-filing-correction"), "2026-08-05T15:00:00Z", "2026-08-06T15:00:00Z"),
                new Step(fixture("06-license-renewal"), "2031-05-20T14:00:00Z", "2031-05-20T16:00:00Z"));
    }

    /**
     * Files the six filings, unless the chain already holds them.
     *
     * @param last the number of steps to file, from 1 to 6
     */
    public static void load(int last) {
        int done = Registry.register("chain").then().statusCode(200).extract().jsonPath().getList("$").size();
        List<Step> steps = steps();
        for (int i = done; i < last; i++) {
            Step step = steps.get(i);
            String id = IDS.get(i);
            Registry.clock(step.submittedAt());
            Registry.submit(step.body(), "fixture-submit-" + (i + 1)).then().statusCode(201);
            Registry.clock(step.completedAt());
            String status = Registry.complete(id, "fixture-complete-" + (i + 1)).then().statusCode(200).extract()
                    .path("processingStatus");
            assertEquals("completed", status, "filing " + id);
        }
    }

    /**
     * Files the six filings, unless the chain already holds them.
     */
    public static void load() {
        load(6);
    }

    /**
     * Returns the request of a fixture filing: the filing without the values that the register sets.
     *
     * @param name the file name, without its extension
     * @return the request, as JSON
     */
    static String fixture(String name) {
        try {
            ObjectNode node = (ObjectNode) JSON
                    .readTree(Registry.resource("fixtures/pleasure-craft/filings/" + name + ".json"));
            node.remove(SET_BY_REGISTER);
            return JSON.writeValueAsString(node);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
