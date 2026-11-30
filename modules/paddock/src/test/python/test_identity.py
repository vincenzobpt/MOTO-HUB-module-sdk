# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""Self-check of a damaged rider ID at start: refused once, set aside, never overwritten.

    PYTHONPATH=<site-packages with rns 1.6.1 + lxmf 1.3.1> python3 -I test_identity.py
"""
import os
import sys
import tempfile

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/python"))
for p in os.environ.get("PYTHONPATH", "").split(os.pathsep):
    if p and p not in sys.path:
        sys.path.append(p)
import paddock_engine as E  # noqa: E402

storage = tempfile.mkdtemp()
idp = os.path.join(storage, "identity")
open(idp, "wb").close()  # what a write cut short leaves: 0 bytes
out = sys.stdout
try:
    # A relay of the rider's own: start() then probes nothing on the network before the ID check.
    E.start(storage, "rns.example.org", 4242, "Me", "#EDEFF2", "")
    raise AssertionError("a damaged rider ID was accepted")
except ValueError as e:
    assert "damaged" in str(e), e
finally:
    sys.stdout = sys.stderr = out  # start() sends output to python.log
assert not os.path.exists(idp) and os.path.getsize(idp + ".damaged") == 0, os.listdir(storage)
assert not E._g["started"]
print("identity self-check: ok")
