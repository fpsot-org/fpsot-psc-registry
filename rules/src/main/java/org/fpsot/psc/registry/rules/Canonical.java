// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Writes the canonical bytes of a record, the stand-in for the sealed bytes of a filing (REG-031).
 *
 * <p>
 * The bytes are compact JSON in UTF-8, with the keys of each object sorted by code point. They equal what the checker
 * of the specification writes with {@code json.dumps(doc, sort_keys=True, separators=(",", ":"),
 * ensure_ascii=False)}. A record leaves out a null component and an empty list, because a list of the model is never
 * null and the JSON of the specification leaves an empty list out. A map or a JSON tree keeps its nulls and its empty
 * lists, as Python does.
 *
 * <p>
 * Sealed-bytes contract: a register seals {@code Canonical.bytes(record)} of the filing record when it receives the
 * filing, and stores those bytes. It never hashes the raw bytes of a request. Two requests that differ only by an
 * explicit empty list, an explicit {@code null} or another spelling of an instant, such as {@code .000Z} or
 * {@code +00:00}, read into the same record and so give the same sealed bytes. A verifier checks the stored bytes with
 * {@link ChainVerifier#verifySealed}.
 */
public final class Canonical {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .addModule(new ModelModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(SerializationFeature.WRITE_DURATIONS_AS_TIMESTAMPS)
            .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            // A null component of a record is left out; the null value of a map is kept, as in Python.
            .defaultPropertyInclusion(JsonInclude.Value.construct(JsonInclude.Include.NON_NULL,
                    JsonInclude.Include.ALWAYS))
            .withConfigOverride(List.class,
                    o -> o.setInclude(JsonInclude.Value.construct(JsonInclude.Include.NON_EMPTY,
                            JsonInclude.Include.NON_EMPTY)))
            .build();

    private static final ObjectReader READER = MAPPER.reader();

    private Canonical() {
    }

    /**
     * Returns a reader of the records of the model from the JSON of the specification.
     *
     * <p>
     * It reads an asset as the class that {@link org.fpsot.psc.registry.model.kinds.AssetKinds} gives its
     * {@code assetKind}, and refuses an unknown key. The reader is immutable; writing goes through
     * {@link #bytes(Object)} only.
     *
     * @return the shared reader
     */
    public static ObjectReader reader() {
        return READER;
    }

    /** Reads a record from JSON bytes; any failure becomes an {@link IllegalArgumentException}. */
    static <T> T read(byte[] json, Class<T> type) {
        try {
            return READER.readValue(json, type);
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /** Converts a YAML or JSON value tree of plain maps and lists into a record, for the loaders. */
    static <T> T convert(Object value, Class<T> type) {
        return MAPPER.convertValue(value, type);
    }

    /**
     * Returns a copy of a record with some of its slots set or removed, for the history slots of the replay.
     *
     * <p>
     * The copy goes through the JSON form of the record, so it works for any asset class that
     * {@link org.fpsot.psc.registry.model.kinds.AssetKinds} knows, and keeps the extensions of the record.
     *
     * @param row the record to copy
     * @param slots the slots to set, by JSON name; a null value removes the slot
     * @return a record of the same class
     */
    @SuppressWarnings("unchecked")
    static <T> T withSlots(T row, Map<String, ?> slots) {
        ObjectNode tree = MAPPER.valueToTree(row);
        slots.forEach((name, value) -> {
            if (value == null) {
                tree.remove(name);
            } else {
                tree.set(name, MAPPER.valueToTree(value));
            }
        });
        try {
            return (T) MAPPER.treeToValue(tree, row.getClass());
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    /**
     * Returns the canonical bytes of a value.
     *
     * @param value a record of the model, a map, a list or a JSON tree
     * @return compact JSON in UTF-8 with sorted keys and no trailing newline
     */
    public static byte[] bytes(Object value) {
        JsonNode tree = value instanceof JsonNode node ? node : MAPPER.valueToTree(value);
        StringBuilder out = new StringBuilder();
        write(tree, out);
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void write(JsonNode node, StringBuilder out) {
        switch (node.getNodeType()) {
            case OBJECT -> {
                List<Map.Entry<String, JsonNode>> fields = new ArrayList<>();
                Iterator<Map.Entry<String, JsonNode>> it = node.fields();
                it.forEachRemaining(fields::add);
                fields.sort((a, b) -> compareCodePoints(a.getKey(), b.getKey()));
                out.append('{');
                boolean first = true;
                for (Map.Entry<String, JsonNode> f : fields) {
                    if (!first) {
                        out.append(',');
                    }
                    first = false;
                    string(f.getKey(), out);
                    out.append(':');
                    write(f.getValue(), out);
                }
                out.append('}');
            }
            case ARRAY -> {
                out.append('[');
                for (int i = 0; i < node.size(); i++) {
                    if (i > 0) {
                        out.append(',');
                    }
                    write(node.get(i), out);
                }
                out.append(']');
            }
            case STRING -> string(node.textValue(), out);
            case BOOLEAN -> out.append(node.booleanValue() ? "true" : "false");
            case NULL, MISSING -> out.append("null");
            case NUMBER -> number(node, out);
            case BINARY, POJO -> throw new IllegalArgumentException("no canonical form for a " + node.getNodeType());
        }
    }

    private static void number(JsonNode node, StringBuilder out) {
        if (node.isIntegralNumber()) {
            out.append(node.bigIntegerValue());
        } else if (node.isBigDecimal()) {
            out.append(pythonFloat(node.decimalValue().doubleValue()));
        } else {
            out.append(pythonFloat(node.doubleValue()));
        }
    }

    /** Writes a double as Python's {@code repr} does: the shortest digits, exponent below -4 or from 16 on. */
    static String pythonFloat(double d) {
        if (Double.isNaN(d)) {
            return "NaN";
        }
        if (Double.isInfinite(d)) {
            return d > 0 ? "Infinity" : "-Infinity";
        }
        if (d == 0) {
            return (1 / d < 0) ? "-0.0" : "0.0";
        }
        // Double.toString gives the shortest digits that read back to the same double (JDK 19 and later).
        BigDecimal exact = new BigDecimal(Double.toString(d)).stripTrailingZeros();
        String digits = exact.unscaledValue().abs().toString();
        int exponent = digits.length() - 1 - exact.scale();
        String sign = d < 0 ? "-" : "";
        if (exponent < -4 || exponent >= 16) {
            String mantissa = digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
            return sign + mantissa + "e" + (exponent < 0 ? "-" : "+") + (Math.abs(exponent) < 10 ? "0" : "")
                    + Math.abs(exponent);
        }
        String plain = exact.abs().toPlainString();
        return sign + (plain.contains(".") ? plain : plain + ".0");
    }

    private static void string(String s, StringBuilder out) {
        out.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        out.append('"');
    }

    private static int compareCodePoints(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int ca = a.codePointAt(i);
            int cb = b.codePointAt(j);
            if (ca != cb) {
                return Integer.compare(ca, cb);
            }
            i += Character.charCount(ca);
            j += Character.charCount(cb);
        }
        return Integer.compare(a.length() - i, b.length() - j);
    }
}
