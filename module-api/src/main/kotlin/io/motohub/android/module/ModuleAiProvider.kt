// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

/**
 * A language model a module runs on the phone itself, which answers the app's AI questions in
 * place of the rider's online provider (contract 54): the places around me, the summary of a
 * place, the ride coach, a voice command, and what another module asks through [ModuleAi].
 *
 * The rider picks it in the app's AI settings. The app asks the first installed module that
 * answers this capability; the prompts are the app's own, the same ones an online provider gets.
 */
interface ModuleAiProvider {

    /** The rider's name for it in the settings: "MotoHub AI · Qwen 3.5 0.8B". */
    val title: String

    /** Whether a model is on the phone and chosen, so [complete] can be tried at all. Quick, any thread. */
    fun isReady(): Boolean

    /**
     * Sends [system] and [user] and returns the model's text, or throws with why not, in words for
     * the rider. Blocking: call it off the main thread. [json] means the reply must be one JSON
     * object; [temperature] 0 means the same answer every time. Gives up after [timeoutMillis].
     */
    fun complete(
        system: String,
        user: String,
        maxTokens: Int,
        temperature: Double,
        json: Boolean,
        timeoutMillis: Int
    ): String

    /**
     * [complete], telling the rider what it is doing while it works (contract 56): [onStep] gets
     * each step in words ("Searching Wikipedia…", "Writing…"), [onSource] each page the answer was
     * written from, with its address, so the app can link it. Both may be called from any thread.
     * Plain function types on purpose: a module built for 56 still loads on an older app, which
     * simply never calls this. Optional: the default is [complete] with no steps and no sources.
     */
    fun completeShowingWork(
        system: String,
        user: String,
        maxTokens: Int,
        temperature: Double,
        json: Boolean,
        timeoutMillis: Int,
        onStep: (String) -> Unit,
        onSource: (title: String, url: String) -> Unit
    ): String = complete(system, user, maxTokens, temperature, json, timeoutMillis)

    /**
     * Loads what answers, for a question that is on its way: the app calls it when the rider says
     * "Hey Motohub" (contract 55), so the seconds they spend talking are not taken from the answer's. Blocking,
     * off the main thread; nothing when the models are already in, and never what would make that
     * question wait longer. Optional: the default does nothing.
     */
    fun warmUp() {}
}
