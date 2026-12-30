// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model.kinds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.fpsot.psc.registry.model.PleasureCraft;
import org.junit.jupiter.api.Test;

class AssetKindsTest {

    @Test
    void pleasureCraftIsKnownFromTheStart() {
        assertEquals(Optional.of(PleasureCraft.class), AssetKinds.lookup("pleasure-craft"));
    }

    @Test
    void anUnknownOrMissingKindHasNoClass() {
        assertTrue(AssetKinds.lookup("unknown-kind").isEmpty());
        assertTrue(AssetKinds.lookup(null).isEmpty());
    }

    @Test
    void aPackRegistersItsKind() {
        AssetKinds.register("ex-test-kind", PleasureCraft.class);
        assertEquals(Optional.of(PleasureCraft.class), AssetKinds.lookup("ex-test-kind"));
    }
}
