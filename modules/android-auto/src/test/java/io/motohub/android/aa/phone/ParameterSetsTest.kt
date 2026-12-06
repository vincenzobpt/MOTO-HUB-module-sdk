// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// Part of MOTO-HUB. Free software under the GNU AGPL v3; see LICENSE.
package io.motohub.android.aa.phone

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParameterSetsTest {
    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    // As c2.mtk.avc.encoder writes its second sync frame (TCL T952K, 2026-12-05).
    private val sps = "000000016742001f8d6805005ba6a0202020f08846a0"
    private val pps = "0000000168ca43c8"
    private val idr = "0000000165888000201af118"

    @Test
    fun `SPS and PPS come out of a sync frame, the slice stays behind`() {
        assertArrayEquals(hex(sps + pps), PhoneVideoEncoder.parameterSets(hex(sps + pps + idr)))
    }

    @Test
    fun `an SEI before them is left out`() {
        val sei = "0000000106051b000102030405060708090a0b0c0d0e0f80"
        assertArrayEquals(hex(sps + pps), PhoneVideoEncoder.parameterSets(hex(sei + sps + pps + idr)))
    }

    @Test
    fun `MediaTek's first IDR, SEI and slice only, has none`() {
        assertNull(PhoneVideoEncoder.parameterSets(hex("0000000106051b0001" + idr)))
    }

    @Test
    fun `an SPS without its PPS is not enough`() {
        assertNull(PhoneVideoEncoder.parameterSets(hex(sps + idr)))
    }

    @Test
    fun `three-byte start codes work too`() {
        assertArrayEquals(hex("0000016742001f" + "00000168ca43c8"), PhoneVideoEncoder.parameterSets(hex("0000016742001f" + "00000168ca43c8" + "00000165888000")))
    }
}
