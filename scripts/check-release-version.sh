#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Checks the release metadata of .github/project.yml against the POMs (CAP-700, COD-021):
#   - release.current-version is X.Y.Z, without -SNAPSHOT;
#   - release.next-version is X.Y.Z-SNAPSHOT and comes after the current version;
#   - every POM of the reactor has the current version, as its own or its parent's version;
#   - CHANGELOG.md has a section for the current version.
# Prints the version on the last line, so a workflow can read it.
#
# Usage: scripts/check-release-version.sh [repository root]
# Needs xmllint (libxml2) and git.
set -euo pipefail

root="${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$root"

value() { # key
  sed -n "s/^[[:space:]]*$1:[[:space:]]*\"\{0,1\}\([^\"[:space:]]*\)\"\{0,1\}[[:space:]]*$/\1/p" .github/project.yml
}
current="$(value current-version)"
next="$(value next-version)"
fail=0

if ! [[ "$current" =~ ^([0-9]+)\.([0-9]+)\.([0-9]+)$ ]]; then
  echo "release.current-version '$current' is not X.Y.Z (a release never carries -SNAPSHOT)"
  exit 1
fi
if ! [[ "$next" =~ ^[0-9]+\.[0-9]+\.[0-9]+-SNAPSHOT$ ]]; then
  echo "release.next-version '$next' is not X.Y.Z-SNAPSHOT"; fail=1
elif [ "$(printf '%s\n%s\n' "$current" "${next%-SNAPSHOT}" | sort -V | head -n 1)" != "$current" ] \
  || [ "$current" = "${next%-SNAPSHOT}" ]; then
  echo "release.next-version $next does not come after $current"; fail=1
fi

while IFS= read -r pom; do
  v="$(xmllint --xpath 'string(/*[local-name()="project"]/*[local-name()="version"])' "$pom")"
  if [ -z "$v" ]; then
    v="$(xmllint --xpath 'string(/*[local-name()="project"]/*[local-name()="parent"]/*[local-name()="version"])' "$pom")"
  fi
  if [ "$v" != "$current" ]; then
    echo "$pom has version $v, not $current"; fail=1
  fi
done < <(git ls-files '*pom.xml' | grep -v '/testdata/')

if ! grep -qE "^## \[?$current\]?" CHANGELOG.md; then
  echo "CHANGELOG.md has no section for $current"; fail=1
fi

if [ "$fail" -ne 0 ]; then
  exit 1
fi
echo "$current"
