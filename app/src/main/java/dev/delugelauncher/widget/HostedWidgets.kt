// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.widget

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow

/**
 * Where the hosted widgets are right now, so a touch that lands on the edge strip can be told
 * from one meant for the widget underneath it.
 *
 * The strip is drawn over the home screen, and where two siblings overlap Compose asks only the
 * top one. Leaving the down unconsumed changes nothing: the widget was never offered the touch
 * to begin with. So the strip has to know a widget is there, and hand it the tap itself.
 *
 * A real hosted view gets a synthetic DOWN/UP. The dead and locked pages are Compose surfaces,
 * so they register a tap handler instead. Both kinds answer the same question from the strip.
 *
 * Plain fields rather than state. This is read once per touch, and nothing should recompose
 * because a widget moved.
 */
class HostedWidgets {

    private class Placed(
        val coordinates: LayoutCoordinates,
        val alive: () -> Boolean,
        val dispatch: (Offset, Long, Long) -> Unit,
    ) {
        /** A detector that missed the real UP must not turn this one tap into a long press. */
        var lastDeliveredMs = 0L
    }

    // Insertion-ordered: widgets register on every layout pass, and the most recently
    // placed one is the topmost — a plain HashMap made overlapping pages a coin flip.
    private val placed = LinkedHashMap<Any, Placed>()

    /** Only the widget that was handed a tap is silenced, never the others. */
    fun recentlyDelivered(key: Any, withinMs: Long = 800L): Boolean {
        val at = placed[key]?.lastDeliveredMs ?: return false
        return SystemClock.uptimeMillis() - at in 0..withinMs
    }

    /** A real AppWidgetHostView. [coordinates] are re-read at each touch as the widget moves. */
    fun place(key: Any, coordinates: LayoutCoordinates, view: () -> LongPressFrameLayout?) {
        // Re-registration goes to the end of the order: layout visits pages topmost last.
        placed.remove(key)
        placed[key] = Placed(
            coordinates,
            alive = {
                view()?.let { it.isAttachedToWindow && it.isShown && it.childCount > 0 } ?: false
            },
            dispatch = { at, down, up -> deliverToView(view(), at, down, up) },
        )
    }

    /** A Compose page standing in for a widget: a frozen or locked provider. */
    fun placeTap(key: Any, coordinates: LayoutCoordinates, tap: (Offset) -> Unit) {
        placed.remove(key)
        placed[key] = Placed(coordinates, alive = { true }, dispatch = { at, _, _ -> tap(at) })
    }

    fun remove(key: Any) {
        placed.remove(key)
    }

    /** The widget showing at [windowPosition], or null when there is none. */
    fun at(windowPosition: Offset): Tap? {
        // Newest registration first: where pages overlap, the topmost one was placed last.
        for ((key, entry) in placed.entries.reversed()) {
            val coordinates = entry.coordinates
            if (!coordinates.isAttached || !entry.alive()) continue
            // Clipped to what is on screen, so the pager's neighbouring pages do not count.
            if (!coordinates.boundsInWindow().contains(windowPosition)) continue
            // A new DOWN starts a new gesture: a suppression left by the last handed tap
            // must not swallow a genuine long press a few hundred milliseconds later.
            entry.lastDeliveredMs = 0L
            return Tap(this, key, coordinates.windowToLocal(windowPosition))
        }
        return null
    }

    /** A tap owed to one widget, at one place on it. */
    class Tap internal constructor(
        private val owner: HostedWidgets,
        private val key: Any,
        private val at: Offset,
    ) {
        /**
         * Gives the widget the tap, timed as the real ones were for a synthetic view press.
         *
         * The touch itself cannot be passed on: by the time it is known to be a tap, the strip
         * has had all of it.
         */
        fun deliver(downTime: Long, upTime: Long) {
            owner.placed[key]?.dispatch?.invoke(at, downTime, upTime)
            owner.placed[key]?.lastDeliveredMs = SystemClock.uptimeMillis()
        }
    }

    private fun deliverToView(view: LongPressFrameLayout?, at: Offset, downTime: Long, upTime: Long) {
        view ?: return
        // A tap is by definition shorter than a long press. Never hand a widget a synthetic
        // press that its own GestureDetector would read as a hold because the strip spent
        // time deciding which gesture this was.
        val release = minOf(upTime, downTime + MAX_TAP_MS)
        for (action in intArrayOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val time = if (action == MotionEvent.ACTION_DOWN) downTime else release
            val event = MotionEvent.obtain(downTime, time, action, at.x, at.y, 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            view.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    private companion object {
        const val MAX_TAP_MS = 200L
    }
}
