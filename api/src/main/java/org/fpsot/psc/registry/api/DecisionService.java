// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The provider type of the decision service, which decides eligibility, fees and exemptions for a register (REG-026).
 *
 * <p>
 * The register never computes a decision itself; it stores the id of the decision record.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface DecisionService {

    /**
     * Asks for a decision and returns its result.
     *
     * <p>
     * Not idempotent, and called without a key: the runtime calls it inside the transaction that completes a filing,
     * and dedupes by the filing id. Each call leaves a new decision record (DEC-040).
     *
     * @param request the decision type, the filing and the input facts
     * @return the result, one of the four kinds of DEC-024
     */
    @Idempotent(false)
    DecisionResult decide(DecisionRequest request);
}
