#!/bin/sh
# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
#
# Every Paddock Python self-check, against the RNS + LXMF a module build bundled (only their pure-Python
# packages: the build's other libraries are Android binaries). Run after one build of the module:
#   sh src/test/python/run_all.sh        (PADDOCK_PIP=<dir with RNS/ and LXMF/>, PYTHON=python3.13 to change)
set -e
here=$(cd "$(dirname "$0")" && pwd)
pip=${PADDOCK_PIP:-$here/../../../build/python/pip/release/common}
[ -d "$pip/RNS" ] && [ -d "$pip/LXMF" ] || { echo "No RNS/LXMF in $pip: build the module once, or set PADDOCK_PIP." >&2; exit 1; }
lib=$(mktemp -d)
trap 'rm -rf "$lib"' EXIT
cp -R "$pip/RNS" "$pip/LXMF" "$lib/"
for t in "$here"/test_*.py; do
    echo "== $(basename "$t")"
    PYTHONPATH="$lib" PYTHONDONTWRITEBYTECODE=1 "${PYTHON:-python3.13}" -B "$t"
done
