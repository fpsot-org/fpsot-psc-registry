// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.TreeSet;

import org.fpsot.psc.registry.model.StateSnapshot;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Compares snapshots as the checker of the specification does: each row list sorted, then the canonical bytes.
 *
 * <p>
 * The checker sorts each list by {@code json.dumps(row, sort_keys=True)}; this sorts by the canonical bytes of the row.
 * The two orders may differ, but both depend on the content only, so the equality they give is the same.
 */
final class Snapshots {

    private static final Comparator<Object> BY_CANONICAL_BYTES = (a, b) -> Arrays.compareUnsigned(Canonical.bytes(a),
            Canonical.bytes(b));

    private Snapshots() {
    }

    /** Returns the snapshot with each row list sorted, as the {@code ordered()} function of the checker. */
    static StateSnapshot ordered(StateSnapshot s) {
        return new StateSnapshot(s.registerCode(), s.validAt(), s.recordedAt(), s.lastFilingSequence(),
                sorted(s.assets()), sorted(s.ownerGroups()), sorted(s.entitlements()), sorted(s.encumbrances()),
                sorted(s.destroyedRows()));
    }

    private static <T> List<T> sorted(List<T> rows) {
        List<T> out = new ArrayList<>(rows);
        out.sort(BY_CANONICAL_BYTES);
        return out;
    }

    /** Returns the canonical bytes of the ordered snapshot, as text. */
    static String canonical(StateSnapshot s) {
        return new String(Canonical.bytes(ordered(s)), StandardCharsets.UTF_8);
    }

    /** Returns the first path at which two canonical JSON texts differ, with both values, or null when equal. */
    static String firstDifference(String expected, String actual) {
        try {
            return difference("$", Canonical.reader().readTree(expected), Canonical.reader().readTree(actual));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String difference(String path, JsonNode e, JsonNode a) {
        if (e == null || a == null) {
            return e == a ? null : path + ": expected " + e + " but was " + a;
        }
        if (e.isObject() && a.isObject()) {
            TreeSet<String> names = new TreeSet<>();
            e.fieldNames().forEachRemaining(names::add);
            a.fieldNames().forEachRemaining(names::add);
            for (Iterator<String> it = names.iterator(); it.hasNext();) {
                String name = it.next();
                String d = difference(path + "." + name, e.get(name), a.get(name));
                if (d != null) {
                    return d;
                }
            }
            return null;
        }
        if (e.isArray() && a.isArray()) {
            for (int i = 0; i < Math.max(e.size(), a.size()); i++) {
                String d = difference(path + "[" + i + "]", e.get(i), a.get(i));
                if (d != null) {
                    return d;
                }
            }
            return null;
        }
        return e.equals(a) ? null : path + ": expected " + e + " but was " + a;
    }
}
