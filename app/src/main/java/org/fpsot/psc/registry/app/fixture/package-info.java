// SPDX-License-Identifier: Apache-2.0
/**
 * Test fixtures of the reference assembly: resources that a build of the {@code test} profile holds, and no other.
 *
 * <p>
 * They set the clock and read the salts, which the registry API never does. The reference assembly is the target of the
 * tests, never a product (CAP-308).
 */
package org.fpsot.psc.registry.app.fixture;
