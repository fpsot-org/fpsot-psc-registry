// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.junit.jupiter.api.Test;

/**
 * A public view needs neither subjects nor an access policy (REG-012, REG-074); any other view names both
 * (REG-084).
 */
class ExtractRequestTest {

    private static final List<RowReference> LICENSE = List
            .of(new RowReference(RowKind.ENTITLEMENT, "019a1b2c-3d4e-7f04-8a04-000000000401"));

    @Test
    void aPublicViewNeedsNoSubjectAndNoPolicy() {
        assertDoesNotThrow(() -> new ExtractRequest("pleasure-craft-licenses", "public-view", List.of(),
                VisibilityClass.PUBLIC, null, null, null));
    }

    @Test
    void anotherViewNamesItsSubjectsAndItsPolicy() {
        assertThrows(IllegalArgumentException.class, () -> new ExtractRequest("pleasure-craft-licenses",
                "certified-extract", List.of(), VisibilityClass.AGENCY, "enforcement-officers", null, null));
        assertThrows(NullPointerException.class, () -> new ExtractRequest("pleasure-craft-licenses",
                "certified-extract", LICENSE, VisibilityClass.AGENCY, null, null, null));
        assertDoesNotThrow(() -> new ExtractRequest("pleasure-craft-licenses", "certified-extract", LICENSE,
                VisibilityClass.AGENCY, "enforcement-officers", null, null));
    }
}
