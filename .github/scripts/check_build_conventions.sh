#!/usr/bin/env bash
#
# Build file checks from .agents/rules/packages.md and feature-flags.md.

set -euo pipefail

cd "$(git rev-parse --show-toplevel)"

failed=0

coordinates=$(git ls-files '*.gradle.kts' | xargs grep -nE \
  '\b(api|implementation|compileOnly|runtimeOnly|ksp|[a-zA-Z]+(Api|Implementation|CompileOnly|RuntimeOnly))\(\s*"' || true)
if [ -n "$coordinates" ]; then
  echo "Literal dependency coordinates found. Add them to gradle/libs.versions.toml and use the alias:"
  echo "$coordinates"
  failed=1
fi

defaults=common/src/main/res/xml/remote_config_defaults.xml
if grep -n 'preview_feature_' "$defaults"; then
  echo "Preview feature keys must not have a default in $defaults. A missing key resolves to off."
  failed=1
fi

exit "$failed"
