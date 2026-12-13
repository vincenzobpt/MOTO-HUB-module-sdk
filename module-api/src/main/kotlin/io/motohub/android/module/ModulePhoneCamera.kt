// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

/**
 * The phone's own cameras, recording the ride into the gallery (contract 57): short clips, one
 * after the other, in Movies/MOTO-HUB, the oldest deleted once they pass the space the rider gave
 * them. The app records, keeps its notification up and survives the page being closed; the module
 * chooses the lens and the quality, and starts and stops.
 *
 * Android lets an app use the camera only while it is on screen. With Shizuku running the app
 * records from Shizuku's side instead, and then goes on with another app in front and with the
 * phone locked: [background] says which of the two the rider has, and why.
 *
 * An optional interface: the app's [MotoHubModuleHost] implements it from contract 57 on, and a
 * module reaches it with `as?`.
 */
interface ModulePhoneCamera {

    /** The cameras Android lists, back ones first. Needs no permission. Empty on a phone with none. */
    fun lenses(): List<ModulePhoneLens>

    /** One of the BACKGROUND_ constants: whether recording goes on with the app off screen. */
    fun background(): Int

    /**
     * Takes the rider one step towards [BACKGROUND_READY]: gets Shizuku, starts it, or asks for
     * its permission, whichever is missing. The same steps as the app's Map app setup.
     */
    fun setUpBackground()

    /**
     * Starts recording. Call it from the rider's tap, on the main thread. False when nothing was
     * started; [state] then says why. Without [BACKGROUND_READY] the app needs Android's camera
     * permission: a module asks for it before calling this.
     */
    fun start(request: ModulePhoneCameraRequest): Boolean

    /** Stops and closes the clip being written. Harmless when nothing records. */
    fun stop()

    fun state(): ModulePhoneCameraState

    /** Replaces whatever listener was installed. Null clears it. Called on the main thread. */
    fun setListener(listener: ModulePhoneCameraListener?)

    companion object {
        /** Records with any app on screen and with the phone locked. */
        const val BACKGROUND_READY = 0
        const val BACKGROUND_SHIZUKU_NOT_INSTALLED = 1
        const val BACKGROUND_SHIZUKU_NOT_RUNNING = 2
        const val BACKGROUND_SHIZUKU_NO_PERMISSION = 3
        /** Shizuku runs, but its side could not record on this phone: the app records on screen only. */
        const val BACKGROUND_UNAVAILABLE = 4
        /**
         * Shizuku runs, but the phone did not let Shizuku's own app start, so MOTOHUB's camera
         * service on Shizuku's side never came up (phones with an auto-start manager): the app
         * records on screen only until Shizuku may start by itself or is started again.
         */
        const val BACKGROUND_SERVICE_NOT_STARTED = 5

        const val FACING_BACK = 0
        const val FACING_FRONT = 1
        const val FACING_EXTERNAL = 2

        const val PHASE_IDLE = 0
        const val PHASE_RECORDING = 1

        /** Android took the camera away (the app left the screen, Shizuku stopped); recording resumes by itself. */
        const val PHASE_PAUSED = 2

        /** Recording could not start or go on; [ModulePhoneCameraState.detail] says why, in the rider's language. */
        const val PHASE_FAILED = 3

        /** [start] was accepted and the camera is opening: no picture yet. Ends in RECORDING, PAUSED or FAILED. */
        const val PHASE_STARTING = 4
    }
}

/**
 * One camera. [focalLength] is its 35 mm equivalent in millimetres (about 13 an ultra-wide, 24 a
 * main camera, 70 a telephoto), 0 when the phone does not say. [heights] are the 16:9 video
 * heights it records, tallest first: 2160, 1080, 720.
 */
class ModulePhoneLens(val id: String, val facing: Int, val focalLength: Int, val heights: List<Int>)

/**
 * [height] is one of the lens's [ModulePhoneLens.heights]. [clipSeconds] is how long each clip
 * runs; [keepGigabytes] how much room the clips may take before the oldest are deleted. [sound]
 * records the microphone too: the module asks for the microphone permission first; without it the
 * app records the picture alone and says so in [ModulePhoneCameraState.detail].
 */
class ModulePhoneCameraRequest(
    val lensId: String,
    val height: Int,
    val clipSeconds: Int,
    val keepGigabytes: Int,
    val sound: Boolean
)

/**
 * [inBackground] is true while it records from Shizuku's side, so with the phone locked too.
 * [startedAtMillis] is the wall clock of the start, 0 when idle. [clips] counts the clips closed
 * since then.
 */
class ModulePhoneCameraState(
    val phase: Int,
    val inBackground: Boolean,
    val startedAtMillis: Long,
    val clips: Int,
    val detail: String
)

fun interface ModulePhoneCameraListener {
    fun onPhoneCamera(state: ModulePhoneCameraState)
}
