// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.representer.Representer;
import org.yaml.snakeyaml.resolver.Resolver;

import com.fasterxml.jackson.core.JacksonException;

/**
 * Reads a YAML document of the specification into a record of the model.
 */
final class Yaml {

    private Yaml() {
    }

    static <T> T read(InputStream in, Class<T> type) {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        DumperOptions dumper = new DumperOptions();
        // A date stays a string, as in JSON; the mapper reads it as a LocalDate.
        Resolver resolver = new Resolver() {
            @Override
            protected void addImplicitResolvers() {
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.BOOL, BOOL, "yYnNtTfFoO");
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.INT, INT, "-+0123456789");
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.FLOAT, FLOAT, "-+0123456789.");
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.MERGE, MERGE, "<");
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.NULL, NULL, "~nN\0");
                addImplicitResolver(org.yaml.snakeyaml.nodes.Tag.NULL, EMPTY, null);
            }
        };
        org.yaml.snakeyaml.Yaml yaml = new org.yaml.snakeyaml.Yaml(new SafeConstructor(options),
                new Representer(dumper), dumper, options, resolver);
        Object document;
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            document = yaml.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("not a valid YAML document: " + e.getMessage(), e);
        }
        if (document == null) {
            throw new IllegalArgumentException("the YAML document is empty, not a " + type.getSimpleName());
        }
        try {
            return Canonical.convert(document, type);
        } catch (IllegalArgumentException e) {
            Throwable cause = e.getCause() instanceof JacksonException j ? j : e;
            throw new IllegalArgumentException("not a " + type.getSimpleName() + ": " + cause.getMessage(), e);
        }
    }

    static InputStream resource(String path) {
        InputStream in = Yaml.class.getClassLoader().getResourceAsStream(path);
        if (in == null) {
            throw new IllegalArgumentException("no resource " + path + " on the class path");
        }
        return in;
    }
}
