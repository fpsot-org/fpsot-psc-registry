#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Tests the LinkML copies of this module:
#   - the four schemas under model/ pass linkml-lint, which validates them against the LinkML
#     metamodel; warnings are reported but do not fail;
#   - the copy of the data types model that party.yaml imports from its own folder is the same
#     file as the one that registry.yaml imports;
#   - the Java sources under src/main/java match a fresh run of generate.py --check;
#   - each JSON fixture of the pleasure craft example passes linkml-validate against its class,
#     as the registry specification's examples/test-examples.sh pairs them: filings/*.json are
#     Filing, chain, log, snapshots and views are RegistryContainer, parties is PartyContainer.
# salts.json and events/*.json are not LinkML data: the salts stand apart from the model and the
# events follow JSON Schemas of the specification, so this script does not validate them.
#
# Environment: PYTHON, with PyYAML (default python3); LINKML_BIN, the folder that holds linkml-lint and linkml-validate
# (default $HOME/.local/share/linkml-venv/bin).
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
bin="${LINKML_BIN:-$HOME/.local/share/linkml-venv/bin}"
schema="$here/model/pleasure-craft.yaml"
fixtures="$here/src/test/resources/fixtures/pleasure-craft"
fail=0

for tool in linkml-lint linkml-validate; do
  if [ ! -x "$bin/$tool" ]; then
    echo "FAIL: $bin/$tool not found; set LINKML_BIN to the folder of the LinkML tools" >&2
    exit 2
  fi
done

for f in registry.yaml pleasure-craft.yaml imports/party.yaml imports/data-types.yaml; do
  if out=$("$bin/linkml-lint" --ignore-warnings "$here/model/$f" 2>&1); then
    echo "ok: linkml-lint model/$f"
  else
    echo "FAIL: linkml-lint model/$f:"; echo "$out" | tail -5; fail=1
  fi
done

if ! cmp -s "$here/model/imports/data-types.yaml" "$here/model/imports/imports/data-types.yaml"; then
  echo "FAIL: model/imports/imports/data-types.yaml differs from model/imports/data-types.yaml"; fail=1
fi

if out=$("${PYTHON:-python3}" -I "$here/generate.py" --check 2>&1); then
  echo "ok: the Java sources match generate.py"
else
  echo "FAIL: generate.py --check:"; echo "$out" | head -10; fail=1
fi

validate() { # class file
  local out
  if out=$("$bin/linkml-validate" -s "$schema" -C "$1" "$2" 2>&1); then
    echo "ok: $1 ${2#"$here"/}"
  else
    echo "FAIL: linkml-validate $1 ${2#"$here"/}:"; echo "$out" | head -5; fail=1
  fi
}

shopt -s nullglob
filings=("$fixtures"/filings/*.json)
if [ ${#filings[@]} -eq 0 ]; then
  echo "FAIL: no filing fixture under ${fixtures#"$here"/}/filings"; fail=1
fi
for f in "${filings[@]}"; do validate Filing "$f"; done
for f in chain log snapshots views; do validate RegistryContainer "$fixtures/$f.json"; done
validate PartyContainer "$fixtures/parties.json"

if [ $fail -eq 0 ]; then echo "PASS"; else echo "FAIL"; fi
exit $fail
