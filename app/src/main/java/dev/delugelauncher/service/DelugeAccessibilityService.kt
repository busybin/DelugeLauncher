// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Only exists so the swipe-down gesture can open the notification shade. Android has no
 * public API for that — reflection into StatusBarManager is blocked on modern builds — and
 * `performGlobalAction` is the sanctioned route. The service reads nothing: it ignores every
 * event it receives.
 */
class DelugeAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: DelugeAccessibilityService? = null

        val isConnected: Boolean get() = instance != null

        fun openNotificationShade(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false

        /**
         * Recent tasks, which the home screen cannot open on its own: an app may not start
         * another app's recents. Returns false when the service is off, so the caller can say
         * why nothing happened instead of swallowing the press.
         */
        fun openRecents(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false

        /** Locking the screen has no public API either; this is the sanctioned route. */
        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
        }
    }
}