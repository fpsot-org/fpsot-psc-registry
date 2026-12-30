# SPDX-License-Identifier: Apache-2.0
"""Checks the feature files of the reference assembly with the official Gherkin parser.

Usage: python3 -I scripts/check-gherkin.py [FEATURES_DIR]

FEATURES_DIR holds en/ and fr/, by default app/src/test/resources/features. It needs the
gherkin-official package. The checks:

- every file parses with the official parser, in the language that its header names;
- every English file has a French twin of the same name, and the reverse (TST-031);
- the twins hold the same scenarios in the same order, each with the same tags and the same
  quoted values (TST-032, TST-036), and every scenario carries a rule tag (CAP-901).
"""
import pathlib
import re
import sys

from gherkin.parser import Parser
from gherkin.token_scanner import TokenScanner

QUOTED = re.compile(r'"([^"]*)"')
RULE_TAG = re.compile(r"^@((CAP|REG|TST)-[0-9]{3}|[a-z0-9-]+-[0-9]{3})$")
failures = []


def scenarios(children):
    for child in children:
        if "scenario" in child:
            yield child["scenario"]
        elif "rule" in child:
            yield from scenarios(child["rule"]["children"])


def summary(path, lang):
    text = path.read_text(encoding="utf-8")
    try:
        doc = Parser().parse(TokenScanner(text))
    except Exception as exc:  # the parser raises its own composite errors
        failures.append(f"{path}: does not parse: {exc}")
        return None
    feature = doc.get("feature")
    if feature is None:
        failures.append(f"{path}: holds no feature")
        return None
    if feature["language"] != lang:
        failures.append(f"{path}: language {feature['language']}, expected {lang}")
    rows = []
    for s in scenarios(feature["children"]):
        tags = sorted(t["name"] for t in s["tags"])
        if not any(RULE_TAG.match(t) for t in tags):
            failures.append(f"{path}:{s['location']['line']}: scenario without a rule tag (CAP-901)")
        quoted = [q for step in s["steps"] for q in QUOTED.findall(step["text"])]
        rows.append((s["location"]["line"], tags, quoted))
    return rows


def main(argv):
    root = pathlib.Path(argv[1] if len(argv) > 1 else "app/src/test/resources/features")
    en = {p.name for p in (root / "en").glob("*.feature")}
    fr = {p.name for p in (root / "fr").glob("*.feature")}
    if not en:
        failures.append(f"{root}/en: no feature file")
    for name in sorted(en ^ fr):
        failures.append(f"{name}: no twin in {'fr' if name in en else 'en'} (TST-031)")
    for name in sorted(en & fr):
        before = len(failures)
        a = summary(root / "en" / name, "en")
        b = summary(root / "fr" / name, "fr")
        if a is None or b is None:
            continue
        if len(a) != len(b):
            failures.append(f"{name}: {len(a)} scenarios in en, {len(b)} in fr (TST-031)")
            continue
        for (la, ta, qa), (lb, tb, qb) in zip(a, b):
            if ta != tb:
                failures.append(f"{name}: en line {la} tags {ta}, fr line {lb} tags {tb} (TST-032)")
            if qa != qb:
                failures.append(f"{name}: en line {la} quotes {qa}, fr line {lb} quotes {qb} (TST-036)")
        if len(failures) == before:
            print(f"ok: {name}, {len(a)} scenarios in en and fr")
    for f in failures:
        print(f"FAIL: {f}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
