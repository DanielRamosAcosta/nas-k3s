#!/usr/bin/env bash
# Installs a CLI from its GitHub release into ~/.local/bin, after checking the archive against the
# checksums published with it.
#
#   scripts/ci-install.sh <owner/repo> <tag> <asset> <binary>
set -euo pipefail

repo="$1"
tag="$2"
asset="$3"
binary="$4"

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

gh release download "$tag" --repo "$repo" --dir "$work" \
  --pattern "$asset" --pattern '*[Cc][Hh][Ee][Cc][Kk][Ss][Uu][Mm][Ss]*'
(cd "$work" && grep -h " $asset\$" -- *[Cc][Hh][Ee][Cc][Kk][Ss][Uu][Mm][Ss]* | sha256sum --check --strict)

mkdir -p "$HOME/.local/bin"
tar -xzf "$work/$asset" -C "$work" "$binary"
install -m 0755 "$work/$binary" "$HOME/.local/bin/$binary"
echo "$HOME/.local/bin" >>"${GITHUB_PATH:-/dev/null}"
