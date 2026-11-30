# Paddock — design (v0.1)

Paddock is a MOTO-HUB module for riders who ride together. v0.1: a rider profile made on the
phone, a private room opened with a QR code, and everyone's live position on the NAV map.
Later: chat, a public room, bike profiles. No account, no MOTO-HUB server, nothing stored by
anyone but the riders' own phones. Transport: [Reticulum](https://reticulum.network) + LXMF,
run by CPython inside the module (Chaquopy runtime, started without the app's assets — see
`ModulePython.kt`). Wire-compatible with Columba and Sideband for positions.

## 1. Layers

```
UI (Compose, ui/)  ──►  PaddockController (engine/)  ──►  paddock_engine.py (Python, RNS+LXMF)
      ▲                     │  poll() every 1 s, JSON          │
      └── StateFlow<PaddockState> ◄────────────────────────────┘
RidersLayer (map/) reads the same state → NAV map pins (ModuleMapLayer, refreshSeconds = 5)
```

Python never calls back into Java: Kotlin polls. Every Python call runs on one Kotlin thread
("paddock-py"), the thread that started Python.

## 2. Python API (`src/main/python/paddock_engine.py`) — v0.2, many rooms

All functions take/return plain str/int/float/bool; structured values are JSON strings. A room
is a **permanent group** ("Sunday group", "Track days"): the rider keeps as many as they like,
some led, some joined. Each lives in `<storage>/rooms/<id>.json` (atomic write) and survives
restarts and module updates. **Positions go to one room at a time, only while riding with it**
(`start_ride`); every other room is quiet.

| Function | Does |
|---|---|
| `start(storage, node_host, node_port, name, color, bike) -> json` | As v0.1 (stdout to `python.log`, `signal.signal` neutralised, stamps off, identity, LXMRouter), then loads every room in `rooms/` and the riding room id from `<storage>/ride.json`. Returns `{"hash": "…"}`. Idempotent. |
| `set_profile(name, color, bike)` | My roster entry changes: `hello` to the leader of every room I joined; as leader, a new roster to my rooms' members. |
| `create_room(name) -> json` | New room, me as leader. `{"ok": true, "id": …, "link": …}`. |
| `join_room(link) -> json` | Starts joining (state `joining`). `{"ok": true, "id": …}`, or `{"ok": false, "error": …}` (bad link, own room, already a member). |
| `rename_room(id, name) -> json` | Leader only: new name, roster to every member (they see the new name). |
| `leave_room(id)` | Member: `leave` to the leader, room forgotten. Leader: same as `delete_room`. |
| `delete_room(id)` | Leader: `close` to every member, room forgotten everywhere. |
| `start_ride(id) -> json` | Rides with that room (only an `active` one): from now on `send_position` goes to its members. Replaces any other riding room. Persisted. |
| `stop_ride()` | No room is riding; positions stop. |
| `send_position(lat, lon, alt, speed_mps, bearing, accuracy_m, fix_epoch_s)` | To every other member of the riding room. No-op when not riding. |
| `poll() -> json` | Whole state (§4) + events since last poll. Cheap, never blocks. Also runs timers: join retries, announces. |
| `remove_member(id, hash) -> json` | Leader only: the rider leaves the roster (new roster to everyone, `removed` to them) and is banned from the room: a `join` from their ID is ignored. |
| `send_text(id, text) -> json` | Chat (§3b): to every other member; `{"ok": true, "msg": "<local id>"}`. Text ≤ 2000 chars. |
| `send_quick(id, kind, lat, lon) -> json` | A quick message (`stop`, `fuel`, `slow`, `wait`, `photo`, `spot`, `emergency`); `lat`/`lon` NaN when unknown (`spot` and `emergency` carry them). |
| `chat(id, before_ms, limit) -> json` | `{"messages": […]}` (§4b), newest last, at most `limit`, older than `before_ms` (0 = latest). |
| `mark_read(id)` | Everything in that room so far is read (unread count 0). |
| `share_route(id, title, geometry) -> json` | Leader only (§3d): the room's route, replacing the one before. `geometry` = `{"lat": [], "lon": [], "alt": []}`. |
| `route(id) -> json` | The room's route with its points: `{"ok": true, "id", "title", "lat", "lon", "alt"}`. |
| `set_node(host, port)`, `reset_identity()` | As v0.1; `reset_identity` leaves/deletes every room and every chat. |

Rooms are never left by a module update or an app restart: only `leave_room`/`delete_room` do it.

RNS config written by `start` (`<storage>/rns/config`):
`enable_transport = False`, `share_instance = No`, `panic_on_interface_error = No`, loglevel 3,
one `TCPClientInterface` to `node_host:node_port`. Default node: `rns.kin.earth:4242` (Columba's
default community node).

## 3. Wire protocol

All messages are LXMF, signed (Ed25519) and encrypted (X25519 ECDH + AES-256) by LXMF.
Paddock messages carry `FIELD_CUSTOM_TYPE (0xFB) = "paddock/1"` and
`FIELD_CUSTOM_DATA (0xFC) = msgpack dict` with `"t"` = message type and `"r"` = room id hex.
Messages from anyone not in the room's roster are ignored (except `join` to the leader). Every
message names its room (`"r"`), so one rider can be in many rooms with the same people.
Positions received from a room's members are kept for that room whether or not I ride with it
(they chose to share with that room); `pos` is accepted only from a member of the room it names.

**Room link** (also the QR text; shareable as text):
`paddock://join?v=2&r=<room id, 16 random bytes, base64url>&k=<leader public key, 64 bytes, base64url>&n=<room name, URL-encoded>`
(no padding; the leader's LXMF destination hash is derived from the key).
Possessing the link = invited. Show it only to people you ride with.

| `t` | From → to | Data | Method |
|---|---|---|---|
| `join` | joiner → leader | `name, color, bike, k` (joiner public key hex128) | DIRECT |
| `roster` | leader → every member | `n` room name, `m` = list of `{d, k, name, color, bike}` incl. leader, `l` leader dest | DIRECT |
| `hello` | member → leader | profile changed: `name, color, bike` | DIRECT |
| `leave` | member → leader | — | DIRECT, then mailbox |
| `close` | leader → every member | — | DIRECT, then mailbox |
| — | — | `join`, `roster`, `leave` also carry `s` (epoch ms when written): a copy that waited in a mailbox and is older than the last roster, or than the rider's last leave/join, is ignored. Older Paddocks send none: accepted as before. | — |
| `pos` | member → every other member | `FIELD_TELEMETRY (0x02)` = Sideband Telemeter (time + location), packed exactly like Columba's `TelemeterCodec.kt` / Sideband's `sense.py` | OPPORTUNISTIC |

- Before the first message to someone: `RNS.Identity.remember(...)` their public key (we have it
  from the link or roster) and `RNS.Transport.request_path(dest)` if there is no path.
- Announces: the delivery destination is announced with **no app_data** (no name: only a random
  hash is public), at start, on create/join/start_ride, and every 10 min while the engine runs
  (a leader must stay reachable for riders who scan a QR later).
  Announces are not stamped (`RNS.Transport.STAMP_DESTINATIONS = False`): RNS 1.6's 2^25
  proof-of-work would hold a new rider's first announce for about a minute, and nobody could
  reach them meanwhile. 1.6 nodes accept unstamped announces; a relay that enforces stamps would not.
- Join: retry `join` every 15 s until a `roster` containing me arrives; after 90 s the `join` also goes to the mailbox and is retried DIRECT every 2 min, never given up on its own (the rider cancels). `roster` falls back to the mailbox when DIRECT fails. With any room, the engine starts with MOTO-HUB, and coming back to the front announces and reads the mailbox at once.
  The leader accepts anyone who sends the right room id (in a post-quantum room: a `join` that opens with the room key).
- Freshness: a member's position is `fresh` ≤ 60 s old, `stale` ≤ 10 min, then hidden on the map.

## 3c. Post-quantum rooms (0.5.26)

New rooms are post-quantum unless the leader turns off "Post-quantum security" (a classic v2 room, for riders who
cannot update). The leader makes a 32-byte **room secret**; it travels only in the room link:
`paddock://join?v=3&s=<secret, base64url>&k=<leader key>&n=<name>` (+ `x`, `t`, `p` as in v2).
The room id is `sha256("paddock/room" + secret)[:16]`, so the link is only ~22 chars longer than v2.
Paddocks before 0.5.26 refuse a v3 link ("not a Paddock room link"); a newer link version says
"needs a newer Paddock".

Every message of the room (`join`, `roster`, `hello`, `leave`, `close`, `removed`, `here`, `pos`,
`msg`, `quick`) is sent as `{"t": "e", "r": <room id>, "e": <envelope>}`, LXMF content empty.
The envelope is an RNS `Token` (AES-256-CBC + HMAC-SHA256, random IV) under
`hkdf(64, secret, salt=room id, context="paddock/pq/v1")`, over msgpack `{"b": body, "f": fields, "r": room id}`:
`b` is the plain body above, `f` the extra LXMF fields (the position's `FIELD_TELEMETRY`).
A message of a post-quantum room that is not a valid envelope is dropped (no downgrade). The sync
Link (`paddock_sync`) hands over `{"i": <chat id>, "e": <envelope of the chat body>}`.

Why: LXMF's X25519 falls to a future quantum computer, and mailbox copies and relayed traffic can be
recorded today. The envelope needs the secret, which never travels through Reticulum. Limits: calls are not
sealed; metadata (who, when, size) is as visible as before; a removed rider still knows the secret
(their ID is banned from the room, but a new ID could join again until the room gets a new link;
reading recorded traffic would also need a quantum computer); the
link is the room's password. The secret is kept in `rooms/<id>.json`; "Back up my rider ID" does not include it. A
MOTO-HUB `.mhb` backup copies module storage (identity key and room secrets included): it is a password.

## 3b. Chat

- Every chat message is one LXMF message per other member of the room (no group key, no
  server). Paddock fields: `t` = `msg` (`x` = text) or `quick` (`q` = kind, optional `la`/`lo`),
  `r` = room id, `i` = a random 8-byte id (hex) shared by all copies of one message, `s` = send
  time (epoch ms). LXMF `content` also carries the text, so any LXMF client shows something.
- Sent `DIRECT` with `try_propagation_on_fail`: when the rider is offline, the message goes to a
  **propagation node** (a public Reticulum store-and-forward mailbox) that holds it, encrypted for
  the recipient only, until they fetch it. Outbound propagation node: the nearest by hops among
  `lxmf.propagation` announces heard (`LXMRouter` keeps them), else none (then the message waits
  and LXMF retries). Inbound: `request_messages_from_propagation_node` at start, when a room opens
  (UI calls `mark_read`/`chat`) at most every 2 min, and every 10 min while running.
- Accepted only from a member of the named room, deduplicated by (`sender`, `i`). Stored per room
  in `<storage>/chat/<room id>.jsonl` (append; trimmed to the last 1000), deleted with the room.
- Delivery per recipient: `pending` → `delivered` (proof back), `mailbox` (handed to the propagation
  node) or `waiting`. A recipient still `pending` 45 s after sending (LXMF over a real relay keeps
  retrying for minutes) becomes `waiting`, and goes to the mailbox too if a node is known. `failed`
  only means the rider is no longer in the room. States persist in the sender's copy (`rc`); after a
  restart `pending` becomes `waiting`.
- Resend on return: whenever a valid Paddock message (any kind) or position arrives from a member,
  every message of ours in that room that is `waiting`/`failed` for them is sent again DIRECT
  (oldest first, ≤ 50, at most once per 30 s per member); all `waiting` recipients are also retried
  every 5 min. Duplicates are harmless (dedup by sender + `i`); a delivery proof turns it `delivered`.
- Rooms are not chat-only: positions keep their own path (§3). A `removed` rider drops the room.

## 3d. The room's route (0.5.28)

A room has at most one route, the leader's; sharing another replaces it. The message is `t` = `route`:
`i`, `s` as in chat, `x` = title (≤ 80), `g` = zlib(msgpack `[dlat, dlon, dalt]`), deltas of 1e-5 degrees and of
metres (`dalt` empty when unknown); at most 20000 points and 200 KB, so it fits one mailbox message. In a
post-quantum room it is sealed like every other message. Accepted from the leader only; a copy older (`s`) than
the route held never replaces it. Kept in `<storage>/routes/<room id>.json`.

It is a chat message of kind `route` ("Route: <title>") with the same delivery states, mailbox, resend, wake and
sync as any other; a replaced one is never sent again, and the current one is never trimmed from the chat. It goes
only to riders whose profile says `v` ≥ 28 (an older Paddock would report it delivered and drop it). A rider who
joins, rejoins or updates gets the current route.

The app opens it through `ModuleRouteImport` (contract 52): saved among the NAV's routes under the room's id, so
the next one replaces it there too. On an older MOTO-HUB the button says to update.

## 4. State JSON (`poll()`)

```json
{
  "me": {"hash": "…", "online": true, "node": "rns.kin.earth:4242", "since": 1795254295},
  "riding": null | "<room id>",
  "rooms": [{
    "id": "…", "name": "Sunday group", "link": "paddock://join?…",
    "state": "joining" | "active", "iAmLeader": true, "leader": "<hash>",
    "createdAt": 1795254000, "lastActivity": 1795254296,
    "unread": 2,
    "last": null | {"from": "<hash>", "name": "Luca", "kind": "text" | "quick" | "route", "text": "Fuel", "at": 1795254296000},
    "route": null | {"id": "<i>", "title": "Stelvio", "at": 1795254296000, "points": 4200, "dist": 182000},
    "members": [{"hash": "…", "name": "Alex", "color": "#FF7A1A", "bike": "Tracer 9",
                 "isMe": false, "isLeader": true,
                 "lat": 45.1, "lon": 9.2, "speed": 12.5, "bearing": 270.0, "fixAt": 1795254295,
                 "heardAt": 1795254296, "takesRoute": true}]
  }],
  "events": [{"type": "room_joined" | "member_joined" | "member_left" | "room_closed" |
              "join_failed" | "room_renamed" | "error", "room": "<id>", "text": "…"}]
}
```
`lat/lon/fixAt/heardAt` are `null` until known. `online` = the TCP interface is up.
`lastActivity` = the latest of creation, a roster change, a position heard or a chat message (epoch s).

## 4b. Chat JSON (`chat()`)

```json
{"messages": [{"id": "<i>", "from": "<hash>", "name": "Marco", "color": "#33C7FF", "mine": false,
  "kind": "text" | "quick" | "route" | "event", "dist": null | 182000, "current": false, "text": "Coffee at the pass?", "quick": null | "fuel",
  "lat": null, "lon": null, "at": 1795254296000,
  "delivery": null | {"total": 3, "delivered": 1, "mailbox": 1, "waiting": 1, "failed": 0}}]}
```
`event` = a room event shown in the chat ("Luca joined the room"), from the engine's own events.
Rooms are listed newest `lastActivity` first.

## 5. Kotlin

- `engine/PaddockController.kt` — the one object the UI talks to (`state`, `profile`, actions).
- `engine/ModulePython.kt` — boots Python from the module's own files.
- `map/RidersLayer.kt` — `ModuleMapLayer`, title "Paddock riders", `refreshSeconds = 5`.
- `qr/` — `QrImage` (ZXing encode) and `QrScanner` (Camera2 + ZXing decode).
- `ui/` — screens. Fixed palette (not the rider's theme), icons drawn in code (a module has no
  resources), one function per screen, every stage explained in one or two plain sentences.
- Positions: `host.places.livePosition()` every 10 s while a room is open → `send_position`.
- `host.keepAlive("Paddock: riding with your room")` from the create/join tap, closed on leave/close.

## 5b. Group ride on the dashboard (contract 48)

`GroupRideLink` answers `ModuleGroupRide` (by name, lazily, so the module still loads on an app
before 48). After every poll the engine builds a `GroupRideSnapshot` of the room I **ride** with:
its name, `online`, the number of connected relays (read every 10 s), the other riders (speed from
their last position, straight-line distance from my fix, ahead/behind from my bearing only while I
move above 1 m/s, seconds since their last fix; nearest first) and the last 8 chat messages (read
every 2 s with `chat`, never marking anything read; the room's own events left out). With no riding
room the snapshot says `riding = false`; with the engine not running it is null. `snapshot()` only
returns that value, so the dashboard's render thread never waits. `sendQuick(kind)` sends one of the
quick messages to the riding room (Share my spot and Emergency carry my position, as in the chat) and
returns null, or a short sentence saying why not.

## 6. Privacy — what we say, and why it is true

- No account, no email, no phone number: the rider ID is a key pair made on the phone.
- MOTO-HUB runs one service for Paddock, a doorbell (`motohub-push`, contract 51): a rider whose
  message or call cannot get through rings the other rider's phone through Firebase Cloud Messaging.
  It carries the push token, "msg" or "call", the random room id and a 16-hex prefix of the sender's
  id - no names, no text, no positions - and stores nothing. Tokens travel only inside the rooms.
- Names, bikes and positions only travel inside encrypted LXMF messages to the room's members.
- The public Reticulum relay forwards encrypted packets it cannot read. It does see the phone's
  IP address and that some traffic flows, like any internet service — the privacy page says so.
- When a room closes, its names, bikes and positions are deleted. Reticulum's routing cache keeps
  the room-mates' addresses (destination hash + public key, no names) until "Forget my rider ID", which also
  deletes that cache.
- Chat messages a rider could not receive wait on a public propagation node, encrypted so that
  only that rider can read them; the node sees who it is for, the size and when, not the text.
  A room uses its leader's node (roster field "p", the last 3, newest first; it changes only when
  the node is gone), so sender and recipient look in the same place; riders before 0.5.23 ("v" < 22)
  get their copy on the sender's own node, as before. LXMF has one outbound node at a time, so
  every mailbox send and fetch is a job of one worker that switches node, waits for the outcome and
  switches back.

## Credits
See `NOTICE.md`.
