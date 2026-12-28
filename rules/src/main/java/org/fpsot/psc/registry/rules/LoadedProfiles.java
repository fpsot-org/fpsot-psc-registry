// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.model.RegistryProfile;
import org.fpsot.psc.registry.model.RegistryProfileDefaults;

/**
 * Holds the profiles of an engine, with the registers that it runs and those that it skips.
 *
 * @param defaults the defaults of the {@code core} profile (REG-016)
 * @param profiles the profiles as read, {@code core} included
 * @param registers the registers whose pack is published, with the defaults applied
 * @param skippedRegisters the codes of the registers whose pack is planned, in the order of the files
 */
public record LoadedProfiles(RegistryProfileDefaults defaults, List<RegistryProfile> profiles,
        List<RegisterDeclaration> registers, List<String> skippedRegisters) {

    /**
     * Creates the record: the defaults are required and the lists are copied.
     */
    public LoadedProfiles {
        Objects.requireNonNull(defaults, "defaults");
        profiles = List.copyOf(profiles);
        registers = List.copyOf(registers);
        skippedRegisters = List.copyOf(skippedRegisters);
    }

    /**
     * Returns a register that the engine runs.
     *
     * @param code the code of the register
     * @return the register, or empty when no profile declares it or its pack is planned
     */
    public Optional<RegisterDeclaration> register(String code) {
        return registers.stream().filter(r -> r.code().equals(code)).findFirst();
    }
}
