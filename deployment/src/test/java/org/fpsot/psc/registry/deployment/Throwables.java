// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Walks the causes and suppressed exceptions of a build or startup failure.
 *
 * <p>
 * The classes are matched by name, because the failure may come from another class loader than the test.
 */
final class Throwables {

    private Throwables() {
    }

    /**
     * Finds the first throwable of the chain whose class, or a superclass, has the name of the given class.
     *
     * @param root the failure
     * @param type the class to look for
     * @return the throwable found, or {@code null}
     */
    static Throwable find(Throwable root, Class<? extends Throwable> type) {
        for (Throwable t : all(root)) {
            for (Class<?> c = t.getClass(); c != null; c = c.getSuperclass()) {
                if (c.getName().equals(type.getName())) {
                    return t;
                }
            }
        }
        return null;
    }

    /**
     * Tells whether some throwable of the chain has a message that contains the given text.
     *
     * @param root the failure
     * @param text the text to look for
     * @return the throwable whose message contains the text, or {@code null}
     */
    static Throwable withMessage(Throwable root, String text) {
        for (Throwable t : all(root)) {
            if (t.getMessage() != null && t.getMessage().contains(text)) {
                return t;
            }
        }
        return null;
    }

    /**
     * Describes the chain, one throwable per line, for an assertion message.
     *
     * @param root the failure
     * @return the description
     */
    static String describe(Throwable root) {
        StringBuilder text = new StringBuilder();
        for (Throwable t : all(root)) {
            text.append(t.getClass().getName()).append(": ").append(t.getMessage()).append('\n');
        }
        return text.toString();
    }

    /**
     * Writes the description of the chain to {@code target/observed/<name>.txt}, the source of the messages that the
     * proof-of-concept page quotes.
     *
     * @param name the name of the case
     * @param root the failure
     */
    static void record(String name, Throwable root) {
        Path dir = Path.of("target", "observed");
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(name + ".txt"), describe(root), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Iterable<Throwable> all(Throwable root) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Throwable> todo = new ArrayDeque<>();
        todo.add(root);
        List<Throwable> out = new ArrayList<>();
        while (!todo.isEmpty()) {
            Throwable t = todo.poll();
            if (!seen.add(t)) {
                continue;
            }
            out.add(t);
            if (t.getCause() != null) {
                todo.add(t.getCause());
            }
            Collections.addAll(todo, t.getSuppressed());
        }
        return out;
    }
}
