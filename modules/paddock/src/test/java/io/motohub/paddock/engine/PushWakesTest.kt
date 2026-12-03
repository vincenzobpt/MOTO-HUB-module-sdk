// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class PushWakesTest {

    // One test: Push is one object for the whole run, and it reads its file once.
    @Test
    fun aCallIsCalledBackOnlyAfterTheTapOnItsOwnRing() {
        Push.attach(Files.createTempDirectory("paddock-push").toFile())
        val room = "a".repeat(32)
        val within = 80_000L
        val now = System.currentTimeMillis()
        Push.remember(Push.Wake(room, "11111111", "call", now, "Ann"))
        Push.remember(Push.Wake(room, "22222222", "msg", now, "Bob"))

        // Not tapped: the message comes out, the call waits.
        assertEquals(listOf("msg"), Push.takeRecent(now, within).map { it.kind })
        assertEquals(now, Push.callWaiting(room, "11111111"))

        // The page of another ring of this room is not a tap on this call.
        Push.tapped(room, now - 1)
        assertTrue(Push.takeRecent(now, within).isEmpty())

        Push.tapped(room, now)
        val answered = Push.takeRecent(now, within)
        assertEquals(1, answered.size)
        assertTrue(answered[0].tapped)

        // The same page shown again (a rotation) must not answer Ann's next call.
        Push.remember(Push.Wake(room, "11111111", "call", now + 1, "Ann"))
        Push.tapped(room, now)
        assertTrue(Push.takeRecent(now + 1, within).isEmpty())
        // Both pages are still there: the tapped one must not go away under the rider.
        assertTrue(Push.callPages().containsAll(setOf(room to now, room to now + 1)))

        // A message of the same rider leaves the call, and the page its ring opens, where they are.
        Push.remember(Push.Wake(room, "11111111", "msg", now + 2, "Ann"))
        assertEquals(now + 1, Push.callWaiting(room, "11111111"))
        assertEquals(listOf("msg"), Push.takeRecent(now + 2, within).map { it.kind })

        // Never tapped and too old to call back: it comes out for "I am here", not as an answer.
        val late = Push.takeRecent(now + 1 + within, within)
        assertEquals(1, late.size)
        assertFalse(late[0].tapped)
    }
}
