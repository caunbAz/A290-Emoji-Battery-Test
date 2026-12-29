#!/usr/bin/env bash
# Installs git hooks:
#   ./ci/install-hooks.sh
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

chmod +x "$ROOT_DIR/.githooks/pre-commit" "$ROOT_DIR/ci/checker.sh"
git -C "$ROOT_DIR" config core.hooksPath .githooks

echo "✅ Git hooks installed (core.hooksPath -> .githooks)"
echo "   The CI checker will now run automatically before every commit."
