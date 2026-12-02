#!/usr/bin/env bash
#
# A change to the fields of the cached User model must bump KEY_VERSION in DefaultSessionManager,
# or old cached profiles fail to decode. See "Cached user profile" in .agents/rules/persistence.md.
#
# Usage: check_session_key_version.sh <base-ref> [<head-ref>]

set -euo pipefail

base=$1
head=${2:-HEAD}

model=common/src/main/java/tv/trakt/trakt/common/model/User.kt
manager=common/src/main/java/tv/trakt/trakt/common/auth/session/DefaultSessionManager.kt

fields=$(git diff "$base...$head" -- "$model" | grep -E '^[+-]\s+val \w+: .*,$' || true)
if [ -z "$fields" ]; then
  exit 0
fi

if git diff "$base...$head" -- "$manager" | grep -qE '^\+.*KEY_VERSION = '; then
  exit 0
fi

echo "::error::User fields changed without a KEY_VERSION bump in DefaultSessionManager.kt:"
echo "$fields"
exit 1
