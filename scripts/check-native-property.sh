#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Checks the native declaration of every POM of the reactor (CAP-603).
# A module POM passes when its own <properties> holds exactly one of
# <fpsot.native.since> or <fpsot.native>jvm-only</fpsot.native>.
# The root POM passes when it holds neither, since Maven properties inherit.
# Exits 1 and names every offending POM.
#
# Usage: scripts/check-native-property.sh [repository root]
# Needs xmllint (libxml2).

set -euo pipefail

root="${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$root"

if ! command -v xmllint >/dev/null 2>&1; then
  echo "check-native-property: xmllint is required" >&2
  exit 2
fi

# Counts the nodes that an XPath expression selects in a POM.
count() {
  # A parse error is fatal: xmllint prints it on stderr and the script stops.
  if ! xmllint --xpath "count($2)" "$1"; then
    echo "check-native-property: cannot read $1" >&2
    exit 2
  fi
}

project="/*[local-name()='project']"
props="$project/*[local-name()='properties']"
since="*[local-name()='fpsot.native.since']"
native="*[local-name()='fpsot.native']"

failed=0

# The root POM: no declaration anywhere, profiles included.
if [[ ! -f pom.xml ]]; then
  echo "check-native-property: no pom.xml in $root" >&2
  exit 2
fi
root_hits=$(count pom.xml "//$since | //$native")
if [[ "$root_hits" != "0" ]]; then
  echo "FAIL pom.xml: the root POM declares a native property; move it to each module POM"
  failed=1
fi

# Every other POM, outside build output and scratch directories.
while IFS= read -r -d '' pom; do
  pom="${pom#./}"
  n_since=$(count "$pom" "$props/$since")
  n_jvm=$(count "$pom" "${props}/${native}[normalize-space(.)='jvm-only']")
  n_native=$(count "$pom" "$props/$native")
  if [[ "$n_native" != "$n_jvm" ]]; then
    echo "FAIL $pom: fpsot.native must be jvm-only"
    failed=1
  elif [[ $((n_since + n_jvm)) -ne 1 ]]; then
    echo "FAIL $pom: declare exactly one of fpsot.native.since or fpsot.native=jvm-only (found $((n_since + n_jvm)))"
    failed=1
  fi
done < <(find . \( -name target -o -name .git -o -name .superpowers -o -name node_modules -o -name testdata \) -prune \
  -o -name pom.xml ! -path ./pom.xml -print0 | sort -z)

if [[ "$failed" -ne 0 ]]; then
  exit 1
fi
echo "check-native-property: every POM passes"
