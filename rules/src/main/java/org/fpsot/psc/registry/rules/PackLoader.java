// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import org.fpsot.psc.registry.model.DomainPack;

/**
 * Reads a domain pack from its YAML file (REG-100).
 */
public final class PackLoader {

    /** The folder of the class path that holds the packs that this module ships. */
    public static final String PACKS = "fpsot/registry/packs/";

    private PackLoader() {
    }

    /**
     * Reads a domain pack.
     *
     * @param yaml the YAML document, in UTF-8; the caller closes it
     * @return the pack
     * @throws IllegalArgumentException when the document is not a {@code DomainPack}, such as with an unknown key
     */
    public static DomainPack load(InputStream yaml) {
        return Yaml.read(yaml, DomainPack.class);
    }

    /**
     * Reads a pack that this module ships, from {@value #PACKS} on the class path.
     *
     * @param code the code of the pack, such as {@code pleasure-craft}
     * @return the pack
     * @throws IllegalArgumentException when the module ships no pack of that code
     */
    public static DomainPack loadDefault(String code) {
        try (InputStream in = Yaml.resource(PACKS + code + ".yaml")) {
            return load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
