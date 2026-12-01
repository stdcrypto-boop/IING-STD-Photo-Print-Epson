#!/usr/bin/env bash
set -euo pipefail
src="$1"
cc="$2"
output="$3"
shift 3
cpp="$(cd "$(dirname "$0")/../app/src/main/cpp" && pwd)"
mkdir -p "$(dirname "$output")"
patched="$(mktemp)"
trap 'rm -f "$patched"' EXIT
python3 - "$src/lib/epson-escpr-api.c" "$patched" <<'PY'
import pathlib
import sys

source = pathlib.Path(sys.argv[1]).read_text()
start = source.index("#ifdef EPS_FILTER", source.index("EPS_ERR_CODE  SendCommand ("))
end = source.index("#endif", start) + len("#endif")
source = source[:start] + """#ifdef EPS_FILTER
    extern EPS_ERR_CODE write_spool(const EPS_UINT8 *, EPS_UINT32, EPS_UINT32 *);
    return write_spool(Buffer, BuffLen, pSize);
#endif""" + source[end:]
pathlib.Path(sys.argv[2]).write_text(source)
PY
sources=()
for source in "$src"/lib/*.c; do
    if [[ "$(basename "$source")" != epson-escpr-api.c ]]; then
        sources+=("$source")
    fi
done
"$cc" -std=gnu11 -O2 -Wno-pointer-sign -DEPS_FILTER -I"$src/lib" -I"$src/src" \
    "$cpp/encoder.c" "$src/src/linux_cmn.c" "${sources[@]}" -x c "$patched" -x none \
    "$@" -lm -o "$output"
