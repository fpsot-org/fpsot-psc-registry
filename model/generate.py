# SPDX-License-Identifier: Apache-2.0
"""Writes the Java types of the model module from the LinkML copies under model/model/.

Regenerate:  python3 model/generate.py
Check:       python3 -I model/generate.py --check

The first form rewrites model/src/main/java/org/fpsot/psc/registry/model/. The build then
formats the sources, so run ./mvnw -pl model verify afterwards and commit the result. The
second form writes into model/target/generate-check/ and compares with the committed sources,
ignoring whitespace and the leading stars of comment lines, which the formatter changes. It
exits 1 when a file differs, is missing or is extra. It needs Python 3 and PyYAML only.

Mapping rules:
- Each LinkML class maps to a record named as the class, with one component per slot, named
  as the slot. The slots inherited through is_a and mixins come first, then the own slots.
- A class that is abstract, a mixin or the parent of another class maps to an interface that
  declares its own slots as accessors. An abstract class whose subclasses all sit in its own
  schema file maps to a sealed interface that permits them. The class Any maps to Object.
- A class with extra_slots adds a component extra, a map of the other members, never null.
- Ranges: string, uri and uriorcurie map to String; integer to long; boolean to boolean;
  double and float to double; date to LocalDate; datetime to Instant. A LinkML type maps as its
  typeof chain, except Duration, which maps to Period. A range that is a class with an
  identifier, not inlined, maps to the type of that identifier. An enumeration maps to a Java
  enum named as it, with UPPER_SNAKE constants and code() giving the permissible value.
- A required slot that is not a list uses a primitive when one exists; an optional one uses
  the boxed type. A multivalued slot maps to List, and null becomes an empty list.
- The constructor rejects null for a required slot that is not a list or a primitive.
- A slot_usage that narrows an enumeration keeps the wider enum as the component type. The
  constructor rejects the other constants; when the narrowed enumeration has one value, null
  becomes that value.
"""
import os
import re
import shutil
import sys

import yaml

HERE = os.path.dirname(os.path.abspath(__file__))
PKG = "org.fpsot.psc.registry.model"
REL = os.path.join("src", "main", "java", *PKG.split("."))
FILES = ["registry.yaml", "pleasure-craft.yaml", "imports/party.yaml", "imports/data-types.yaml"]
LABEL = {"registry": "registry model", "pleasure_craft": "pleasure craft model",
         "party": "party model", "data_types": "data types model", "data-types": "data types model"}
BOX = {"long": "Long", "boolean": "Boolean", "double": "Double"}

classes, slots, enums, types, origin, file_of = {}, {}, {}, {}, {}, {}
for f in FILES:
    with open(os.path.join(HERE, "model", f), encoding="utf-8") as stream:
        d = yaml.safe_load(stream)
    src = f"{LABEL[d['name']]}, version {d['version']}"
    for k, v in (d.get("classes") or {}).items():
        classes[k], origin[k], file_of[k] = v or {}, src, f
    for k, v in (d.get("enums") or {}).items():
        enums[k], origin[k] = v or {}, src
    slots.update(d.get("slots") or {})
    types.update(d.get("types") or {})


def parents(c):
    s = classes[c]
    return ([s["is_a"]] if s.get("is_a") else []) + list(s.get("mixins") or [])


def subclasses(c):
    return [k for k, v in classes.items() if v.get("is_a") == c]


def is_interface(c):
    s = classes[c]
    return bool(s.get("abstract") or s.get("mixin")) or bool(subclasses(c))


def is_sealed(c):
    sub = subclasses(c)
    return bool(classes[c].get("abstract")) and bool(sub) and all(file_of[x] == file_of[c] for x in sub)


def own(c):
    s = classes[c]
    out = {n: dict(slots.get(n) or {}) for n in s.get("slots") or []}
    out.update({n: dict(d or {}) for n, d in (s.get("attributes") or {}).items()})
    return out


def all_slots(c):
    """Slots base first, with slot_usage merged except range, and the narrowed ranges apart."""
    out, narrowed = {}, {}
    for p in parents(c):
        o, nr = all_slots(p)
        for k, v in o.items():
            out.setdefault(k, v)
        narrowed.update(nr)
    out.update(own(c))
    for n, u in (classes[c].get("slot_usage") or {}).items():
        d = dict(out.get(n) or {})
        for k, v in (u or {}).items():
            if k == "range":
                narrowed[n] = v
            else:
                d[k] = v
        out[n] = d
    return out, narrowed


def extra_of(c):
    todo, seen = [c], []
    while todo:
        x = todo.pop(0)
        if x in seen:
            continue
        seen.append(x)
        e = classes[x].get("extra_slots")
        if e:
            rng = (e.get("range_expression") or {}).get("range") if isinstance(e, dict) else None
            return "String" if rng == "string" else "Object"
        todo += parents(x)
    return None


def identifier(c):
    return next((d for d in all_slots(c)[0].values() if d.get("identifier")), None)


def inlined(d):
    return bool(d.get("inlined") or d.get("inlined_as_list"))


def element(rng, d, imports):
    if rng in enums:
        return rng
    if rng == "Any":
        return "Object"
    if rng in classes:
        ident = identifier(rng)
        if ident is not None and not inlined(d):
            return element(ident.get("range", "string"), ident, imports)
        return rng
    t = rng
    while t in types:
        if t == "Duration":
            imports.add("java.time.Period")
            return "Period"
        t = types[t]["typeof"]
    if t in ("string", "uri", "uriorcurie"):
        return "String"
    if t == "date":
        imports.add("java.time.LocalDate")
        return "LocalDate"
    if t == "datetime":
        imports.add("java.time.Instant")
        return "Instant"
    return {"integer": "long", "boolean": "boolean", "double": "double", "float": "double"}[t]


def required(d):
    return bool(d.get("required") or d.get("identifier"))


def java_type(d, imports):
    e = element(d.get("range", "string"), d, imports)
    if d.get("multivalued"):
        imports.add("java.util.List")
        return f"List<{BOX.get(e, e)}>"
    return e if required(d) else BOX.get(e, e)


def describe(n, d):
    rng = d.get("range", "string")
    kind = "enumeration" if rng in enums else "class" if rng in classes else "type"
    if kind == "class" and identifier(rng) is not None and not inlined(d):
        text = f"the slot {{@code {n}}}, the identifier of a {{@code {rng}}}"
    else:
        text = f"the slot {{@code {n}}}, of LinkML {kind} {{@code {rng}}}"
    if d.get("multivalued"):
        text += ", a list that is never null"
    elif required(d):
        text += ", required"
    return text


def constant(v):
    return v.upper().replace("-", "_")


def article(word):
    return "an" if word[0] in "AEIOU" else "a"


def source(imports, body):
    head = "// SPDX-License-Identifier: Apache-2.0\npackage " + PKG + ";\n\n"
    for group in ("java.time.", "java.util."):
        names = sorted(i for i in imports if i.startswith(group))
        head += "".join(f"import {i};\n" for i in names)
    return head + ("\n" if imports else "") + body


def interface(c):
    imports = set()
    s = classes[c]
    why = "a mixin" if s.get("mixin") else "abstract" if s.get("abstract") else "the parent of a class of a domain pack"
    doc = f"/**\n * Mirrors the LinkML class {{@code {c}}} of the {origin[c]}.\n *\n * <p>\n * The class is {why}, so it maps to an interface."
    if is_sealed(c):
        doc += " Its subclasses all sit in the same schema file, so the interface is sealed."
    elif not s.get("abstract") and not s.get("mixin"):
        doc += (" It stays open on purpose: a domain pack adds asset kinds in another jar, and readers"
                " dispatch on {@code assetKind}.")
    head = f"public {'sealed ' if is_sealed(c) else ''}interface {c}"
    if parents(c):
        head += " extends " + ", ".join(parents(c))
    if is_sealed(c):
        head += " permits " + ", ".join(subclasses(c))
    members = []
    for n, d in own(c).items():
        t = java_type(d, imports)
        members.append(f"    /**\n     * Returns {describe(n, d)}.\n     *\n     * @return the value\n     */\n    {t} {n}();\n")
    return source(imports, doc + "\n */\n" + head + " {\n" + "\n".join(members) + "}\n")


def record(c):
    imports = set()
    allslots, narrowed = all_slots(c)
    comps, docs, lists, nonnull, checks = [], [], [], [], []
    for n, d in allslots.items():
        t = java_type(d, imports)
        comps.append(f"{t} {n}")
        docs.append(f" * @param {n} {describe(n, d)}")
        if d.get("multivalued"):
            lists.append(n)
        elif required(d) and t not in BOX:
            nonnull.append(n)
    extra = extra_of(c)
    if extra:
        imports.update({"java.util.Map", "java.util.Collections", "java.util.LinkedHashMap"})
        comps.append(f"Map<String, {extra}> extra")
        docs.append(" * @param extra the other members, keyed by name, which the class allows as extra slots")
    for n, rng in narrowed.items():
        base = allslots[n].get("range")
        if not (rng in enums and base in enums and rng != base):
            continue
        allowed = list((enums[rng].get("permissible_values") or {}).keys())
        cond = " && ".join(f"{n} != {base}.{constant(v)}" for v in allowed)
        error = (f"throw new IllegalArgumentException(\"{n} of {article(c)} {c} must be "
                 f"{' or '.join(allowed)}, as {rng} says\");")
        if len(allowed) == 1:
            if n in nonnull:
                nonnull.remove(n)  # null becomes the single value instead
            checks.append(f"        if ({n} == null) {{\n            {n} = {base}.{constant(allowed[0])};\n"
                          f"        }} else if ({cond}) {{\n            {error}\n        }}\n")
        else:
            checks.append(f"        if ({n} != null && {cond}) {{\n            {error}\n        }}\n")
    if nonnull:
        imports.add("java.util.Objects")
    body = (f"/**\n * Mirrors the LinkML class {{@code {c}}} of the {origin[c]}.\n *\n" + "\n".join(docs) + "\n */\n"
            f"public record {c}(" + ", ".join(comps) + ")"
            + (f" implements {', '.join(parents(c))}" if parents(c) else "") + " {\n")
    if lists or extra or checks or nonnull:
        what = []
        if checks:
            what.append("a value outside the narrowed enumeration is rejected")
        if nonnull:
            what.append("a missing required value is rejected")
        if lists:
            what.append("a missing list becomes an empty list")
        if extra:
            what.append("missing extra members become an empty map")
        said = what[0] if len(what) == 1 else ", ".join(what[:-1]) + " and " + what[-1]
        body += f"\n    /**\n     * Creates the record: {said}.\n     */\n    public {c} {{\n"
        body += "".join(checks)
        body += "".join(f"        Objects.requireNonNull({n}, \"{n}\");\n" for n in nonnull)
        body += "".join(f"        {n} = {n} == null ? List.of() : List.copyOf({n});\n" for n in lists)
        if extra:
            body += "        extra = extra == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(extra));\n"
        body += "    }\n"
    return source(imports, body + "}\n")


def enum(e):
    values = list((enums[e].get("permissible_values") or {}).keys())
    consts = ",\n".join(f"    /** The permissible value {{@code {v}}}. */\n    {constant(v)}(\"{v}\")" for v in values)
    return source(set(), (
        f"/**\n * Mirrors the LinkML enumeration {{@code {e}}} of the {origin[e]}.\n */\n"
        f"public enum {e} {{\n{consts};\n\n    private final String code;\n\n"
        f"    {e}(String code) {{\n        this.code = code;\n    }}\n\n"
        "    /**\n     * Returns the permissible value, as the LinkML model writes it.\n     *\n"
        "     * @return the permissible value\n     */\n"
        "    public String code() {\n        return code;\n    }\n\n"
        "    /**\n     * Returns the constant of a permissible value.\n     *\n"
        "     * @param code the permissible value, as the LinkML model writes it\n"
        "     * @return the constant\n"
        f"     * @throws IllegalArgumentException when the value is not one of {{@code {e}}}\n     */\n"
        f"    public static {e} fromCode(String code) {{\n"
        f"        for ({e} value : values()) {{\n            if (value.code.equals(code)) {{\n"
        "                return value;\n            }\n        }\n"
        f"        throw new IllegalArgumentException(\"Not a value of {e}: \" + code);\n    }}\n}}\n"))


PACKAGE_INFO = """// SPDX-License-Identifier: Apache-2.0
/**
 * The data classes of the registry, one per class and enumeration of the LinkML models under
 * {@code model/}. The file {@code model/generate.py} writes them.
 *
 * <p>
 * A class that is abstract, a mixin or the parent of another class maps to an interface; every other
 * class maps to a record. A slot that refers to an entity by its identifier holds the identifier. The
 * string types of the data types model, such as {@code Uuid}, {@code Sha256Digest}, {@code OpaqueId}
 * and {@code SemanticVersion}, map to {@link java.lang.String}; {@code Instant} maps to
 * {@link java.time.Instant} and {@code CalendarDate} to {@link java.time.LocalDate}. The class
 * {@code Any} maps to {@link java.lang.Object}.
 *
 * <p>
 * {@code Duration} maps to {@link java.time.Period}, which holds years, months and days only. The
 * LinkML type also allows time parts, such as {@code PT30M}; the serializer of the runtime module
 * rejects them.
 *
 * <p>
 * {@code ConditionTest} is the name of a LinkML enumeration, the test of a field condition; it is not
 * a unit test.
 */
package """ + PKG + ";\n"


def generate(out):
    files = {"package-info.java": PACKAGE_INFO}
    for c in classes:
        if c != "Any":
            files[c + ".java"] = interface(c) if is_interface(c) else record(c)
    for e in enums:
        files[e + ".java"] = enum(e)
    os.makedirs(out, exist_ok=True)
    for name, text in files.items():
        with open(os.path.join(out, name), "w", encoding="utf-8") as stream:
            stream.write(text)
    return set(files)


def normalized(path):
    with open(path, encoding="utf-8") as stream:
        text = stream.read()
    return re.sub(r"\s+", "", re.sub(r"\n[ \t]*\*(?!/)", " ", text))


def main(argv):
    committed = os.path.join(HERE, REL)
    if argv[1:] == ["--check"]:
        out = os.path.join(HERE, "target", "generate-check")
        shutil.rmtree(out, ignore_errors=True)
        names = generate(out)
        present = {f for f in os.listdir(committed) if f.endswith(".java")}
        bad = sorted(names ^ present)
        bad += sorted(n for n in names & present
                      if normalized(os.path.join(out, n)) != normalized(os.path.join(committed, n)))
        for n in bad:
            print(f"FAIL: {n} differs from model/generate.py; run python3 model/generate.py")
        return 1 if bad else 0
    if argv[1:]:
        print("usage: python3 model/generate.py [--check]", file=sys.stderr)
        return 2
    for f in os.listdir(committed):
        if f.endswith(".java"):
            os.remove(os.path.join(committed, f))
    generate(committed)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
