#!/usr/bin/env bash
set -euo pipefail
REL_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO="maximumchar/HyperOS4_CMF"
TAG="ntcamera-v1.0"
TITLE="Nothing Camera (NTCamera 16.1.00.93.20) Root Module — CMF Phone 1"

if ! gh auth status >/dev/null 2>&1; then
  echo "[ERROR] GitHub CLI is not authenticated."
  echo "Run: gh auth login   (or: gh auth refresh -h github.com)"
  exit 1
fi

gh release create "$TAG" \
  "$REL_DIR/NTCamera_CMF_Phone1_v1.0.zip" \
  --repo "$REPO" \
  --title "$TITLE" \
  --notes-file "$REL_DIR/NTCAMERA_RELEASE_NOTES.md"
echo "Done! Check: https://github.com/$REPO/releases/tag/$TAG"
