// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every preference the backup can carry has a declared type. The import path skips a key whose
 * declared type disagrees with this build's, but only for keys it knows: an unknown one is
 * written as-is, under a Key of whatever generic type the file said. A key added to Prefs and
 * forgotten here is therefore a hole, and this test is what closes it.
 *
 * The list below mirrors the literal declarations in Prefs.Keys; the ones built from a
 * constant (the JSON blobs and the four launch keys) are already in IMPORT_TYPES and are
 * covered by [everyDeclaredTypeMatchesItsKey].
 */
class ImportTypesCoverageTest {

    /** name to type, as Prefs declares them. */
    private val declared = mapOf(
        "align_right" to "boolean",
        "alignment" to "string",
        "allow_rotation" to "boolean",
        "always_dark" to "boolean",
        "always_show_az" to "boolean",
        "app_lock_screen_off" to "boolean",
        "app_lock_timeout" to "int",
        "applist_alignment" to "string",
        "applist_folders" to "boolean",
        "applist_folders_at_top" to "boolean",
        "applist_hide_folder_apps" to "boolean",
        "applist_search_bottom" to "boolean",
        "applist_search_enabled" to "boolean",
        "applist_search_hidden" to "boolean",
        "auto_dark" to "boolean",
        "auto_frequent_tag" to "boolean",
        "auto_frequent_words" to "stringSet",
        "auto_keyboard" to "boolean",
        "az_band_height_fraction" to "float",
        "az_band_top_fraction" to "float",
        "az_strip_side" to "string",
        "az_strip_visibility" to "string",
        "clock_default_seeded" to "boolean",
        "close_folder_on_launch" to "boolean",
        "color_scheme" to "string",
        "compact_tap_area" to "boolean",
        "corner_swipe_action" to "string",
        "corner_tap_action" to "string",
        "corner_x_landscape" to "float",
        "corner_x_portrait" to "float",
        "corner_y_landscape" to "float",
        "corner_y_portrait" to "float",
        "daily_opens_day" to "string",
        "daily_opens_json" to "string",
        "deep_freeze_journal" to "string",
        "default_prompt_dismissed" to "boolean",
        "dev_scale_percent" to "int",
        "dim_color" to "int",
        "dim_home_alpha" to "float",
        "dim_others_scrubbing" to "boolean",
        "dim_paused_apps" to "boolean",
        "dim_wallpaper_alpha" to "float",
        "double_tap_to_lock" to "boolean",
        "edge_side" to "string",
        "edge_zone_band_only" to "boolean",
        "edge_zone_inset_auto" to "boolean",
        "edge_zone_inset_dp" to "int",
        "edge_zone_width_dp" to "int",
        "external_control_enabled" to "boolean",
        "external_control_token" to "string",
        "favorites_ever_set" to "boolean",
        "favorites_pad_bottom" to "int",
        "favorites_pad_top" to "int",
        "favorites_source" to "string",
        "focus_json" to "string",
        "font" to "string",
        "font_file" to "string",
        "freeze_applied" to "stringSet",
        "freeze_auto_delay_seconds" to "int",
        "freeze_auto_enabled" to "boolean",
        "freeze_auto_skip_charging" to "boolean",
        "freeze_auto_skip_foreground" to "boolean",
        "freeze_auto_skip_notifications" to "boolean",
        "freeze_channels_json" to "string",
        "freeze_components" to "string",
        "freeze_default_method" to "string",
        "freeze_dialog_ready" to "boolean",
        "freeze_enabled" to "boolean",
        "freeze_labels" to "string",
        "freeze_methods" to "string",
        "freeze_permanent" to "stringSet",
        "freeze_permanent_migrated" to "boolean",
        "freeze_pinned" to "stringSet",
        "freeze_protect" to "boolean",
        "freeze_query" to "string",
        "freeze_run_log_json" to "string",
        "freeze_sort" to "string",
        "freeze_source_filter" to "string",
        "freeze_state_filter" to "string",
        "freeze_system_apps" to "boolean",
        "freeze_unfreeze_on_unlock" to "boolean",
        "frequent_count" to "int",
        "frozen_look" to "string",
        "handover_json" to "string",
        "handover_locked" to "stringSet",
        "haptic_feedback" to "string",
        "haptics_enabled" to "boolean",
        "hide_nav_bar" to "boolean",
        "hide_status_bar" to "boolean",
        "hide_status_bar_applist" to "boolean",
        "hold_scroll" to "boolean",
        "hold_scroll_speed" to "int",
        "home_two_column_landscape" to "boolean",
        "home_two_column_portrait" to "boolean",
        "icon_pack_package" to "string",
        "icon_shape" to "string",
        "icon_side" to "string",
        "icon_size_dp" to "int",
        "item_spacing_dp" to "int",
        "label_size_sp" to "int",
        "last_launch_json" to "string",
        "last_letter_to_line" to "boolean",
        "last_update_check" to "long",
        "last_update_check_failed" to "boolean",
        "last_update_prompt" to "long",
        "layout_defaults_version" to "int",
        "limit_frozen_day" to "string",
        "limit_frozen_json" to "string",
        "list_two_column_landscape" to "boolean",
        "list_two_column_portrait" to "boolean",
        "mark_work_apps" to "boolean",
        "network_applied" to "stringSet",
        "network_block_new_apps" to "boolean",
        "network_blocked" to "stringSet",
        "network_last_sync" to "long",
        "network_mode" to "string",
        "network_pending" to "stringSet",
        "network_unknown" to "stringSet",
        "network_unrestricted" to "stringSet",
        "night_end_hour" to "int",
        "night_start_hour" to "int",
        "notification_badges" to "boolean",
        "notification_color" to "int",
        "notification_panel" to "boolean",
        "notification_preview" to "boolean",
        "notification_text_sp" to "int",
        "now_playing_enabled" to "boolean",
        "now_playing_height_dp" to "int",
        "now_playing_pad_bottom" to "int",
        "now_playing_pad_top" to "int",
        "one_folder_open" to "boolean",
        "open_limits_json" to "string",
        "pinch_to_resize" to "boolean",
        "private_space_section" to "boolean",
        "quick_launch_left_action" to "string",
        "quick_launch_right_action" to "string",
        "recent_section" to "boolean",
        "recent_section_count" to "int",
        "reduce_motion" to "boolean",
        "release_to_launch" to "boolean",
        "ripple_damping" to "float",
        "ripple_speed" to "float",
        "ripple_stiffness" to "float",
        "screenshot_mode" to "boolean",
        "scrub_bubble_shape" to "string",
        "scrub_reach" to "float",
        "scrub_style" to "string",
        "section_top_percent" to "int",
        "shortcut_swipe" to "string",
        "show_alphabet" to "boolean",
        "show_app_icons" to "boolean",
        "show_favorite_icons" to "boolean",
        "show_favorite_labels" to "boolean",
        "show_list_headers" to "boolean",
        "show_settings_row" to "boolean",
        "side_padding_dp" to "int",
        "sleep_rules_json" to "string",
        "sort_by_usage" to "boolean",
        "status_bar_peek_seconds" to "int",
        "stay_after_private_unlock" to "boolean",
        "strip_follows_past_ends" to "boolean",
        "swipe_for_shortcuts" to "boolean",
        "swipe_up_opens_list" to "boolean",
        "swipe_up_opens_search" to "boolean",
        "text_color_custom" to "int",
        "text_color_mode" to "string",
        "text_shadow" to "boolean",
        "text_shadow_strength" to "int",
        "themed_icons" to "boolean",
        "two_column_labels" to "string",
        "update_auto_check" to "boolean",
        "update_consent" to "int",
        "update_known_version" to "int",
        "update_prompted_version" to "int",
        "wallpaper_blur_dp" to "int",
        "web_search_fallback" to "boolean",
        "welcome_seen" to "boolean",
        "widget_height_auto" to "boolean",
        "widget_height_dp" to "int",
        "widget_id" to "int",
        "widget_ids" to "string",
        "widget_offset_x_dp" to "int",
        "widget_pad_bottom" to "int",
        "widget_pad_top" to "int",
        "widget_position" to "int",
        "widget_providers" to "string",
        "widget_side_padding_dp" to "int",
        "widgets_stacked" to "boolean",
    )

    @Test
    fun `every literal key in Prefs has an entry in IMPORT_TYPES`() {
        val missing = declared.keys.filterNot { it in IMPORT_TYPES }
        assertEquals("keys with no declared import type: $missing", emptyList<String>(), missing)
    }

    @Test
    fun `everyDeclaredTypeMatchesItsKey`() {
        val wrong = declared.filter { (name, type) -> IMPORT_TYPES[name] != null && IMPORT_TYPES[name] != type }
        assertEquals("keys declared with the wrong type: $wrong", emptyMap<String, String>(), wrong)
    }

    @Test
    fun `the nickname table this round added is a string`() {
        // The one key the full scan found missing, so it gets its own line: a search nickname
        // is a JSON object of component key to text.
        assertTrue("search_nicknames_json" in IMPORT_TYPES)
        assertEquals("string", IMPORT_TYPES["search_nicknames_json"])
    }

    /**
     * The same question, asked of the source rather than of a copied list.
     *
     * [declared] above is typed by hand, so it can only catch a key someone remembered to add
     * there — which is exactly the failure this test exists to catch. This one reads the two
     * files that declare keys and derives the names from them, so a key added to Prefs and
     * forgotten in IMPORT_TYPES fails here without anyone maintaining a mirror.
     *
     * Both spellings are read: the literal inside stringPreferencesKey("..."), and the
     * PREF_ constants those strings are hoisted into so export and import agree on them.
     */
    @Test
    fun `every key the source declares has an entry in IMPORT_TYPES`() {
        // Gradle runs the unit tests from the module directory, but a fallback keeps this from
        // reporting a false pass if that ever changes.
        val roots = listOf(
            java.io.File("src/main/java/dev/delugelauncher/data"),
            java.io.File("app/src/main/java/dev/delugelauncher/data"),
        )
        val root = roots.firstOrNull { it.isDirectory }
        assertTrue("test cannot see the sources; looked in $roots", root != null)
        val sources = listOf("Prefs.kt", "PrivateSpaceExport.kt").map { java.io.File(root, it) }
        val missingSources = sources.filterNot { it.isFile }
        assertEquals("test cannot see the sources: $missingSources", emptyList<java.io.File>(), missingSources)

        // Only declarations — `val NAME = stringPreferencesKey(...)` — count. A key built
        // inside a function is a one-off for a migration or a cache and is deliberately not
        // part of the backup; freeze_lifted is one, read once to migrate the old freeze list.
        val declaration = Regex(
            """(?:val|const val) [A-Z0-9_]+ = \w+PreferencesKey\((?:"([a-z0-9_]+)"|(PREF_[A-Z0-9_]+))\)""",
        )
        val constValue = Regex("""const val (PREF_[A-Z0-9_]+) = "([a-z0-9_]+)"""")
        val text = sources.joinToString("\n") { it.readText() }
        val fromConstants = constValue.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
        val names = declaration.findAll(text).mapNotNull { match ->
            match.groupValues[1].takeIf { it.isNotEmpty() }
                ?: fromConstants[match.groupValues[2]]
        }.toSet()

        assertTrue("no keys parsed; the regexes no longer match the source", names.size > 100)
        val missing = names.filterNot { it in IMPORT_TYPES }.sorted()
        assertEquals("keys with no declared import type: $missing", emptyList<String>(), missing)
    }

    @Test
    fun `every const-sourced key is never exported or stripped`() {
        // The PREF_-built keys are the structural tables — the ones whose values can carry
        // another profile's app keys. Each must be fenced one way or the other: listed in
        // NEVER_EXPORT (never travels) or named in a stripPrivateSpaceFromExport branch
        // (travels with private keys removed). A new table added as a bare literal avoids
        // this net, which is exactly how the journal and nickname leaks shipped — so new
        // structural keys go through a PREF_ const and land here.
        val roots = listOf(
            java.io.File("src/main/java/dev/delugelauncher/data"),
            java.io.File("app/src/main/java/dev/delugelauncher/data"),
        )
        val root = roots.firstOrNull { it.isDirectory }
        assertTrue("test cannot see the sources; looked in $roots", root != null)
        val prefsText = java.io.File(root, "Prefs.kt").readText()
        val exportText = java.io.File(root, "PrivateSpaceExport.kt").readText()
        val constValue = Regex("""const val (PREF_[A-Z0-9_]+) = "([a-z0-9_]+)" """.trim())
        val fromConstants = (constValue.findAll(prefsText + "\n" + exportText))
            .associate { it.groupValues[1] to it.groupValues[2] }
        assertTrue("no consts parsed", fromConstants.size > 15)

        val constKeyDecl = Regex("""val [A-Z0-9_]+ = \w+PreferencesKey\((PREF_[A-Z0-9_]+)\)""")
        val structural = constKeyDecl.findAll(prefsText)
            .mapNotNull { fromConstants[it.groupValues[1]] }
            .toSet()
        assertTrue("no const-sourced keys parsed", structural.size > 15)

        // Anchored on a closing paren at line start: comments inside the block carry
        // parentheses of their own ("hardened (deep) freeze") that stop a lazy match early.
        val neverBlock = Regex("""NEVER_EXPORT = setOf\((.*?)\n\)""", RegexOption.DOT_MATCHES_ALL)
            .find(prefsText)?.groupValues?.get(1).orEmpty()
        val neverNames = Regex(""""([a-z0-9_]+)"""").findAll(neverBlock.lines()
            .joinToString("\n") { it.substringBefore("//") })
            .map { it.groupValues[1] }.toSet()
        assertTrue("no NEVER names parsed", neverNames.size > 20)

        val stripStart = exportText.indexOf("fun stripPrivateSpaceFromExport")
        assertTrue("strip function not found", stripStart >= 0)
        val stripBody = exportText.substring(stripStart)
            .substringBefore("\n/**")
        val stripped = Regex("""PREF_[A-Z0-9_]+""").findAll(stripBody)
            .mapNotNull { fromConstants[it.value] }.toSet()
        assertTrue("no stripped names parsed", stripped.size > 15)

        val fenced = neverNames + stripped
        val open = structural.filterNot { it in fenced }.sorted()
        assertEquals("structural keys neither NEVER_EXPORT nor stripped: $open", emptyList<String>(), open)
    }
}
