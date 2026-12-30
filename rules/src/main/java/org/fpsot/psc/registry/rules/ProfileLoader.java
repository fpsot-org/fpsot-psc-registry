// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.model.PackStatus;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.model.RegistryProfile;
import org.fpsot.psc.registry.model.RegistryProfileDefaults;

/**
 * Reads registry profiles from their YAML files (REG-013 to REG-016).
 */
public final class ProfileLoader {

    /** The code of the profile that sets the defaults (REG-016). */
    public static final String CORE = "core";

    /** The folder of the class path that holds the profiles that this module ships. */
    public static final String PROFILES = "fpsot/registry/profiles/";

    /** The codes of the profiles that this module ships, {@code core} first. */
    public static final List<String> SHIPPED = List.of(CORE, "ca-federal", "ca-qc");

    private ProfileLoader() {
    }

    /**
     * Reads one profile.
     *
     * @param yaml the YAML document, in UTF-8; the caller closes it
     * @return the profile
     * @throws IllegalArgumentException when the document is not a {@code RegistryProfile}
     */
    public static RegistryProfile load(InputStream yaml) {
        return Yaml.read(yaml, RegistryProfile.class);
    }

    /**
     * Reads the {@code core} profile and the jurisdiction profiles, and applies the defaults to each register.
     *
     * <p>
     * A register that names no tenancy takes those of {@code core}. A register whose pack is {@code planned} is
     * skipped, and its code is listed in {@link LoadedProfiles#skippedRegisters()}; the caller logs the warning.
     *
     * @param yamls the YAML documents, one of which is {@code core}; the caller closes them
     * @return the profiles and the registers to run
     * @throws IllegalArgumentException when a document is not a profile, {@code core} is missing or has no defaults,
     *         or two profiles declare the same profile or register code
     */
    public static LoadedProfiles loadAll(List<InputStream> yamls) {
        List<RegistryProfile> profiles = new ArrayList<>();
        for (InputStream in : yamls) {
            profiles.add(load(in));
        }
        RegistryProfileDefaults defaults = profiles.stream().filter(p -> p.code().equals(CORE))
                .map(RegistryProfile::defaults).filter(d -> d != null).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "the " + CORE + " profile with its defaults is missing (REG-016)"));
        Set<String> profileCodes = new HashSet<>();
        Set<String> registerCodes = new HashSet<>();
        List<RegisterDeclaration> registers = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (RegistryProfile profile : profiles) {
            if (!profileCodes.add(profile.code())) {
                throw new IllegalArgumentException("profile " + profile.code() + " is given twice");
            }
            for (RegisterDeclaration r : profile.registers()) {
                if (!registerCodes.add(r.code())) {
                    throw new IllegalArgumentException("register " + r.code() + " is declared twice");
                }
                if (r.pack().status() == PackStatus.PLANNED) {
                    skipped.add(r.code());
                } else {
                    registers.add(withDefaults(r, defaults));
                }
            }
        }
        return new LoadedProfiles(defaults, profiles, registers, skipped);
    }

    /**
     * Reads the profiles that this module ships, from {@value #PROFILES} on the class path.
     *
     * @return the profiles and the registers to run
     */
    public static LoadedProfiles loadDefaults() {
        List<InputStream> streams = new ArrayList<>();
        try {
            for (String code : SHIPPED) {
                streams.add(Yaml.resource(PROFILES + code + ".yaml"));
            }
            return loadAll(streams);
        } finally {
            for (InputStream in : streams) {
                try {
                    in.close();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
    }

    private static RegisterDeclaration withDefaults(RegisterDeclaration r, RegistryProfileDefaults d) {
        if (!r.tenancies().isEmpty()) {
            return r;
        }
        return new RegisterDeclaration(r.code(), r.title(), r.pack(), r.legalInstruments(), r.legalEffect(),
                r.legalEffectSources(), r.publicityRegime(), r.publicitySources(), r.sealProfile(), r.timeZone(),
                d.tenancies(), r.externalRightsRegisters(), r.fieldPolicies(), r.accessPolicies(), r.searchModes(),
                r.retentionClasses(), r.terms(), r.deadlines(), r.scheduledExpiries());
    }
}
