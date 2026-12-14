// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.home

object HomeLayout {
    const val WIDGETS = "widgets"
    const val NOW_PLAYING = "nowplaying"
    private const val LONE_PREFIX = "widget:"

    fun lone(widgetId: Int) = "$LONE_PREFIX$widgetId"

    fun loneId(token: String): Int? =
        if (token.startsWith(LONE_PREFIX)) token.removePrefix(LONE_PREFIX).toIntOrNull() else null

    fun default(widgetPosition: Int, hasWidget: Boolean): List<Pair<String, Int>> =
        listOf(WIDGETS to widgetPosition, NOW_PLAYING to if (hasWidget) widgetPosition else 0)

    fun parse(raw: String?, widgetPosition: Int, hasWidget: Boolean): List<Pair<String, Int>> {
        val stored = raw?.lineSequence()?.mapNotNull { line ->
            val tab = line.lastIndexOf('\t')
            if (tab <= 0) return@mapNotNull null
            val pos = line.substring(tab + 1).toIntOrNull() ?: return@mapNotNull null
            line.substring(0, tab) to pos.coerceAtLeast(0)
        }?.distinctBy { it.first }?.toList()
        if (stored.isNullOrEmpty()) return default(widgetPosition, hasWidget)
        val missing = default(widgetPosition, hasWidget).filter { (token, _) -> stored.none { it.first == token } }
        return stored + missing
    }

    fun encode(layout: List<Pair<String, Int>>): String =
        layout.joinToString("\n") { (token, pos) -> "$token\t$pos" }

    fun <R> interleave(
        favorites: List<R>,
        layout: List<Pair<String, Int>>,
        special: (String) -> R?,
    ): List<R> {
        val out = ArrayList<R>(favorites.size + layout.size)
        for (i in 0..favorites.size) {
            layout.forEach { (token, pos) ->
                val at = pos.coerceAtMost(favorites.size)
                if (at == i) special(token)?.let(out::add)
            }
            if (i < favorites.size) out += favorites[i]
        }
        return out
    }

    fun <R> fromOrder(
        order: List<R>,
        tokenOf: (R) -> String?,
        previous: List<Pair<String, Int>>,
    ): List<Pair<String, Int>> {
        var favoritesSoFar = 0
        val placed = ArrayList<Pair<String, Int>>()
        order.forEach { item ->
            val token = tokenOf(item)
            if (token == null) favoritesSoFar++ else placed += token to favoritesSoFar
        }
        val shown = placed.map { it.first }.toSet()
        return placed + previous.filter { it.first !in shown }
    }

    fun detach(layout: List<Pair<String, Int>>, widgetId: Int): List<Pair<String, Int>> {
        val token = lone(widgetId)
        if (layout.any { it.first == token }) return layout
        val slot = layout.indexOfFirst { it.first == WIDGETS }
        if (slot < 0) return layout + (token to 0)
        return layout.toMutableList().apply { add(slot + 1, token to layout[slot].second) }
    }

    fun attach(layout: List<Pair<String, Int>>, widgetId: Int): List<Pair<String, Int>> =
        layout.filterNot { it.first == lone(widgetId) }

    fun loneIds(layout: List<Pair<String, Int>>): List<Int> = layout.mapNotNull { loneId(it.first) }
}
