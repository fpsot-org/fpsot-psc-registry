#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
# Runs the unmodified checker of the registry specification, and its mutation cases, on an export
# of the reference assembly in the layout of examples/pleasure-craft (REG-006, REG-108, TST-044).
#
# Usage: scripts/run-conformance.sh EXPORT_DIR
#
# It takes the files that the checker reads from the specification at a pinned commit, checks
# their SHA-256, puts the export in place of examples/pleasure-craft, then runs check-examples.py
# and test-examples.sh with python3 -I. By default the files come from GitHub. When
# FPSOT_SPEC_REGISTRY names a local clone of the specification, they come from its Git history.
# The checker needs Python 3 and PyYAML.
set -euo pipefail

export_dir=$(cd "${1:?usage: scripts/run-conformance.sh EXPORT_DIR}" && pwd)
root=$(cd "$(dirname "$0")/.." && pwd)
# The commit of the tag v0.2.0 of fpsot-org/fpsot-spec-registry.
commit=becbbddc84d9862863d4c7833b23acdd86f4dbbd
base="https://raw.githubusercontent.com/fpsot-org/fpsot-spec-registry/$commit"
work="${CONFORMANCE_WORK:-$root/app/target/conformance-tools}"

rm -rf "$work"
mkdir -p "$work/spec"
sums="$work/SHA256SUMS"
cat >"$sums" <<'SUMS'
73cc38a5d09bb50d6bf0dee70261a752663c7156d4f70dac48b2b5e45f0c38d9  examples/check-examples.py
80d9057a61ef4f847f8eb55d884e26c42b2f2877c4b1c2a8838b42e28527f07e  examples/test-examples.sh
a78519e9373999e6e931f28dd0d5b9007d790e761c0fab339ca22f72f7185f30  model/registry.yaml
0447bbf25bfe216f30890846ad46a5a7923a449c9ccb4d6f283ee47b464f0db3  model/pleasure-craft.yaml
376d61212177a31e3bcb219aa8cbd4f2b7285ee517d80442fb71c7f2c07e87b5  model/imports/data-types.yaml
85af74b48a076aee4afafb68267e0232208a440c6ec5b6724b8a5a7099685dc2  model/imports/party.yaml
376d61212177a31e3bcb219aa8cbd4f2b7285ee517d80442fb71c7f2c07e87b5  model/imports/imports/data-types.yaml
4ffd4b9e27506f3a4403144ea69f1ca01e54e3c8a366e53ce0cd9e9c85b79da4  packs/pleasure-craft.yaml
ad5d99dfbdde245a8a22e4680cb8ef239a914cfb4b514d83b91218a14aaf1752  profiles/core.yaml
fb9863eced0fb6187bcc2d70434f460c0f360d12034b932e2f6f4c5561ad41f9  profiles/ca-federal.yaml
ef7d14896e69896e9649ef507955ec05dd714bae35948a57b513759e5c2517a1  profiles/ca-qc.yaml
a30de08b1b1662919de1ea59cc52e60f0967a42dedadf86471c921983e892b83  registry/events/org.fpsot.registry.filing.recorded.schema.json
b6d9225b9335ee2dc7c08270d095f7a66603b63bd63164482c8a46d0a9694924  registry/events/org.fpsot.registry.state.changed.schema.json
7c33b93f20a1685870647295ffd47eeabaec2dfeeb3388c54f4485241f54e2a3  examples/ca-qc/beneficiary-views.json
3b645e00b14313523ab4e0046090365a5162bd41f6908ddd1eb0f5059bff1059  examples/holder-declaration/catalog.yaml
1bbfd140f07684cf56be5d95bf2856bf8da99395bed0729fa41a46b240527d05  examples/holder-declaration/entitlement.json
f1858171b500136490d315e6fd0e762ddc0081e9bcfbc8ec9b803a044df41e81  examples/holder-declaration/filings/works-started.json
317081a33913ebfbdeee0e2845e923a86efa6f6c54cacfa84a73180eed298130  examples/features/en/pleasure-craft-license.feature
0b6add0cb987e8bf7cae2a0ab3d7392f6222f9b3628aa737d71fa6652d69cff4  examples/features/fr/pleasure-craft-license.feature
SUMS

while read -r _ path; do
  mkdir -p "$work/spec/$(dirname "$path")"
  if [ -n "${FPSOT_SPEC_REGISTRY:-}" ]; then
    git -C "$FPSOT_SPEC_REGISTRY" show "$commit:$path" >"$work/spec/$path"
  else
    curl -fsSL --retry 3 -o "$work/spec/$path" "$base/$path"
  fi
done <"$sums"
(cd "$work/spec" && sha256sum --quiet --strict -c "$sums")
echo "ok: the files of the specification match commit $commit"

mkdir -p "$work/spec/examples/pleasure-craft"
cp -R "$export_dir/." "$work/spec/examples/pleasure-craft/"

echo "== check-examples.py on the export"
python3 -I "$work/spec/examples/check-examples.py" "$work/spec"
echo "ok: the export passes the checker"
echo "== test-examples.sh: each broken copy of the export must fail for its reason"
bash "$work/spec/examples/test-examples.sh"
