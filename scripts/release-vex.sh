#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
#
# Writes the OpenVEX document of a release (CAP-701, CAP-705). The release states that no known
# vulnerability affects it, so the document holds no statement; a later document of the same
# release adds one statement per vulnerability found, with a higher version.
#
# Usage: scripts/release-vex.sh VERSION OUTPUT [TIMESTAMP]
#   VERSION    the released version, such as 0.1.0
#   OUTPUT     the file to write
#   TIMESTAMP  RFC 3339 UTC time of the release (default: now)
# Needs jq.
set -euo pipefail

version="${1:?usage: scripts/release-vex.sh VERSION OUTPUT [TIMESTAMP]}"
out="${2:?usage: scripts/release-vex.sh VERSION OUTPUT [TIMESTAMP]}"
when="${3:-$(date -u +%Y-%m-%dT%H:%M:%SZ)}"

if ! [[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "release-vex: '$version' is not a release version X.Y.Z" >&2
  exit 2
fi
if ! [[ "$when" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$ ]]; then
  echo "release-vex: '$when' is not an RFC 3339 UTC time" >&2
  exit 2
fi

repo="https://github.com/fpsot-org/fpsot-psc-registry"
jq -n --arg id "$repo/releases/download/v$version/fpsot-psc-registry-$version.openvex.json" \
  --arg when "$when" '{
    "@context": "https://openvex.dev/ns/v0.2.0",
    "@id": $id,
    "author": "Foundation for Public Sector Open Technology",
    "role": "Document Creator",
    "timestamp": $when,
    "version": 1,
    "statements": []
  }' >"$out"
echo "release-vex: wrote $out"
