// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/** The meters of the capability, all named {@code fpsot.registry.*} (CAP-405). */
final class RegistryMetrics {

    private final Counter submitted;
    private final Counter completed;
    private final Counter rejected;

    RegistryMetrics(MeterRegistry registry) {
        this.submitted = Counter.builder("fpsot.registry.filings.submitted")
                .description("Filings that the registers received").register(registry);
        this.completed = Counter.builder("fpsot.registry.filings.completed")
                .description("Filings that the registers completed").register(registry);
        this.rejected = Counter.builder("fpsot.registry.filings.rejected")
                .description("Filings that the registers rejected").register(registry);
    }

    void submitted() {
        submitted.increment();
    }

    void completed() {
        completed.increment();
    }

    void rejected() {
        rejected.increment();
    }
}
