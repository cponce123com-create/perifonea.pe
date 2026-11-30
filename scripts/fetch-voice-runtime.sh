#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p app/libs
case "${1:-legacy}" in
  legacy) version=1.12.20; hash=e3905b1258b577d8d374db798618602ceaaff5805cbf9b356ab25267cd98144d ;;
  --route-a) version=2.0.2; hash=6420cfb86c2ef8462dadd77b2202b7430487bdfb2bc715e9ce2864871209a80e ;;
  *) echo "Unknown runtime option" >&2; exit 2 ;;
esac
file=app/libs/sherpa-onnx-$version.aar
if [[ -f "$file" ]] && echo "$hash  $file" | sha256sum -c --status; then exit 0; fi
tmp="$file.part"
trap 'rm -f "$tmp"' EXIT
curl --fail --location --proto '=https' --proto-redir '=https' --retry 3 --connect-timeout 20 --max-time 300 -o "$tmp" "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$version/sherpa-onnx-$version.aar"
echo "$hash  $tmp" | sha256sum -c -
mv "$tmp" "$file"
