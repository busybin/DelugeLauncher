// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

/**
 * One source of truth for where the A-Z strip sits, so the letter your finger is on is the
 * letter that lights up. The strip occupies a band — by default the vertical span of the
 * favorites list — rather than the whole screen, so scrubbing never asks for a stretch.
 */
object ScrubberGeometry {

    /**
     * How much of the screen the strip may take.
     *
     * Half. That is where a thumb rests and where 26 letters are still worth aiming at; a
     * strip the height of the viewport asks the hand to move rather than the finger.
     *
     * Every band goes through here — the favorites' span, a range set by hand, the fallback
     * — so no arrangement can quietly make it taller again.
     */
    const val MAX_HEIGHT_FRACTION = 0.5f

    /**
     * Where the fallback band starts.
     *
     * Low rather than high: the strip is a thumb control, and a thumb lives at the bottom of
     * a tall screen. At the top it sat in the part of the screen the hand travels to reach.
     */
    const val FALLBACK_TOP_FRACTION = 0.42f
    const val FALLBACK_HEIGHT_FRACTION = MAX_HEIGHT_FRACTION

    /** [band] with its height no more than [MAX_HEIGHT_FRACTION] of [viewportPx]. */
    fun capHeight(band: ScrubBand, viewportPx: Float): ScrubBand {
        if (viewportPx <= 0f || band.heightPx <= 0f) return band
        val max = viewportPx * MAX_HEIGHT_FRACTION
        if (band.heightPx <= max) return band
        // Cropped around the band's own middle: keeping the bottom glued the strip to the
        // floor whenever the favorites ran long, and keeping the top parked it up high.
        // The middle of what it belongs to is the only end that is never wrong.
        val center = (band.topPx + band.bottomPx) / 2f
        val top = (center - max / 2f).coerceIn(0f, (viewportPx - max).coerceAtLeast(0f))
        return ScrubBand(top, max)
    }

    /**
     * [band] with its height no less than [MAX_HEIGHT_FRACTION] of [viewportPx].
     *
     * A band shorter than this is a strip of a few letters squeezed into a corner — with
     * only a handful of apps installed, or an alphabet that stops well short of Z, the
     * favorites' span is a few rows high and sits wherever the favorites are. Growing
     * downward from its top keeps it attached to what it belongs to instead of dropping it
     * somewhere unrelated.
     */
    fun floorHeight(band: ScrubBand, viewportPx: Float): ScrubBand {
        if (viewportPx <= 0f || band.heightPx <= 0f) return band
        val min = viewportPx * MAX_HEIGHT_FRACTION
        if (band.heightPx >= min) return band
        val height = min.coerceAtMost(viewportPx)
        return ScrubBand(band.topPx.coerceIn(0f, (viewportPx - height).coerceAtLeast(0f)), height)
    }

    fun indexForY(y: Float, topPx: Float, heightPx: Float, count: Int): Int {
        if (count <= 0 || heightPx <= 0f) return 0
        val idx = ((y - topPx) / (heightPx / count)).toInt()
        return idx.coerceIn(0, count - 1)
    }

    /** True while [y] is within the band, rather than clamped to one of its ends. */
    fun isWithin(y: Float, topPx: Float, heightPx: Float): Boolean =
        heightPx > 0f && y >= topPx && y <= topPx + heightPx

    /**
     * The band the strip should take, given where the favorites are.
     *
     * Normally exactly their span — the strip sits beside what it belongs to. But the favorites
     * are as tall as there are favorites, and one of them is one row: the whole alphabet then
     * has a row's height to divide between its letters, which is a strip with nothing in it
     * anyone could hit or read. Below a minimum it grows around its own middle instead, so it
     * stays where the favorites are without being their size.
     */
    fun bandForFavorites(
        topPx: Float,
        bottomPx: Float,
        viewportPx: Float,
        minHeightPx: Float,
        ceilingPx: Float = 0f,
        floorPx: Float = viewportPx,
    ): ScrubBand {
        val height = (bottomPx - topPx).coerceAtLeast(0f)
        if (viewportPx <= 0f) return ScrubBand(topPx, height)
        // A measurement taken mid-move can run past the screen, and the letters past its edge
        // could then never be reached. Kept on screen the way a hand-set band is.
        if (height >= minHeightPx) {
            val fitted = height.coerceAtMost(viewportPx)
            val top = topPx.coerceIn(0f, (viewportPx - fitted).coerceAtLeast(0f))
            val window = floorPx - ceilingPx
            if (window >= minHeightPx && window < fitted) {
                val capped = window.coerceAtMost(viewportPx)
                val low = ceilingPx.coerceIn(0f, (viewportPx - capped).coerceAtLeast(0f))
                val high = (floorPx - capped).coerceAtMost(viewportPx - capped)
                return ScrubBand(if (high >= low) top.coerceIn(low, high) else low, capped)
            }
            return ScrubBand(top, fitted)
        }
        val wanted = minHeightPx.coerceAtMost(viewportPx)
        val center = (topPx + bottomPx) / 2f
        val low = ceilingPx.coerceIn(0f, viewportPx - wanted)
        val high = (floorPx - wanted).coerceAtMost(viewportPx - wanted)
        val top = if (high >= low) (center - wanted / 2f).coerceIn(low, high) else low
        return ScrubBand(top, wanted)
    }

    /** Screen-space center of the letter at [index]. */
    fun letterCenterY(index: Int, topPx: Float, heightPx: Float, count: Int): Float {
        if (count <= 0) return topPx
        val spacing = heightPx / count
        return topPx + index * spacing + spacing / 2f
    }

    /**
     * The stretch of [band] where no letter is drawn, because the corner button sits over it.
     *
     * A gap rather than a squeeze. The letters either side keep the positions [indexForY]
     * maps a finger to, so the letter under the fingertip is the one that lights and the one
     * that swells. Squeezing the alphabet into what is left of the band instead moves every
     * letter below the squeeze away from the finger — which is what the touch zone used to
     * suffer whenever the button shared the strip's side, since it scrubbed through the
     * squeezed band while the app list went on drawing the true one.
     *
     * Null when the button is off screen, on the far side from the strip, or clear of the
     * band altogether.
     */
    fun coveredSpan(
        band: ScrubBand,
        /** The button's span in the same space as [band]; ignored when [buttonOnScreen] is false. */
        buttonTopPx: Float,
        buttonBottomPx: Float,
        /** Where the button sits across the screen, which is what says which half it is in. */
        buttonCenterX: Float,
        buttonOnScreen: Boolean,
        viewportWidthPx: Int,
        viewportHeightPx: Int,
        /** Which side the strip is drawn on, so only a button sharing it is kept clear of. */
        stripOnLeft: Boolean,
        /** The daylight kept between the button and the nearest letter. */
        marginPx: Float,
    ): ClosedFloatingPointRange<Float>? {
        if (!buttonOnScreen || band.heightPx <= 0f) return null
        // Measured, not stored: the button is dragged freely now, so which half it sits in
        // is read off where it is.
        val buttonOnLeft = viewportWidthPx <= 0 || buttonCenterX * 2f < viewportWidthPx.toFloat()
        if (stripOnLeft != buttonOnLeft) return null
        val buttonOnTop = viewportHeightPx > 0 &&
            (buttonTopPx + buttonBottomPx) < viewportHeightPx.toFloat()
        val cut = if (buttonOnTop) buttonBottomPx + marginPx else buttonTopPx - marginPx
        // Clear of the band: a button above it or below it covers nothing, and one that
        // swallows the whole band leaves no room for letters whichever end it is judged from.
        if (cut <= band.topPx || cut >= band.bottomPx) return null
        return if (buttonOnTop) band.topPx..cut else cut..band.bottomPx
    }
}

/** The vertical band the strip is laid out in, in screen pixels. */
data class ScrubBand(val topPx: Float, val heightPx: Float) {
    val bottomPx: Float get() = topPx + heightPx

    companion object {
        fun fallbackFor(viewportHeightPx: Int) = ScrubBand(
            topPx = viewportHeightPx * ScrubberGeometry.FALLBACK_TOP_FRACTION,
            heightPx = viewportHeightPx * ScrubberGeometry.FALLBACK_HEIGHT_FRACTION,
        )
    }
}