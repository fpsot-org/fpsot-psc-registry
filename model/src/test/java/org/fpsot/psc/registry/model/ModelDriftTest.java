// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Checks that the Java types of this package match the LinkML copies under {@code model/}.
 *
 * <p>
 * Each LinkML class maps to a record, or to an interface when it is abstract, a mixin or the parent of
 * another class. Its components, or the accessors of the interface, carry the slot names, with the slots
 * inherited through {@code is_a} and {@code mixins}. A class with {@code extra_slots} adds one component,
 * {@code extra}, for the other members. The class {@code Any} maps to {@link Object}. Each enumeration
 * maps to a Java enum whose {@code code()} gives the permissible value.
 */
class ModelDriftTest {

    private static final String PACKAGE = "org.fpsot.psc.registry.model";
    private static final List<String> FILES = List.of(
            "registry.yaml", "pleasure-craft.yaml", "imports/party.yaml", "imports/data-types.yaml");
    private static final String EXTRA = "extra";

    private static final Map<String, Map<String, Object>> CLASSES = new LinkedHashMap<>();
    private static final Map<String, Map<String, Object>> SLOTS = new LinkedHashMap<>();
    private static final Map<String, Map<String, Object>> ENUMS = new LinkedHashMap<>();
    private static final Map<String, Map<String, Object>> TYPES = new LinkedHashMap<>();

    static {
        Path dir = Path.of(System.getProperty("basedir", "."), "model");
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
        for (String file : FILES) {
            try (InputStream in = Files.newInputStream(dir.resolve(file))) {
                Map<String, Object> schema = map(yaml.load(in));
                putAll(CLASSES, schema.get("classes"));
                putAll(SLOTS, schema.get("slots"));
                putAll(ENUMS, schema.get("enums"));
                putAll(TYPES, schema.get("types"));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + dir.resolve(file), e);
            }
        }
    }

    @TestFactory
    Stream<DynamicTest> everyClassHasItsJavaType() {
        return CLASSES.keySet().stream()
                .filter(name -> !name.equals("Any"))
                .map(name -> DynamicTest.dynamicTest("class " + name, () -> checkClass(name)));
    }

    @TestFactory
    Stream<DynamicTest> everyEnumHasItsJavaEnum() {
        return ENUMS.keySet().stream()
                .map(name -> DynamicTest.dynamicTest("enum " + name, () -> checkEnum(name)));
    }

    @Test
    void everyJavaTypeHasItsLinkmlElement() throws URISyntaxException, IOException {
        Path classes = Path.of(ModelDriftTest.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .getParent().resolve("classes").resolve(PACKAGE.replace('.', '/'));
        Set<String> unknown = new TreeSet<>();
        try (Stream<Path> files = Files.list(classes)) {
            files.map(p -> p.getFileName().toString())
                    .filter(f -> f.endsWith(".class") && !f.contains("$") && !f.equals("package-info.class"))
                    .map(f -> f.substring(0, f.length() - ".class".length()))
                    .filter(n -> !CLASSES.containsKey(n) && !ENUMS.containsKey(n))
                    .forEach(unknown::add);
        }
        assertEquals(Set.of(), unknown, "Java types with no LinkML class or enumeration");
    }

    private static void checkClass(String name) throws ClassNotFoundException {
        Class<?> type = Class.forName(PACKAGE + "." + name);
        Map<String, Map<String, Object>> slots = slots(name);
        Map<String, String> expected = new TreeMap<>();
        slots.forEach((slot, def) -> expected.put(slot, javaType(def)));
        boolean extra = ancestors(name).stream().anyMatch(c -> CLASSES.get(c).get("extra_slots") != null);
        Map<String, String> actual = new TreeMap<>();
        if (isInterface(name)) {
            assertTrue(type.isInterface(), name + " must be an interface: it is abstract, a mixin or a parent");
            for (Method m : type.getMethods()) {
                if (Modifier.isAbstract(m.getModifiers()) && m.getParameterCount() == 0) {
                    actual.put(m.getName(), m.getGenericReturnType().getTypeName());
                }
            }
        } else {
            assertTrue(type.isRecord(), name + " must be a record");
            for (RecordComponent c : type.getRecordComponents()) {
                actual.put(c.getName(), c.getGenericType().getTypeName());
            }
        }
        if (extra) {
            String map = actual.remove(EXTRA);
            assertTrue(map != null && map.startsWith("java.util.Map<java.lang.String, "),
                    name + " has extra_slots, so it needs a component " + EXTRA + " of type Map, found " + map);
        }
        assertEquals(expected.keySet(), actual.keySet(), "slot names of " + name);
        assertEquals(expected, actual, "slot types of " + name);
        for (String parent : parents(name)) {
            assertTrue(Class.forName(PACKAGE + "." + parent).isAssignableFrom(type), name + " must extend " + parent);
        }
    }

    private static void checkEnum(String name) throws ReflectiveOperationException {
        Class<?> type = Class.forName(PACKAGE + "." + name);
        assertTrue(type.isEnum(), name + " must be an enum");
        Set<String> expected = new TreeSet<>(map(ENUMS.get(name).get("permissible_values")).keySet());
        Set<String> actual = new TreeSet<>();
        Method code = type.getMethod("code");
        for (Object constant : type.getEnumConstants()) {
            String value = (String) code.invoke(constant);
            actual.add(value);
            assertEquals(value.toUpperCase(Locale.ROOT).replace('-', '_'), ((Enum<?>) constant).name(),
                    "constant name of " + name + " value " + value);
        }
        assertEquals(expected, actual, "permissible values of " + name);
    }

    /** The class, then its is_a chain and mixins, breadth first. */
    private static List<String> ancestors(String name) {
        List<String> out = new ArrayList<>();
        List<String> todo = new ArrayList<>(List.of(name));
        while (!todo.isEmpty()) {
            String c = todo.remove(0);
            if (out.contains(c) || !CLASSES.containsKey(c)) {
                continue;
            }
            out.add(c);
            todo.addAll(parents(c));
        }
        return out;
    }

    private static List<String> parents(String name) {
        Map<String, Object> spec = CLASSES.get(name);
        List<String> out = new ArrayList<>();
        if (spec.get("is_a") != null) {
            out.add((String) spec.get("is_a"));
        }
        out.addAll(strings(spec.get("mixins")));
        return out;
    }

    /** The slots of a class with their definitions; slot_usage changes all but the range. */
    private static Map<String, Map<String, Object>> slots(String name) {
        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();
        List<String> chain = ancestors(name);
        for (int i = chain.size() - 1; i >= 0; i--) {
            Map<String, Object> spec = CLASSES.get(chain.get(i));
            for (String slot : strings(spec.get("slots"))) {
                merged.put(slot, new LinkedHashMap<>(SLOTS.getOrDefault(slot, Map.of())));
            }
            map(spec.get("attributes")).forEach((slot, def) -> merged.put(slot, new LinkedHashMap<>(map(def))));
            map(spec.get("slot_usage")).forEach((slot, usage) -> {
                Map<String, Object> def = merged.computeIfAbsent(slot, s -> new LinkedHashMap<>());
                map(usage).forEach((k, v) -> {
                    if (!k.equals("range")) {
                        def.put(k, v);
                    }
                });
            });
        }
        return merged;
    }

    private static boolean isInterface(String name) {
        Map<String, Object> spec = CLASSES.get(name);
        return Boolean.TRUE.equals(spec.get("abstract")) || Boolean.TRUE.equals(spec.get("mixin"))
                || CLASSES.values().stream().anyMatch(c -> name.equals(c.get("is_a")));
    }

    private static String javaType(Map<String, Object> slot) {
        String element = elementType(String.valueOf(slot.getOrDefault("range", "string")), slot);
        if (Boolean.TRUE.equals(slot.get("multivalued"))) {
            return "java.util.List<" + boxed(element) + ">";
        }
        boolean required = Boolean.TRUE.equals(slot.get("required")) || Boolean.TRUE.equals(slot.get("identifier"));
        return required ? element : boxed(element);
    }

    private static String elementType(String range, Map<String, Object> slot) {
        if (ENUMS.containsKey(range)) {
            return PACKAGE + "." + range;
        }
        if (range.equals("Any")) {
            return "java.lang.Object";
        }
        if (CLASSES.containsKey(range)) {
            boolean inlined = Boolean.TRUE.equals(slot.get("inlined")) || Boolean.TRUE.equals(slot.get("inlined_as_list"));
            Map<String, Object> id = slots(range).values().stream()
                    .filter(d -> Boolean.TRUE.equals(d.get("identifier"))).findFirst().orElse(null);
            if (id != null && !inlined) {
                return elementType(String.valueOf(id.getOrDefault("range", "string")), id);
            }
            return PACKAGE + "." + range;
        }
        String t = range;
        while (TYPES.containsKey(t)) {
            if (t.equals("Duration")) {
                return "java.time.Period";
            }
            t = String.valueOf(TYPES.get(t).get("typeof"));
        }
        return switch (t) {
            case "string", "uri", "uriorcurie" -> "java.lang.String";
            case "integer" -> "long";
            case "boolean" -> "boolean";
            case "double", "float" -> "double";
            case "date" -> "java.time.LocalDate";
            case "datetime" -> "java.time.Instant";
            default -> fail("no Java type for the LinkML range " + range);
        };
    }

    private static String boxed(String type) {
        return switch (type) {
            case "long" -> "java.lang.Long";
            case "boolean" -> "java.lang.Boolean";
            case "double" -> "java.lang.Double";
            default -> type;
        };
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        if (value == null) {
            return Map.of();
        }
        Map<String, Object> out = new LinkedHashMap<>();
        ((Map<Object, Object>) value).forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }

    private static void putAll(Map<String, Map<String, Object>> target, Object section) {
        map(section).forEach((k, v) -> target.put(k, map(v)));
    }

    private static List<String> strings(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof List<?> list) {
            list.forEach(v -> out.add(String.valueOf(v)));
        }
        return new ArrayList<>(new LinkedHashSet<>(out));
    }
}
