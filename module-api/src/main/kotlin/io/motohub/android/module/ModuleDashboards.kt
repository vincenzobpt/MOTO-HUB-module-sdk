// SPDX-License-Identifier: Apache-2.0
// Copyright (C) 2026 Vincenzo Buonomano.
// Part of the MOTO-HUB module SDK; see module-api/LICENSE.
package io.motohub.android.module

/**
 * The rider's dashboards, for a module that edits them (contract 53): the Dash editor, whose My dashes on the phone ARE
 * the dashboards the app lists, selects and draws on the motorcycle. One list, no copy to keep in step.
 *
 * Bytes and strings only: a dashboard crosses as its `.mhd` file. The app owns the format's checks - every install goes
 * through the same validation as a file the rider imports - and the module never touches the app's storage.
 *
 * An optional interface: the app's [MotoHubModuleHost] implements it from contract 53 on, and a module reaches it with
 * `as?`. A module that must still load into older apps looks the name up first (`Class.forName`).
 */
interface ModuleDashboards {

    /** The dashboards the rider added (imported, installed from the community, saved from an editor), newest first. */
    fun list(): List<ModuleDashboardFile>

    /**
     * The `.mhd` of dashboard [id] as it was stored - never with the rider's photos laid over it, so an editor that
     * saves or publishes it does not carry someone's bike into the file. Null when there is no such dashboard.
     */
    fun read(id: String): ByteArray?

    /**
     * Validates [bytes] and keeps them, as an import does: the same id as a dashboard already there replaces it. The
     * motorcycle's screen does not switch to it: saving is not choosing.
     *
     * [replacing] is the id the file had before an edit that changed it (a rename): when that was the rider's own Dash
     * file (id `look.…`), their choices made under the old id - selected dashboard, its place in a custom order,
     * photos, positions and switches - move to the new one, and the old one is removed. A dashboard from the community
     * or one the app ships is never removed this way: the edit is kept as a copy. Null, or the same id, for a plain save.
     */
    fun install(bytes: ByteArray, replacing: String?): ModuleDashboardInstall

    /** Removes dashboard [id] the rider added; false when there is none (or it ships with the app). */
    fun delete(id: String): Boolean

    /** Changes whenever a dashboard is added, replaced or removed: compare it rather than re-reading [list]. */
    fun version(): Int

    /** The screen of the motorcycle connected now, or of the last one whose size was learned; null when none ever was. */
    fun motorcycleScreen(): ModuleMotorcycleScreen?

    /**
     * Shows [bytes] on the motorcycle's screen as a draft, live, until [stopPreview] or another draft: what the rider
     * sees while editing. Null when it is on the screen; otherwise why not (no motorcycle connected, say).
     * It waits for the screen to show it (up to some seconds): call it off the main thread. A draft not sent again
     * within 45 seconds goes away by itself, so an editor sends it after each change.
     */
    fun previewOnMotorcycle(bytes: ByteArray): String?

    /** The screen goes back to the dashboard the rider chose. The app also does this when the editor's screen closes. */
    fun stopPreview()

    /** The apps a dock button can open, as the JSON the app gives MOTO-HUB Studio (`PhoneApps`). */
    fun phoneApps(): String

    /**
     * What the rider opened the editor on: a dashboard of theirs, one from the community (its file), or a new one (no
     * id, no bytes). Null when the screen was opened some other way (from Modules, say): the editor carries on with
     * what it had. Read it when the [ModuleFeaturePlacement.DASHBOARD_EDITOR] screen opens.
     */
    fun opened(): ModuleDashboardOpening?
}

/** One dashboard of [ModuleDashboards.list]. [madeInDash]: it carries a `look.json`, so the Dash editor can open it. */
class ModuleDashboardFile(val id: String, val name: String, val modifiedMillis: Long, val madeInDash: Boolean)

/** What [ModuleDashboards.install] did: the [id] kept, or the [refusals] that stopped it (then [id] is null). */
class ModuleDashboardInstall(val id: String?, val replaced: Boolean, val refusals: List<String>)

/** A motorcycle screen in pixels; [shape] is `RECT`, `ROUND` or `ROUNDED`, as Dash names screen shapes. */
class ModuleMotorcycleScreen(val width: Int, val height: Int, val shape: String)

/**
 * The dashboard the editor was opened on: one of the rider's ([id] set, [bytes] null: read it with
 * [ModuleDashboards.read]), one from the community or the app ([bytes] set, [id] null: a copy is saved), or a new dash
 * (both null).
 */
class ModuleDashboardOpening(val id: String?, val bytes: ByteArray?, val name: String)
