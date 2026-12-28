// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.PartyDirectory;
import org.fpsot.psc.registry.model.Party;
import org.fpsot.psc.registry.model.PartyContainer;
import org.fpsot.psc.registry.model.PartyType;
import org.fpsot.psc.registry.rules.Canonical;

/**
 * The default party directory: the ids and types of the parties of a party file, in memory (REG-061).
 *
 * <p>
 * It keeps no name, address or other personal value; a register keeps no record of persons of its own.
 */
@ApplicationScoped
@Typed(InMemoryPartyDirectory.class)
public class InMemoryPartyDirectory implements PartyDirectory {

    private final Map<String, PartyType> types;

    @Inject
    InMemoryPartyDirectory(RegistryConfig config) {
        this(read(config.partiesFile()));
    }

    private InMemoryPartyDirectory(Map<String, PartyType> types) {
        this.types = Map.copyOf(types);
    }

    /**
     * Reads a directory from a party file.
     *
     * @param json the party file, a {@code PartyContainer} in JSON
     * @return the directory
     */
    static InMemoryPartyDirectory load(InputStream json) {
        return new InMemoryPartyDirectory(types(json));
    }

    private static Map<String, PartyType> read(String location) {
        String file = location;
        String dir = "";
        int slash = location.lastIndexOf('/');
        if (slash >= 0) {
            dir = location.substring(0, slash + 1);
            file = location.substring(slash + 1);
        }
        try (InputStream in = RegistryCatalog.open(dir, file)) {
            return types(in);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the party file " + location, e);
        }
    }

    private static Map<String, PartyType> types(InputStream json) {
        try {
            PartyContainer c = Canonical.reader().readValue(json, PartyContainer.class);
            Map<String, PartyType> out = new HashMap<>();
            c.persons().forEach(p -> put(out, p));
            c.organizations().forEach(p -> put(out, p));
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the party file", e);
        }
    }

    private static void put(Map<String, PartyType> out, Party p) {
        out.put(p.id(), p.partyType());
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public boolean exists(String partyId) {
        return types.containsKey(partyId);
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public Optional<PartyType> partyType(String partyId) {
        return Optional.ofNullable(types.get(partyId));
    }
}
