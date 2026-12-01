#!/usr/bin/env bash
set -euo pipefail
dest="$1"
revision=e0623949916c3a9a12fe9caa98d19bc9a5ba612a
mkdir -p "$dest"
git -C "$dest" init -q
git -C "$dest" fetch -q --depth=1 https://github.com/mwprado/epson-inkjet-printer-escpr "$revision"
git -C "$dest" checkout -q --detach FETCH_HEAD
