# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""A leash on proof-of-work stamps.

LXMF wants a stamp for every copy left on a mailbox node: thousands of SHA-256 rounds over a
256 KB block, in pure Python on one core here. On a Fold 4 (29/11) one stamp after another kept a
core at 100% for whole nights, screen off. Every stamp job now goes through guard(): refused while
the relays are parked (the message could not leave anyway), stopped after MAX_JOB_S, and held to
BUDGET_S of work per hour. Mailbox copies are held while parked (paddock_engine._pn_worker), so a
refusal here is the safety net: it fails that message.
"""
import collections
import threading
import time

# One stamp took 4-5 minutes on the Fold 4: the cap stops only the runaway ones.
MAX_JOB_S = 360
BUDGET_S, WINDOW_S = 600, 3600

_spent = collections.deque()  # (finished at, seconds of work)
_lock = threading.Lock()


def spent(now):
    with _lock:
        while _spent and now - _spent[0][0] > WINDOW_S:
            _spent.popleft()
        return sum(s for _, s in _spent)


def refusal(online, now):
    """Why a stamp must not start now, or None."""
    if not online:
        return "relays parked"
    used = spent(now)
    if used >= BUDGET_S:
        return "hourly budget spent (%d s)" % used
    return None


def guard(job, cancel, online, note, clock=time.time):
    """Wraps RNS's stamp job: job(stamp_cost, workblock, message_id, size, mode) -> (result, rounds).
    cancel(message_id) stops a running job; online() says whether the relays are up; note(text)
    reaches logcat."""
    def guarded(stamp_cost, workblock, message_id, size, *mode):
        start = clock()
        why = refusal(online(), start)
        if why:
            note("stamp refused: %s" % why)
            return None, 0
        note("stamp start: cost %s, mode %s, for %s" % (stamp_cost, mode[0] if mode else "stamp",
                                                         bytes(message_id[:4]).hex() if message_id else "-"))
        timer = threading.Timer(MAX_JOB_S, cancel, args=(message_id,))
        timer.daemon = True
        timer.start()
        try:
            result, rounds = job(stamp_cost, workblock, message_id, size, *mode)
        finally:
            timer.cancel()
            took = clock() - start
            with _lock:
                _spent.append((clock(), took))
        note("stamp %s in %.0f s, %d rounds" % ("done" if result is not None else "stopped", took, rounds))
        return result, rounds
    return guarded
