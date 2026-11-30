# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""Self-check of the stamp leash (paddock_stamps): parked, timeout, hourly budget.

    python3 -I test_stamps.py
"""
import os
import sys
import threading

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/python"))
import paddock_stamps as S  # noqa: E402

notes = []
online = [True]
now = [1000.0]
ran = []


def job(cost, wb, mid, size, *mode):
    ran.append(mid)
    now[0] += 60  # one minute of work
    return b"stamp", 1234


g = S.guard(job, lambda mid: None, lambda: online[0], notes.append, clock=lambda: now[0])

# Parked: refused, the job never runs.
online[0] = False
assert g(16, b"", b"a", 32) == (None, 0) and not ran, ran
assert "relays parked" in notes[-1]

# Online: runs and is counted.
online[0] = True
assert g(16, b"", b"b", 32) == (b"stamp", 1234)
assert "stamp start: cost 16" in notes[-2], notes[-2]
while S.spent(now[0]) < S.BUDGET_S:
    assert g(16, b"", b"c", 32)[0] == b"stamp"
done = len(ran)
# Budget spent: refused until the hour has gone by.
assert g(16, b"", b"e", 32) == (None, 0) and len(ran) == done, ran
assert "budget" in notes[-1]
now[0] += S.WINDOW_S + 1
assert g(16, b"", b"f", 32)[0] == b"stamp"

# A job past MAX_JOB_S is cancelled.
cancelled = threading.Event()
S.MAX_JOB_S = 0.05


def slow(cost, wb, mid, size, *mode):
    cancelled.wait(2)
    return (None if cancelled.is_set() else b"late"), 7


g2 = S.guard(slow, lambda mid: cancelled.set(), lambda: True, notes.append)
S._spent.clear()
assert g2(16, b"", b"g", 32) == (None, 7)
assert "stopped" in notes[-1]
print("test_stamps: ALL PASS")
