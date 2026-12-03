# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""Self-check of the dial of a call (VOICE.md): a call answered while it still looks for the callee
(their own link came first, after a push) is left alone. No network: RNS is a stand-in.

    PYTHONPATH=<site-packages with rns 1.6.1> python3 -I test_voice.py
"""
import os
import sys
import time

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/python"))
for p in os.environ.get("PYTHONPATH", "").split(os.pathsep):
    if p and p not in sys.path:
        sys.path.append(p)
import paddock_voice as V  # noqa: E402

path = {"known": True}
links = []


class Link:
    ACTIVE = 1

    def __init__(self, out, established_callback=None, closed_callback=None):
        self.status = Link.ACTIVE
        links.append(self)

    def set_packet_callback(self, cb):
        pass

    def teardown(self):
        pass


class Destination:
    OUT, SINGLE = 1, 2

    def __init__(self, *a):
        pass

    @staticmethod
    def hash(ident, *aspects):
        return b"callee"


class Transport:
    @staticmethod
    def has_path(dest_hash):
        return path["known"]

    @staticmethod
    def request_path(dest_hash):
        pass


class FakeRNS:
    pass


FakeRNS.Link, FakeRNS.Destination, FakeRNS.Transport = Link, Destination, Transport
V._eng.update(RNS=FakeRNS, g={}, member_of=lambda h: None, wake=lambda *a: False)


def call(state, started_ago=0.0):
    c = V._new_call("out", "aa", "Ann", "room")
    c["started"] = time.time() - started_ago
    c["watched"] = True  # no watcher thread in this check
    c["state"] = state
    V._v["call"] = c
    return c


# Still calling, the callee is reachable: the dial opens the call's link.
c = call("calling")
V._dial(c, object())
assert len(links) == 1 and c["link"] is links[0], "a call still calling gets its link"

# Answered meanwhile on the callee's own link: the dial must not put a new link in its place.
c = call("connected")
c["link"] = theirs = object()
V._dial(c, object())
assert len(links) == 1 and c["link"] is theirs, "a connected call keeps the link it was answered on"

# Answered, and the path to the callee never came: the dial must not end the call as unreachable.
path["known"] = False
c = call("connected", started_ago=1000)
c["link"] = theirs
V._dial(c, object())
assert c["state"] == "connected" and V._v["call"] is c, "a connected call is not ended by its own dial"

print("test_voice: ok")
