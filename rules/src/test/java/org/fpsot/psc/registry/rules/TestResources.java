// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.RegisterDeclaration;

/**
 * Reads the test copies of the packs, the profiles and the fixtures of the specification.
 */
final class TestResources {

    private TestResources() {
    }

    static InputStream open(String path) {
        InputStream in = TestResources.class.getClassLoader().getResourceAsStream(path);
        return Objects.requireNonNull(in, () -> "no test resource " + path);
    }

    static byte[] bytes(String path) {
        try (InputStream in = open(path)) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static DomainPack pack() {
        try (InputStream in = open("spec/packs/pleasure-craft.yaml")) {
            return PackLoader.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static LoadedProfiles profiles() {
        List<InputStream> streams = new ArrayList<>();
        for (String code : List.of("core", "ca-federal", "ca-qc")) {
            streams.add(open("spec/profiles/" + code + ".yaml"));
        }
        try {
            return ProfileLoader.loadAll(streams);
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

    static RegisterDeclaration pleasureCraft() {
        return profiles().register("pleasure-craft-licenses").orElseThrow();
    }
}
