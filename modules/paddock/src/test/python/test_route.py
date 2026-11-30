# SPDX-License-Identifier: MPL-2.0
# Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
# This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
# of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
"""Self-check of the room's route (DESIGN.md 3d): packing, who may share, replacing, catching up, PQ.

    PYTHONPATH=<site-packages with rns 1.6.1 + lxmf 1.3.1> python3 -I test_route.py
"""
import json
import math
import os
import sys
import tempfile
import threading

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../main/python"))
for p in os.environ.get("PYTHONPATH", "").split(os.pathsep):
    if p and p not in sys.path:
        sys.path.append(p)
import RNS  # noqa: E402
import LXMF  # noqa: E402
import paddock_engine as E  # noqa: E402


def dest(ident):
    return RNS.Destination.hash(ident, "lxmf", "delivery").hex()


class Now:  # threads run at once, so what is sent can be read
    def __init__(self, target, args=(), kwargs=None, daemon=None):
        self.run = lambda: target(*args, **(kwargs or {}))

    def start(self):
        self.run()


boss, friend, old = RNS.Identity(), RNS.Identity(), RNS.Identity()
E.threading.Thread = Now
E._announce = lambda: None
sent = []
E._send = lambda room, d, key, kind, data=None, **kw: sent.append((d, kind, data))


def engine(who, storage):
    E._g.update(RNS=RNS, LXMF=LXMF, storage=storage, started=True, push_token="", rooms={}, pend={}, handed=set(),
                resent={}, my_hash=dest(who), key=who.get_public_key().hex(),
                profile={"name": "Me", "color": "#EDEFF2", "bike": ""})


class Msg:
    def __init__(self, src, body, fields=None):
        self.fields = fields or {LXMF.FIELD_CUSTOM_TYPE: E.APP_TYPE, LXMF.FIELD_CUSTOM_DATA: body}
        self.source_hash, self.signature_validated, self.unverified_reason = bytes.fromhex(dest(src)), True, None


# 1. Packing keeps the line to about a metre; a long one stays inside one mailbox message.
n = 8000
lat = [45 + 0.2 * math.sin(i / 300) + i * 2e-5 for i in range(n)]
lon = [9 + 0.2 * math.cos(i / 170) + i * 3e-5 for i in range(n)]
alt = [300 + 200 * math.sin(i / 500) for i in range(n)]
blob = E._pack_route(lat, lon, alt)
back = E._unpack_route(blob)
assert max(abs(a - b) for a, b in zip(lat, back[0])) < 1e-5 and max(abs(a - b) for a, b in zip(alt, back[2])) <= 0.5
print("8000 points: %d bytes" % len(blob))
assert len(blob) < 100 * 1024
assert E._unpack_route(b"junk") is None and E._unpack_route(None) is None
assert E._unpack_route(E._pack_route([91.0, 45.0], [9.0, 9.0], [])) is None
assert E._unpack_route(E._pack_route([45.0], [9.0], [])) is None
assert E._unpack_route(E.zlib.compress(b"\0" * (4 * E.ROUTE_MAX_RAW))) is None, "a zip bomb got in"

line = json.dumps({"lat": lat[:50], "lon": lon[:50], "alt": [None] * 50})

for classic in (False, True):
    # 2. The leader shares: only riders whose Paddock takes routes get it.
    leader_dir = tempfile.mkdtemp()
    engine(boss, leader_dir)
    pq = None if classic else os.urandom(32).hex()
    rid = E._rid_of_secret(pq) if pq else os.urandom(16).hex()
    room = E._new_room(rid, "Sunday", dest(boss), E._g["key"], "paddock://join", True)
    if pq:
        room["pq"] = pq

    def join(who, v):
        body = {"t": "join", "r": rid, "k": who.get_public_key().hex(), "name": "R", "v": v}
        if pq:
            body = {"t": "join", "e": E._seal(room, {"b": {k: x for k, x in body.items() if k != "r"}, "f": {}}), "r": rid}
            body["t"] = "e"
        E._handle(Msg(who, body))

    join(friend, E.ROUTE_LEVEL)
    join(old, E.MAILBOX_LEVEL)
    sent.clear()
    assert not json.loads(E.share_route(rid, "x", "{}"))["ok"]
    assert json.loads(E.share_route(rid, "Stelvio", line))["ok"]
    assert [(d, k) for d, k, _ in sent] == [(dest(friend), "route")], sent
    first = sent[0][2]
    j = E._room_json(room)
    assert j["route"]["title"] == "Stelvio" and j["route"]["points"] == 50
    assert {m["hash"]: m["takesRoute"] for m in j["members"]}[dest(old)] is False

    # 3. A new route replaces it: the old one is not resent, not even by sync.
    sent.clear()
    assert json.loads(E.share_route(rid, "Gavia", line))["ok"]
    second = sent[0][2]
    for e in room["chat"]:
        if e["kind"] == "route" and e["rc"]:
            e["rc"] = {h: "waiting" for h in e["rc"]}
    sent.clear()
    E._resend(room, dest(friend))
    assert [d["x"] for _, k, d in sent if k == "route"] == ["Gavia"], sent
    assert [E._chat_json(room, e)["current"] for e in room["chat"] if e["kind"] == "route"] == [False, True]

    # 4. A rider who updates (hello), one who joins later and one who rejoins get the current route, once.
    sent.clear()
    join(old, E.ROUTE_LEVEL)  # a join retry of a known rider, now new enough
    assert [(d, k) for d, k, _ in sent if k == "route"] == [(dest(old), "route")], sent
    sent.clear()
    join(old, E.ROUTE_LEVEL)
    assert not [1 for _, k, _ in sent if k == "route"], "a join retry sends the route twice"
    del room["members"][dest(old)]
    sent.clear()
    join(old, E.ROUTE_LEVEL)
    assert [d for d, k, _ in sent if k == "route"] == [dest(old)], "a rider back in the room has no route"

    # 5. It survives a restart, and a full chat never drops it.
    with open(E._room_file(rid)) as f:
        assert E._load_room(json.load(f))["route"]["title"] == "Gavia"
    keep, E.CHAT_KEEP = E.CHAT_KEEP, 3
    for i in range(5):
        E._chat_event(room, "later %d" % i)
    assert E._route_entry(room) is not None
    E.CHAT_KEEP = keep

    # 6. The rider takes it from the leader only; an older copy arriving late does not replace the newer.
    engine(friend, tempfile.mkdtemp())
    mine = E._new_room(rid, "Sunday", dest(boss), boss.get_public_key().hex(), "paddock://join", False)
    mine["state"] = "active"
    if pq:
        mine["pq"] = pq
    mine["members"][dest(old)] = E._member(dest(old), old.get_public_key().hex(), "Old", None, "")

    def deliver(who, data):
        body = dict(data, t="route", r=rid)
        if pq:
            body = {"t": "e", "r": rid, "e": E._seal(mine, {"b": dict(data, t="route"), "f": {}})}
        E._handle(Msg(who, body))

    deliver(old, second)
    assert mine.get("route") is None, "a route from a rider who is not the leader"
    deliver(boss, dict(second, s=2000))
    deliver(boss, dict(first, s=1000))
    deliver(boss, dict(second, s=2000))
    assert mine["route"]["title"] == "Gavia"
    assert [e["text"] for e in mine["chat"] if e["kind"] == "route"] == ["Route: Stelvio", "Route: Gavia"]
    assert E._unread(mine) == 2
    got = json.loads(E.route(rid))
    assert got["ok"] and got["title"] == "Gavia" and len(got["lat"]) == 50 and got["alt"] == []
    assert not json.loads(E.share_route(rid, "mine", line))["ok"], "only the leader shares"
    if pq:
        E._handle(Msg(boss, {"t": "route", "r": rid, "i": "ab" * 8, "s": 3000, "x": "plain", "g": second["g"]}))
        assert mine["route"]["title"] == "Gavia", "a plain route in a post-quantum room"

    # 7. Leaving the room forgets the route.
    E._drop_room(mine)
    assert not os.path.exists(E._route_file(rid))

print("test_route: all passed")
