# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""Self-check of the mailbox path with the real _send and _pn_worker (the other checks replace _send):
a node that refuses a copy passes it to the next, and the worker keeps the node while a stamp is made.

    PYTHONPATH=<site-packages with rns 1.6.1 + lxmf 1.3.1> python3 -I test_mailbox.py
"""
import os
import sys
import tempfile
import threading
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/python"))
for p in os.environ.get("PYTHONPATH", "").split(os.pathsep):
    if p and p not in sys.path:
        sys.path.append(p)
import RNS  # noqa: E402
import LXMF  # noqa: E402
import paddock_engine as E  # noqa: E402


def dest(ident):
    return RNS.Destination.hash(ident, "lxmf", "delivery").hex()


me, friend = RNS.Identity(), RNS.Identity()
RNS.Transport.has_path = staticmethod(lambda h: True)
RNS.Transport.request_path = staticmethod(lambda h: None)
E._g.update(RNS=RNS, LXMF=LXMF, storage=tempfile.mkdtemp(), started=True, push_token="", rooms={},
            my_hash=dest(me), key=me.get_public_key().hex(), ident=me, home_pn="cc" * 16,
            profile={"name": "Me", "color": "#EDEFF2", "bike": ""},
            dest=RNS.Destination(me, RNS.Destination.OUT, RNS.Destination.SINGLE, "lxmf", "delivery"))
E._announce = lambda: None
E._remember = lambda *a: None
room = E._new_room(os.urandom(16).hex(), "Mail", dest(me), E._g["key"], "paddock://join?v=2", True)
real_pn_job = E._pn_job


def settle():
    for t in threading.enumerate():
        if t is not threading.current_thread() and t.daemon and t.name.startswith("Thread"):
            t.join(2)


# 1. A copy refused by the first node goes to the next; only the last refusal marks it failed.
jobs = []
E._pn_job = lambda kind, pn, arg=None: jobs.append((pn, arg))
E._deposit_pns = lambda rid, d: ["aa" * 16, "bb" * 16]
track = (room["id"], "0011223344556677", dest(friend), "prop")
E._send(room, dest(friend), friend.get_public_key().hex(), "msg", {"i": track[1]},
        method=LXMF.LXMessage.PROPAGATED, track=track)
jobs[0][1].failed_callback(jobs[0][1])
settle()
assert [pn for pn, _ in jobs] == ["aa" * 16, "bb" * 16], jobs
assert not E._g["dlq"], "failed before the last node was tried: %r" % list(E._g["dlq"])
jobs[1][1].failed_callback(jobs[1][1])
assert list(E._g["dlq"]) == [track + ("failed",)], list(E._g["dlq"])
E._g["dlq"].clear()

# 2. A DIRECT roster that fails goes to the mailbox (the one failed callback still does it).
outbound = []
E._g["router"] = type("R", (), {"handle_outbound": lambda self, m: outbound.append(m)})()
E._send(room, dest(friend), friend.get_public_key().hex(), "roster", {"m": []}, mailbox=True)
outbound[0].failed_callback(outbound[0])
settle()
assert len(jobs) == 3 and jobs[2][1].desired_method == LXMF.LXMessage.PROPAGATED, jobs

# 3. The worker keeps the node while LXMF still makes the copy's stamp, then waits PN_SEND_WAIT_S more.
E._pn_job = real_pn_job
E.PN_SEND_WAIT_S = 0.5
switches, fetched = [], []


class Router:
    propagation_transfer_state = LXMF.LXMRouter.PR_IDLE

    def __init__(self):
        self.node = None

    def set_outbound_propagation_node(self, h):
        if h != self.node:
            switches.append((time.time(), h.hex()))
        self.node = h

    def get_outbound_propagation_node(self):
        return self.node

    def handle_outbound(self, m):
        pass

    def request_messages_from_propagation_node(self, ident):
        fetched.append((time.time(), self.node.hex()))
        self.propagation_transfer_state = LXMF.LXMRouter.PR_COMPLETE


class Stamping:
    """A copy whose propagation stamp takes 1.5 s, then is sent."""
    state, defer_propagation_stamp = LXMF.LXMessage.OUTBOUND, True


E._g["router"], E._g["rooms"], E._g["home_pn"] = Router(), {}, None
msg = Stamping()
t0 = time.time()
threading.Timer(1.5, lambda: setattr(msg, "defer_propagation_stamp", False)).start()
threading.Timer(1.6, lambda: setattr(msg, "state", LXMF.LXMessage.SENT)).start()
with E._pn_cv:  # all three queued before the worker takes the first
    E._pn_job("send", "aa" * 16, msg)
    E._pn_job("fetch", "bb" * 16)
    E._pn_job("fetch", "aa" * 16)
while time.time() - t0 < 6 and not any(h == "bb" * 16 for _, h in fetched):
    time.sleep(0.05)
moved = [t - t0 for t, h in switches if h == "bb" * 16]
assert moved and moved[0] >= 1.5, "node switched while the stamp was still made: %r" % switches
# 4. ...and the mail on that same node is read meanwhile, not after the stamp.
same = [t - t0 for t, h in fetched if h == "aa" * 16]
assert same and same[0] < 1.5, "the read of the same node waited for the stamp: %r" % fetched

print("mailbox self-check: ok")
