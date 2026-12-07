// SPDX-License-Identifier: MPL-2.0
// Copyright (C) 2026 Vincenzo Buonomano and the MOTO-HUB contributors.
// This Source Code Form is subject to the terms of the Mozilla Public License, v. 2.0. If a copy
// of the MPL was not distributed with this file, you can obtain one at https://mozilla.org/MPL/2.0/.
package io.motohub.paddock.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import io.motohub.paddock.ui.tr

/**
 * A system notification for what happens in a room while the rider is elsewhere: someone came
 * in, or the leader let me in. The room's own screen shows the same news as a toast; this one
 * reaches the rider on the NAV, on another app or with the phone in a pocket.
 */
internal class Notifier(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private var created = false
    private var nextId = BASE_ID

    /**
     * [roomId]: the room the news is about, opened by a tap; null opens Paddock's home. [loud]: on the
     * messages channel (sound, on screen), for news that waits on me, like a rider asking to join.
     */
    fun post(title: String, text: String, roomId: String? = null, loud: Boolean = false) {
        val manager = manager ?: return
        runCatching {
            if (!created) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL, tr("Paddock rooms"), NotificationManager.IMPORTANCE_DEFAULT)
                        .apply { description = tr("Riders joining your Paddock rooms") }
                )
                created = true
            }
            if (loud && !messagesCreated) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_MESSAGES, tr("Paddock messages"), NotificationManager.IMPORTANCE_HIGH)
                        .apply { description = tr("Chat messages in your Paddock rooms") }
                )
                messagesCreated = true
            }
            // The app's own small icon: a module jar carries no resources of its own.
            val icon = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 } ?: android.R.drawable.stat_notify_chat
            // MOTO-HUB opens the module page named in the extras (plain strings: no link to the app).
            // One request code per notification, so each keeps its own room.
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.putExtra(EXTRA_MODULE_ID, "paddock")
                    .putExtra(EXTRA_FEATURE_ID, roomId?.let { id -> "room:$id" } ?: "paddock")
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(context, nextId, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val n = Notification.Builder(context, if (loud) CHANNEL_MESSAGES else CHANNEL)
                .setSmallIcon(icon)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .apply { open?.let { setContentIntent(it) } }
                .build()
            manager.notify(nextId, n)
            nextId = if (nextId >= BASE_ID + 50) BASE_ID else nextId + 1
        }
    }

    /**
     * New chat messages in [roomId]: one notification per room, replaced by the next message, so a
     * busy chat does not fill the shade. A tap opens that room's chat. An emergency rings loud.
     */
    fun postMessages(roomId: String, roomName: String, text: String, unread: Int, urgent: Boolean) {
        val manager = manager ?: return
        runCatching {
            if (!messagesCreated) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_MESSAGES, tr("Paddock messages"), NotificationManager.IMPORTANCE_HIGH)
                        .apply { description = tr("Chat messages in your Paddock rooms") }
                )
                messagesCreated = true
            }
            val icon = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 } ?: android.R.drawable.stat_notify_chat
            val id = messageId(roomId)
            val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.putExtra(EXTRA_MODULE_ID, "paddock")
                    .putExtra(EXTRA_FEATURE_ID, "chat:$roomId")
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(context, id, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val n = Notification.Builder(context, CHANNEL_MESSAGES)
                .setSmallIcon(icon)
                .setContentTitle(roomName)
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .apply {
                    if (unread > 1) setSubText(tr("%1\$s unread", unread))
                    if (urgent) setCategory(Notification.CATEGORY_ALARM)
                    open?.let { setContentIntent(it) }
                }
                .build()
            manager.notify(id, n)
        }
    }

    /** The room's chat is on screen: its message notification has nothing left to say. */
    fun cancelMessages(roomId: String) {
        runCatching { manager?.cancel(messageId(roomId)) }
    }

    /**
     * A push said [name] wrote in [roomId] (contract 51): the message itself comes over Reticulum once
     * Paddock reconnects, and replaces this notification (same id) with its text.
     */
    fun postWakeMessage(roomId: String, roomName: String, name: String): Boolean {
        if (manager == null) return false
        postMessages(roomId, roomName, tr("%1\$s sent you a message. Open it to read it.", name), 0, urgent = false)
        return true
    }

    /**
     * A push said [name] is calling from [roomId]: it rings like a call and opens the room, where
     * Paddock reconnects and the caller, still dialling, gets through; the real ringing notification
     * then takes this one's place (same id as VoiceCall's). Gone by itself when the caller gives up.
     *
     * Only a tap on it answers: the tap opens the page of this one call ([at], when its push came; see
     * Push.tapped), and Paddock calls back. Shown over the lock screen it opens the plain room, where
     * the call rings and waits for the rider.
     */
    fun postWakeCall(roomId: String, roomName: String, name: String, at: Long): Boolean {
        val manager = manager ?: return false
        return runCatching {
            // Its own channel, with the phone's ringtone: woken by a push, Paddock cannot play a ringtone
            // itself (VoiceCall's channel is silent because VoiceCall rings on its own).
            manager.createNotificationChannel(
                NotificationChannel(RING_CHANNEL, tr("Paddock incoming calls"), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = tr("Rings when a rider of your Paddock rooms calls while MOTO-HUB is in the background")
                    setSound(
                        android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE),
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 800, 600, 800, 600)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            )
            val icon = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 } ?: android.R.drawable.sym_call_incoming
            fun page(code: Int, overLock: Boolean) = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                it.putExtra(EXTRA_MODULE_ID, "paddock")
                    .putExtra(EXTRA_FEATURE_ID, if (overLock) "room:$roomId" else "call:$roomId:$at")
                    .putExtra(EXTRA_SHOW_WHEN_LOCKED, overLock)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(context, code, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val n = Notification.Builder(context, RING_CHANNEL)
                .setSmallIcon(icon)
                .setContentTitle(tr("%1\$s is calling", name))
                .setContentText(tr("Paddock · %1\$s. Open to answer.", roomName))
                .setCategory(Notification.CATEGORY_CALL)
                .setAutoCancel(true)
                .setTimeoutAfter(WAKE_CALL_MILLIS)
                .apply {
                    page(WAKE_CALL_ID + 1, false)?.let { setContentIntent(it) }
                    page(WAKE_CALL_ID + 2, true)?.let { setFullScreenIntent(it, true) }
                }
                .build()
            // Rings again and again, like a phone call, until tapped, replaced or timed out.
            n.flags = n.flags or Notification.FLAG_INSISTENT
            manager.notify(WAKE_CALL_ID, n)
            true
        }.getOrDefault(false)
    }

    /** A call notification is on screen: a push's ring, or VoiceCall's own (same id: ringing or in a call). */
    fun callShown(): Boolean =
        runCatching { manager?.activeNotifications?.any { it.id == WAKE_CALL_ID } == true }.getOrDefault(false)

    /**
     * A push from someone who is not in [roomName] (a removed rider): no sound, no screen, one notification
     * replaced by the next, so the push still shows something and nobody can ring this phone with it.
     */
    fun postIgnored(
        roomName: String,
        text: String = tr("Someone who is not in this room tried to ring you. Paddock ignored it.")
    ): Boolean {
        val manager = manager ?: return false
        return runCatching {
            manager.createNotificationChannel(
                NotificationChannel(QUIET_CHANNEL, tr("Paddock ignored rings"), NotificationManager.IMPORTANCE_MIN)
                    .apply { description = tr("Rings from riders who are no longer in your rooms") }
            )
            val icon = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 } ?: android.R.drawable.stat_notify_chat
            manager.notify(
                IGNORED_ID,
                Notification.Builder(context, QUIET_CHANNEL)
                    .setSmallIcon(icon)
                    .setContentTitle(roomName)
                    .setContentText(text)
                    .setAutoCancel(true)
                    .setTimeoutAfter(IGNORED_SHOWN_MILLIS)
                    .build()
            )
            true
        }.getOrDefault(false)
    }

    private var messagesCreated = false

    private fun messageId(roomId: String) = MESSAGES_BASE_ID + (roomId.hashCode() and 0x3FF)

    private companion object {
        const val CHANNEL_MESSAGES = "paddock_messages"
        const val MESSAGES_BASE_ID = 47_200
        const val CHANNEL = "paddock_rooms"
        const val BASE_ID = 47_100
        const val EXTRA_MODULE_ID = "io.motohub.android.extra.OPEN_MODULE_ID"
        const val EXTRA_FEATURE_ID = "io.motohub.android.extra.OPEN_MODULE_FEATURE_ID"
        const val EXTRA_SHOW_WHEN_LOCKED = "io.motohub.android.extra.SHOW_WHEN_LOCKED"
        // VoiceCall's notification id: the call it shows replaces the push's ringing.
        const val RING_CHANNEL = "paddock_ring"
        const val WAKE_CALL_ID = 47_090
        // The caller keeps dialling 90 s (paddock_voice.WOKEN_RING_S).
        const val WAKE_CALL_MILLIS = 90_000L
        const val QUIET_CHANNEL = "paddock_ignored"
        const val IGNORED_ID = 47_095
        const val IGNORED_SHOWN_MILLIS = 10 * 60_000L
    }
}
