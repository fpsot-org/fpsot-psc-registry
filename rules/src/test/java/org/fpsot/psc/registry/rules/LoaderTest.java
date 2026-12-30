// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import org.fpsot.psc.registry.model.CountFrom;
import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.PackStatus;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.model.SealProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LoaderTest {

    @Test
    void packHoldsEightFilingTypesAndSixTransitions() {
        DomainPack pack = TestResources.pack();
        assertEquals("pleasure-craft", pack.code());
        assertEquals("Module des embarcations de plaisance", pack.title().fr());
        assertEquals(8, pack.filingTypes().size());
        assertEquals(FilingCategory.CORRECTION, pack.filingTypes().get(6).category());
        assertEquals(6, pack.entitlementClasses().get(0).transitions().size());
        assertEquals(List.of("not-required", "pending", "paid", "exempt"), pack.paymentStatuses());
    }

    @Test
    void coreDefaultsThenCaFederalAndPlannedRegistersSkipped() {
        LoadedProfiles loaded = TestResources.profiles();
        assertEquals(SealProfile.SEAL_LOG, loaded.defaults().sealProfile());
        assertEquals(List.of("enterprise-register", "road-vehicle-register"), loaded.skippedRegisters());
        assertEquals(List.of("pleasure-craft-licenses"),
                loaded.registers().stream().map(RegisterDeclaration::code).toList());
        RegisterDeclaration r = TestResources.pleasureCraft();
        assertEquals(PackStatus.PUBLISHED, r.pack().status());
        assertEquals("America/Toronto", r.timeZone());
        // ca-federal names no tenancy, so the core defaults apply (REG-016).
        assertEquals(List.of("sole", "joint", "in-common"), r.tenancies());
        assertEquals(Period.ofDays(30), r.deadlines().get(0).within());
        assertEquals(CountFrom.EFFECTIVE_DATE, r.terms().get(0).countFrom());
        assertEquals(LocalDate.of(2025, 12, 31), r.terms().get(0).validity().start());
        assertEquals(6, r.scheduledExpiries().size());
        assertEquals(LocalDate.of(2030, 12, 31), r.scheduledExpiries().get(5).endsOn());
    }

    @Test
    void loadAllWithoutCoreIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ProfileLoader.loadAll(List.of(TestResources.open("spec/profiles/ca-federal.yaml"))));
        assertTrue(e.getMessage().contains("core"), e.getMessage());
    }

    @Test
    void unknownKeyIsRefused() {
        String yaml = "code: x\nversion: 0.1.0\ntitle: {en: X, fr: X}\nschema: s\nunknownKey: 1\n";
        assertThrows(IllegalArgumentException.class,
                () -> PackLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void emptyDocumentIsRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> PackLoader.load(new ByteArrayInputStream("# nothing\n".getBytes(StandardCharsets.UTF_8))));
        assertThrows(IllegalArgumentException.class, () -> ProfileLoader.load(new ByteArrayInputStream(new byte[0])));
    }

    @ParameterizedTest
    @ValueSource(strings = { "packs/pleasure-craft.yaml", "profiles/core.yaml", "profiles/ca-federal.yaml",
            "profiles/ca-qc.yaml" })
    void shippedCopyEqualsTheTestCopy(String path) {
        assertArrayEquals(TestResources.bytes("spec/" + path), TestResources.bytes("fpsot/registry/" + path), path);
    }

    @Test
    void shippedDefaultsLoadFromTheClassPath() {
        LoadedProfiles loaded = ProfileLoader.loadDefaults();
        assertTrue(loaded.register("pleasure-craft-licenses").isPresent());
        assertEquals("pleasure-craft", PackLoader.loadDefault("pleasure-craft").code());
    }
}
