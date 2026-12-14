package dev.delugelauncher.ui.common

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

internal val AbsoluteTopLeft = Alignment { _, _, _ -> IntOffset(0, 0) }

internal val AbsoluteTopRight =
    Alignment { size, space, _ -> IntOffset(space.width - size.width, 0) }

internal val AbsoluteCenterLeft =
    Alignment { size, space, _ -> IntOffset(0, (space.height - size.height) / 2) }

internal val AbsoluteCenterRight =
    Alignment { size, space, _ ->
        IntOffset(space.width - size.width, (space.height - size.height) / 2)
    }

internal fun physicalStartEnd(rtl: Boolean, left: Dp, right: Dp): Pair<Dp, Dp> =
    if (rtl) right to left else left to right
