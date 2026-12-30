// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The structured members of the answers of the registry REST API, beside the standard members of RFC 9457.
 *
 * <p>
 * A remote client reads these members, never the human {@code detail}, so that it returns what the embedded service
 * returns (CAP-501). The server writes them and the client reads them from this class, so the names cannot drift.
 */
public final class ProblemMembers {

    /** The rules that a request breaks: a list of messages, in a {@code validation-failed} problem. */
    public static final String ERRORS = "errors";

    /** The {@link RefusalReason#code()} of a refused completion or withdrawal. */
    public static final String REASON = "reason";

    /** The id of the filing that an idempotency key first wrote, in an idempotency problem of a filing. */
    public static final String FIRST_FILING_ID = "firstFilingId";

    /**
     * The reason of a rejection: not a problem member but a member that the 200 body of a completion adds beside the
     * members of the rejected filing.
     */
    public static final String REJECTION_REASON = "rejectionReason";

    /**
     * The path of the member of the body that could not be read, such as {@code changes.opens.assets[0].id}, in a
     * {@code malformed-request} problem.
     */
    public static final String FIELD = "field";

    private ProblemMembers() {
    }
}
