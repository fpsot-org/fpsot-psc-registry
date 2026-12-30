// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a port operation that writes as idempotent or not (CAP-503).
 *
 * <p>
 * A remote adapter retries only an operation marked {@code @Idempotent(true)}. An operation marked
 * {@code @Idempotent(false)} gets a timeout and a circuit breaker but no retry, and its remote call carries an
 * {@code Idempotency-Key} header. Every operation of {@link FilingService} carries this annotation. On the other
 * ports, an operation without it only reads, and repeating it changes nothing.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Idempotent {

    /**
     * Tells whether a repeated call with the same arguments returns the first result and changes nothing more.
     *
     * @return {@code true} when the operation is idempotent
     */
    boolean value();
}
