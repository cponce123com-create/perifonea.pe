#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p app/libs
file=app/libs/sherpa-onnx-1.12.20.aar
hash=e3905b1258b577d8d374db798618602ceaaff5805cbf9b356ab25267cd98144d
if [[ -f "$file" ]] && echo "$hash  $file" | sha256sum -c --status; then exit 0; fi
tmp="$file.part"
trap 'rm -f "$tmp"' EXIT
curl --fail --location --proto '=https' --proto-redir '=https' --retry 3 --connect-timeout 20 --max-time 300 -o "$tmp" https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.12.20/sherpa-onnx-1.12.20.aar
echo "$hash  $tmp" | sha256sum -c -
mv "$tmp" "$file"
