#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Checks that every tracked source file carries an SPDX-License-Identifier line in its first
# five lines (COD-014). JSON files cannot hold a comment and are not checked. Left out: the
# Maven wrapper, which keeps its own Apache license header, and the generated configuration
# reference of the docs.
# Exits 1 and names every file without the line.
#
# Usage: scripts/check-spdx.sh [repository root]
set -euo pipefail

root="${1:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
cd "$root"

fail=0
while IFS= read -r -d '' f; do
  case "$f" in
    .mvn/wrapper/*|docs/modules/ROOT/partials/config/*) continue ;;
  esac
  if ! grep -q 'SPDX-License-Identifier: ' < <(head -n 5 -- "$f"); then
    echo "missing SPDX-License-Identifier: $f"
    fail=1
  fi
done < <(git ls-files -z -- '*.java' '*.sql' '*.yml' '*.yaml' '*.sh' '*.properties' '*.py' \
  '*.go' '*.xml' '*.feature' '*.adoc' '*go.mod')

if [ "$fail" -eq 0 ]; then
  echo "check-spdx: every file carries an SPDX-License-Identifier"
fi
exit "$fail"
