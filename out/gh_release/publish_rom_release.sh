#!/usr/bin/env bash
set -euo pipefail
REL_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO="maximumchar/HyperOS4_CMF"
TAG="v1.0-gate7.20"
TITLE="HyperOS 4 (Gate 7.20) for CMF Phone 1 (Tetris)"

if ! gh auth status >/dev/null 2>&1; then
  echo "[ERROR] GitHub CLI is not authenticated."
  echo "Run: gh auth login   (or: gh auth refresh -h github.com)"
  exit 1
fi

gh release create "$TAG" \
  "$REL_DIR"/HyperOS4_CMF_v1.0_Public.zip.* \
  "$REL_DIR/RELEASE_SHA256SUMS.txt" \
  --repo "$REPO" \
  --title "$TITLE" \
  --notes-file "$REL_DIR/RELEASE_NOTES.md"
echo "Done! Check: https://github.com/$REPO/releases/tag/$TAG"
