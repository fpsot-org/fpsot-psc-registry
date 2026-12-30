# SPDX-License-Identifier: Apache-2.0
"""Checks the module matrix of the READMEs and the publiccode.yml of the registry capability.

Usage: python3 -I scripts/check-matrix.py [ROOT]

ROOT is the repository root, by default the parent of this folder. Adapted from the module-matrix
and publiccode.yml checks of examples/check-examples.py in the FPSOT capability specification.
It needs the Python standard library and PyYAML.

Every failure names the rule it breaks. The checks:

- README matrix: README.md and README.fr.md each hold a module matrix; each row names a module of
  the reactor and gives the native value of its POM, from fpsot.native.since or
  fpsot.native=jvm-only (CAP-603, CAP-800); every published module has a row.
- publiccode.yml: softwareType library, a maintenance type, en and fr (CAP-805).
"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

import yaml

CAPABILITY_ID = "registry"
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
JVM_ONLY = {"README.md": "JVM only", "README.fr.md": "JVM seulement"}
ROW = re.compile(r"^\|\s*(\w+)\s*\|\s*`([^`]+)`\s*\|\s*(\w+)\s*\|\s*([^|]+?)\s*\|$", re.M)

failures = []


def fail(message):
    failures.append(message)


def text(element, path):
    found = element.find(path, NS) if element is not None else None
    return found.text.strip() if found is not None and found.text else None


def reactor(root):
    """Returns the module folders of the root POM, its profiles included."""
    pom = ET.parse(root / "pom.xml").getroot()
    folders = [m.text.strip() for m in pom.iterfind(".//m:modules/m:module", NS)]
    return [root / folder for folder in folders]


def modules(root):
    """Maps each artifact of the reactor to its native value and whether it is published."""
    found = {}
    for folder in reactor(root):
        pom = ET.parse(folder / "pom.xml").getroot()
        artifact = text(pom, "m:artifactId")
        props = pom.find("m:properties", NS)
        since = text(props, "m:fpsot.native.since")
        published = text(props, "m:maven.deploy.skip") != "true"
        found[artifact] = (since if since else None, published)
    return found


def check_readme(path, found):
    if not path.is_file():
        fail(f"{path.name} is missing (CAP-800)")
        return
    rows = ROW.findall(path.read_text(encoding="utf-8"))
    if not rows:
        fail(f"{path.name} holds no module matrix (CAP-800)")
        return
    listed = set()
    for _, artifact, _, native in rows:
        listed.add(artifact)
        if artifact not in found:
            fail(f"{path.name} lists {artifact}, which no POM of the reactor declares (CAP-800)")
            continue
        since, _ = found[artifact]
        want = since if since else JVM_ONLY[path.name]
        if native != want:
            fail(f"{path.name} gives {artifact} the native value {native}, but its POM says {want} (CAP-603, CAP-800)")
    for artifact, (_, published) in sorted(found.items()):
        if published and artifact.startswith(f"fpsot-psc-{CAPABILITY_ID}-") and artifact not in listed:
            fail(f"{path.name} has no row for the published module {artifact} (CAP-800)")


def check_publiccode(path):
    if not path.is_file():
        fail("publiccode.yml is missing (CAP-805)")
        return
    try:
        data = yaml.safe_load(path.read_text(encoding="utf-8"))
    except yaml.YAMLError as error:
        fail(f"publiccode.yml is not YAML: {error}")
        return
    if not isinstance(data, dict):
        fail("publiccode.yml holds no mapping (CAP-805)")
        return
    if data.get("softwareType") != "library":
        fail("publiccode.yml: softwareType must be library for a capability (CAP-805)")
    if not (data.get("maintenance") or {}).get("type"):
        fail("publiccode.yml: maintenance/type is missing (CAP-805)")
    languages = (data.get("localisation") or {}).get("availableLanguages") or []
    if "en" not in languages or "fr" not in languages:
        fail("publiccode.yml: availableLanguages must hold en and fr (CAP-805)")


def main():
    root = pathlib.Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parent.parent
    found = modules(root)
    for name in JVM_ONLY:
        check_readme(root / name, found)
    check_publiccode(root / "publiccode.yml")
    for message in failures:
        print(f"FAIL: {message}")
    if failures:
        return 1
    print(f"ok: the module matrices and publiccode.yml match the {len(found)} POMs of the reactor")
    return 0


if __name__ == "__main__":
    sys.exit(main())
