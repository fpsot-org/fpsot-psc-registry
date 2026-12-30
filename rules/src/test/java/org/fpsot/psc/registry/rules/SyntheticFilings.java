// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.fpsot.psc.registry.model.Filing;

/**
 * Synthetic reconstructions of the two filings that the fixture lost to destruction: sequence 1, an issue, and
 * sequence 3, the first correction of that issue.
 *
 * <p>
 * The specification keeps no content of them, only their tombstones in {@code chain.json}. These reconstructions are
 * not the destroyed filings and do not match their commitments. They hold only what the rest of the fixture implies:
 * <ul>
 * <li>the ids, types, categories, sequences and instants of the tombstones;</li>
 * <li>the rows that the tombstones list as opened, with the ids that filings 02 and 05 reference;</li>
 * <li>the identity document {@code ...0702} that destruction 04 targets, which "the issue and its first correction
 * both held" (REG-095 prose);</li>
 * <li>for sequence 3, the rows and the restatement of the entitlement of filing 02 that the second correction, filing
 * 05, states again "without the document";</li>
 * <li>for sequence 1, the same rows with an invented error, a transposed hull serial number, which the first
 * correction fixed.</li>
 * </ul>
 * The previous commitment of sequence 3 is the commitment of sequence 2, as its tombstone keeps it.
 */
final class SyntheticFilings {

    static final String ISSUE_ID = "019a1b2c-3d4e-7f05-8a05-000000000501";
    static final String FIRST_CORRECTION_ID = "019a1b2c-3d4e-7f05-8a05-000000000503";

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

    private SyntheticFilings() {
    }

    /** The issue of sequence 1, with a transposed hull serial number. */
    static Filing issue() {
        return read("""
                {"id": "%s", "registerCode": "pleasure-craft-licenses", "filingType": "license-issue",
                 "category": "change", "sequence": 1,
                 "submittedAt": "2026-05-04T14:00:00Z", "effectiveAt": "2026-05-04T16:00:00Z",
                 "completedAt": "2026-05-04T16:00:00Z", "processingStatus": "completed",
                 "paymentStatus": "paid", "reviewStatus": "approved", "actorId": "acct-3e90b5",
                 "onBehalfOfPartyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "authority": {"kind": "own-behalf"},
                 "parties": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "role": "applicant"}],
                 "evidence": [%s],
                 "changes": {"opens": {"assets": [%s], "ownerGroups": [%s], "entitlements": [%s]}}}
                """.formatted(ISSUE_ID, IDENTITY_DOCUMENT.formatted("1".repeat(64)),
                ASSET.formatted("EXA 12345 B626", "EXA12345B626"), OWNER_GROUP,
                ENTITLEMENT.formatted("2026-05-04", "2031-05-04", "019a1b2c-3d4e-7f01-8a01-000000000101")));
    }

    /** The first correction of sequence 3, as filing 05 states it again, with the identity document. */
    static Filing firstCorrection() {
        return firstCorrection("2031-06-10");
    }

    /**
     * The first correction, with another end of validity in its restatement of the entitlement of filing 02, so a
     * test can tell the restated version from the version that filing 02 opened.
     */
    static Filing firstCorrection(String restatedValidityEnd) {
        return read("""
                {"id": "%s", "registerCode": "pleasure-craft-licenses", "filingType": "filing-correction",
                 "category": "correction", "sequence": 3,
                 "submittedAt": "2026-07-14T15:00:00Z", "effectiveAt": "2026-05-04T16:00:00Z",
                 "completedAt": "2026-07-15T15:00:00Z", "processingStatus": "completed",
                 "paymentStatus": "not-required", "reviewStatus": "approved", "actorId": "acct-3e90b5",
                 "onBehalfOfPartyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "authority": {"kind": "own-behalf"},
                 "parties": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000101", "role": "applicant"}],
                 "corrects": "%s",
                 "evidence": [%s],
                 "changes": {"opens": {"assets": [%s], "ownerGroups": [%s], "entitlements": [%s]},
                   "restates": [{"filingId": "019a1b2c-3d4e-7f05-8a05-000000000502",
                     "opens": {"entitlements": [%s]}}]},
                 "previousCommitment": "55f6fb4989f25f18f4c2d27e59b042301e9268e93caf7bdf0c0a446220869525"}
                """.formatted(FIRST_CORRECTION_ID, ISSUE_ID, IDENTITY_DOCUMENT.formatted("3".repeat(64)),
                ASSET.formatted("EXA 12354 B626", "EXA12354B626"), OWNER_GROUP,
                ENTITLEMENT.formatted("2026-05-04", "2031-05-04", "019a1b2c-3d4e-7f01-8a01-000000000101"),
                ENTITLEMENT.formatted("2026-06-10", restatedValidityEnd, "019a1b2c-3d4e-7f01-8a01-000000000102")));
    }

    private static Filing read(String json) {
        try {
            return Canonical.reader().readValue(json.getBytes(StandardCharsets.UTF_8), Filing.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
