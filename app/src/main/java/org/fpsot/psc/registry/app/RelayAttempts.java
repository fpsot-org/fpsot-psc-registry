// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Counts the failed attempts of the relay per outbox row, and gives a row up after the last attempt. */
final class RelayAttempts {

    private final int limit;
    private final Map<String, Integer> failures = new ConcurrentHashMap<>();
    private final Set<String> skipped = ConcurrentHashMap.newKeySet();

    RelayAttempts(int limit) {
        this.limit = limit;
    }

    /**
     * Records a failure of a row.
     *
     * @param id the row
     * @return true when this failure was the last attempt, so the row is now skipped
     */
    boolean failed(String id) {
        int n = failures.merge(id, 1, Integer::sum);
        if (n >= limit) {
            skipped.add(id);
            return true;
        }
        return false;
    }

    void succeeded(String id) {
        failures.remove(id);
    }

    boolean skipped(String id) {
        return skipped.contains(id);
    }
}
