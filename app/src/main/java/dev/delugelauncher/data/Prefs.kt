// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dev.delugelauncher.ui.home.HomeLayout
import dev.delugelauncher.ui.theme.DEFAULT_SHADOW_STRENGTH
import dev.delugelauncher.ui.theme.SHADOW_STRENGTH_RANGE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

enum class EdgeSide { LEFT, RIGHT, BOTH, NONE }

/** How the A-Z strip moves under a fingertip. */
enum class ScrubStyle { BELL, RIPPLE }

/**
 * How far the A-Z wave and its bubble may be pulled in or pushed out, as a multiple of the
 * reach the strip was built around.
 */
const val MIN_SCRUB_REACH = 0.5f
const val MAX_SCRUB_REACH = 1.5f

/** The bubble that shows the letter under a finger on the A-Z strip, or none at all. */
enum class ScrubBubbleShape { ROUNDED, CIRCLE, SQUARE, HIDDEN }

/**
 * Tunables for the ripple strip's wave simulation.
 *
 * @property speed how fast ripples travel along the strip, in letters per second
 * @property damping how quickly they die out (1/s); low values ring for longer
 * @property stiffness how hard the strip is pulled toward the bell under the finger; low
 *   values lag and wobble, high values track tightly
 */
data class RippleParams(
    val speed: Float = 30f,
    val damping: Float = 20f,
    val stiffness: Float = 600f,
) {
    companion object {
        val SPEED_RANGE = 4f..60f
        val DAMPING_RANGE = 0.5f..40f
        val STIFFNESS_RANGE = 5f..1200f
    }
}

/**
 * Which way an app row is swiped to reach the shortcuts it publishes.
 *
 * A direction and not a switch because only one of the two does anything, and which one should
 * be the useful one is a question about the hand holding the phone.
 */
enum class ShortcutSwipe { OFF, RIGHT, LEFT }

/**
 * How an app that is frozen, or paused the way a frozen one reads, is drawn in the lists.
 *
 * NORMAL draws it like any other row. DIMMED fades the icon and the name, which is what the
 * launcher always did. GREYSCALE drains the icon's colour instead: a fade is hard to tell
 * from a washed-out screen in daylight, while a colourless icon stays recognisable.
 */
enum class FrozenLook { NORMAL, DIMMED, GREYSCALE }

/**
 * The stored look, falling back to the old "grey out paused apps" switch for installs and
 * backups made before it became a three-way choice. A switched-off legacy value meant
 * "draw it like any other", so NORMAL is the match, not DIMMED.
 */
internal fun frozenLookOf(stored: String?, legacyDim: Boolean?): FrozenLook =
    stored?.let { name -> runCatching { FrozenLook.valueOf(name) }.getOrNull() }
        ?: if (legacyDim == false) FrozenLook.NORMAL else FrozenLook.DIMMED

/** Which edge favorites and app rows line up against. */
enum class HomeAlignment { LEFT, CENTER, RIGHT }

/** Which side of an app's name its icon sits on. */
enum class IconSide { LEFT, RIGHT, BELOW }

/** The palette the launcher draws itself in. Deluge blue until told otherwise. */
enum class ColorSchemeChoice {
    DELUGE_BLUE,
    DYNAMIC,
    RED,
    ORANGE,
    YELLOW,
    GREEN,
    TEAL,
    PURPLE,
    PINK,
}

/** The two swipe directions under the favorites that can launch an app. */
enum class QuickLaunchSlot { LEFT, RIGHT }

/** Which edge an app is carried in from when it is opened by a sideways swipe. */

/**
 * Where the favorites section gets its apps.
 *
 * FREQUENT is the same section drawn from what has actually been opened, so everything that
 * renders a favorite renders one of these too — it is the list that is computed, not the row.
 */
enum class FavoritesSource { MANUAL, FREQUENT }

/** Enough to be a shortlist, not so many that the section becomes the app list again. */
val FREQUENT_RANGE = 3..12

fun frequentHomeKeys(
    pinnedInOrder: List<String>,
    counts: Map<String, Int>,
    excluded: Set<String>,
    pinnedKeys: Set<String>,
    eligibleKeys: Set<String>,
    labels: Map<String, String>,
    frequentCount: Int,
): List<String> =
    pinnedInOrder + counts.entries
        .filter { it.value > 0 && it.key in eligibleKeys && it.key !in excluded && it.key !in pinnedKeys }
        .sortedWith(
            compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenBy { (labels[it.key] ?: it.key).lowercase(java.util.Locale.ROOT) }
                .thenBy { it.key }
        )
        .take(frequentCount)
        .map { it.key }

/**
 * How far down the viewport a scrubbed letter may be parked.
 *
 * Nearly the whole screen. The top is the top, and the only reason to stop short of the
 * bottom is that past this the letter's own row is half off the screen and there is nothing
 * under it to read — which is a broken state rather than a taste anyone holds.
 */
val SECTION_TOP_RANGE = 0..90

/** Rows a second a held letter walks the list at. */
val HOLD_SCROLL_RANGE = 1..12

/** Past about this the strip is being pushed off the edge it belongs to. */
val EDGE_ZONE_INSET_RANGE = 0..32

/** Enough to be a list of what is new, short of being a second app list. */
val RECENT_SECTION_RANGE = 3..15

/** Readable at arm's length without turning a row into a paragraph. */
val NOTIFICATION_TEXT_SP_RANGE = 8..24
enum class AppFont { SYSTEM, SANS_SERIF, SERIF, MONOSPACE, CUSTOM }

/** AUTO picks light or dark text from the wallpaper's own colors. */
enum class TextColorMode { AUTO, LIGHT, DARK, MATERIAL, CUSTOM }

/**
 * The mask an icon is drawn through.
 *
 * SYSTEM leaves the drawable alone, which means whatever shape the device already applies.
 * The rest re-mask an adaptive icon's own layers; an icon that is not adaptive has no safe
 * zone to cut into, so it is left as it is whatever this says.
 */
enum class IconShape { SYSTEM, CIRCLE, ROUNDED, SQUARE }

/** Which of the four two-column switches is meant. */
enum class TwoColumnSlot { HOME_PORTRAIT, HOME_LANDSCAPE, LIST_PORTRAIT, LIST_LANDSCAPE }

/**
 * Where a name goes in a half cell too narrow to keep it beside its icon.
 *
 * A name beside its icon reads like the rest of the launcher; an icon over its name reads like
 * a grid. Which of the two someone wants on a small screen is not something the width decides
 * for them, so both are offered and the width only says when the question comes up.
 */
enum class TwoColumnLabels {
    /** The width decides: a narrow cell puts a folder's name under its icon, an app's beside it. */
    AUTO,
    BESIDE,
    UNDER,
}

/** What a slot does: the corner button's tap, its slide up, either swipe under the favorites. */
enum class CornerAction {
    /** Opens the app chosen for that slot. */
    OPEN_APP,
    /** Opens the shortcut chosen for that slot. */
    OPEN_SHORTCUT,
    APP_LIST,
    SEARCH,
    /** Starts the phone's voice assistant listening. */
    ASSISTANT,
    CAMERA,
    FLASHLIGHT,
    SHADE,
    /** The launcher's own notification panel, rather than the system shade. */
    NOTIFICATIONS,
    LOCK,
    /** Puts every app in the freeze list back under its chosen method. */
    FREEZE_ALL,
    /** Pauses everything in the freeze list; the list itself is left alone. */
    UNFREEZE_ALL,
    /** Nothing at all. */
    DO_NOTHING,
}

/** Which gesture a picker is binding a target for. */
enum class SlotTarget { CORNER_TAP, CORNER_SWIPE, QUICK_LEFT, QUICK_RIGHT }

/** What kind of target a picker lists. */
enum class SlotKind { APP, SHORTCUT }

/** Whether picking this action needs a target first — nothing is stored until one is picked. */
fun CornerAction.targetKind(): SlotKind? = when (this) {
    CornerAction.OPEN_APP -> SlotKind.APP
    CornerAction.OPEN_SHORTCUT -> SlotKind.SHORTCUT
    else -> null
}

/** When the A-Z strip shows on the home screen itself. */
enum class AzStripVisibility { NEVER, LANDSCAPE, ALWAYS }

/** Which side the A-Z strip is drawn on. The scrub gesture has its own setting. */
enum class AzStripSide { LEFT, RIGHT, BOTH }

/** How hard the launcher taps back: silent, or three strengths. */
enum class HapticFeedback { OFF, LIGHT, MEDIUM, STRONG }

/** Whether the freeze screen is showing user apps or system apps. */
/**
 * Which screen of rows the freeze list is showing: the main profile's own apps, its system
 * apps, or everything that lives in another profile. Three exclusive buckets, so every row
 * the app can freeze is reachable from exactly one of them.
 */
enum class FreezeSourceFilter { USER, SYSTEM, OTHER_PROFILE }

/** The second freeze-screen filter: everything, frozen, awake, or only the permanent rows. */
enum class FreezeStateFilter { ALL, FROZEN, UNFROZEN, PERMANENT }

/** How the freeze screen orders what it shows. */
enum class FreezeSort {
    NAME_ASC,
    NAME_DESC,
    /** Newest install first. */
    INSTALLED,
    /** Most recently updated first. */
    UPDATED,
}

/** Whether this order needs each package's install and update times, which are read in one pass. */
fun FreezeSort.needsTimes(): Boolean = this == FreezeSort.INSTALLED || this == FreezeSort.UPDATED

private const val PREFS_NAME = "deluge_prefs"

/** How many last-launch timestamps are kept; the oldest fall off when the map is full. */
private const val MAX_LAST_LAUNCH_KEYS = 500

/** The local calendar day the daily-open counts and limit freezes belong to. */
internal fun localDay(nowMillis: Long = System.currentTimeMillis()): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT)
        .format(java.util.Date(nowMillis))

@Volatile
private var store: DataStore<Preferences>? = null
private val storeLock = Any()

/**
 * The one store for the whole process: two open on the same file is an error.
 *
 * Built by hand rather than through the property delegate because recovering from a damaged
 * file needs to know where the file is, and the delegate's corruption handler is never told.
 * Without one, a file that does not parse throws on every read, which for a home app is a
 * crash at every start and a phone stuck restarting it.
 */
private val Context.dataStore: DataStore<Preferences>
    get() = store ?: synchronized(storeLock) {
        store ?: applicationContext.let { app ->
            val file = app.preferencesDataStoreFile(PREFS_NAME)
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler {
                    val salvaged = salvageFile(file)
                    if (salvaged.lost) PrefsSalvage.markDamaged()
                    salvaged.preferences
                },
                produceFile = { file },
            )
        }.also { store = it }
    }

/** Bumped only if the shape of an exported file changes, so an old one can be refused. */
private const val EXPORT_FORMAT = 1

/** A minute of screen-off before the automatic freeze runs, until the user says otherwise. */
private const val DEFAULT_FREEZE_DELAY_SECONDS = 60

/** The range developer mode may fake the screen density to, in percent. */
const val MIN_DEV_SCALE = 70
const val MAX_DEV_SCALE = 150

/** The backup's language entry, which lives outside the store — see exportJson. */
private const val PREF_LANGUAGE = "language"

/** Store keys that are modes, not settings, and must never travel in a backup. */
private val NEVER_EXPORT = setOf(
    "screenshot_mode",
    // A debugging lens on this phone's screen, not a preference: restoring it elsewhere would
    // make the launcher look wrong on a device that never asked for it.
    "dev_scale_percent",
    // Records of what this device has already asked the release page and been told. A setting
    // moved to another phone says nothing about that phone's build, so restoring them there
    // would suppress an update prompt that is still owed.
    "last_update_check",
    "last_update_check_failed",
    "update_known_version",
    "update_prompted_version",
    // Which apps this device has frozen is a fact about this device, not a preference:
    // restored elsewhere it would grey out apps that were never touched.
    "freeze_methods",
    // Which of them are frozen right now is even more of a device fact.
    "freeze_applied",
    // A pin names a row on this device's freeze list, and the list itself is not exported
    // here. The freeze list's own export carries pins; a settings backup must not.
    "freeze_pinned",
    // Which rows are permanent is the same kind of device fact, and travels with the freeze
    // list's own export, not with a settings backup.
    "freeze_permanent",
    // A channel preference names a privilege this phone happens to have; restoring it on a
    // phone with a different manager would grey out the very method it is meant to speed up.
    "freeze_channels_json",
    // Whether the one-time pin-to-permanent migration has run belongs to this install.
    "freeze_permanent_migrated",
    // What the rows were called and which activity they launched: of this device too, and the
    // list itself has its own export that carries what a new phone needs.
    "freeze_labels",
    "freeze_components",
    // The undo journal for a hardened (deep) freeze is this install's recovery state, keyed
    // by freeze target — other profiles' rows included. It is not a setting and must not
    // travel; importing it elsewhere would claim an undo this phone never owed.
    "deep_freeze_journal",
    // Read only by the one-time freeze_applied migration above; a legacy store may still
    // carry it, as a set of freeze keys from either profile.
    "freeze_lifted",
    // The last text typed into freeze search. Ephemeral UI state, not a preference.
    "freeze_query",
    // A running focus session is about this phone's screen; importing it elsewhere would
    // lock a different phone behind an app it may not even have.
    "focus_json",
    // Device facts from the rules: today's counts, when each app was last opened, which
    // limit freezes are in force, the last rule run, and an active handover. Restoring them
    // on another phone would invent a day that never happened there and could leave the
    // handover tile claiming a freeze that is not applied.
    "daily_opens_day",
    "daily_opens_json",
    "last_launch_json",
    "limit_frozen_day",
    "limit_frozen_json",
    "freeze_run_log_json",
    "handover_json",
    "handover_locked",
    // The automation switch and its secret are about this installation. A backup that carries
    // the token would hand the receiving phone's freeze list to whoever read the old file.
    "external_control_enabled",
    "external_control_token",
    // The network sets are bare package names with no profile suffix to strip by, and
    // applied/pending/unknown are this device's sync readback — caches, never the truth,
    // with the same "restoring invents state" problem as freeze_applied. Blocked and
    // unrestricted are settings, but a private-only package named bare in a backup still
    // outs that app, so all five stay home; re-block on the new phone.
    "network_blocked",
    "network_applied",
    "network_pending",
    "network_unknown",
    "network_unrestricted",
)

/** [json] to write out, and whether anything belonging to the private space was left out of it. */
data class ExportResult(val json: String, val omittedPrivateSpace: Boolean)

/** Today's open counts, and the local day they belong to. */
data class DailyOpens(val day: String, val counts: Map<String, Int>)

class Prefs(private val context: Context) {

    /**
     * Whether this process read a settings file that had to be salvaged.
     *
     * True only after the first read. The lock recovery asks once, before the guard's list is
     * rewritten from a set the salvage may have emptied.
     */
    val recoveredFromDamage: Boolean get() = PrefsSalvage.wasDamaged()

    // The settings whose values are app keys take their names from PrivateSpaceExport, which is
    // what has to recognise every one of them by name to keep a locked space out of a backup. A
    // name spelled out in both places is a name that can be changed in one of them.
    private object Keys {
        val HIDDEN_APPS = stringSetPreferencesKey(PREF_HIDDEN_APPS)
        val FREQUENT_EXCLUDED = stringSetPreferencesKey(PREF_FREQUENT_EXCLUDED)
        val FREQUENT_PINNED = stringSetPreferencesKey(PREF_FREQUENT_PINNED)
        val FAVORITES = stringPreferencesKey(PREF_FAVORITES)
        val FOLDERS = stringPreferencesKey(PREF_FOLDERS)
        val FAVORITE_RULES = stringPreferencesKey(PREF_FAVORITE_RULES)
        val NAME_OVERRIDES = stringPreferencesKey(PREF_NAME_OVERRIDES)
        val ICON_OVERRIDES = stringPreferencesKey(PREF_ICON_OVERRIDES)
        val SEARCH_NICKNAMES = stringPreferencesKey(PREF_SEARCH_NICKNAMES)
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val LABEL_SIZE_SP = intPreferencesKey("label_size_sp")
        val ITEM_SPACING_DP = intPreferencesKey("item_spacing_dp")
        val SIDE_PADDING_DP = intPreferencesKey("side_padding_dp")
        val NOW_PLAYING_HEIGHT_DP = intPreferencesKey("now_playing_height_dp")
        val NOW_PLAYING_PAD_TOP = intPreferencesKey("now_playing_pad_top")
        val NOW_PLAYING_PAD_BOTTOM = intPreferencesKey("now_playing_pad_bottom")
        val WIDGET_PAD_TOP = intPreferencesKey("widget_pad_top")
        val WIDGET_PAD_BOTTOM = intPreferencesKey("widget_pad_bottom")
        val FAVORITES_PAD_TOP = intPreferencesKey("favorites_pad_top")
        val FAVORITES_PAD_BOTTOM = intPreferencesKey("favorites_pad_bottom")
        val FONT = stringPreferencesKey("font")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val FONT_FILE = stringPreferencesKey("font_file")
        val TEXT_COLOR_CUSTOM = intPreferencesKey("text_color_custom")
        val DIM_COLOR = intPreferencesKey("dim_color")
        val ALLOW_ROTATION = booleanPreferencesKey("allow_rotation")
        val SWIPE_FOR_SHORTCUTS = booleanPreferencesKey("swipe_for_shortcuts")
        val SHORTCUT_SWIPE = stringPreferencesKey("shortcut_swipe")
        val THEMED_ICONS = booleanPreferencesKey("themed_icons")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val HIDE_NAV_BAR = booleanPreferencesKey("hide_nav_bar")
        val HIDE_STATUS_BAR_APPLIST = booleanPreferencesKey("hide_status_bar_applist")
        val DIM_WALLPAPER_ALPHA = floatPreferencesKey("dim_wallpaper_alpha")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DIM_HOME_ALPHA = floatPreferencesKey("dim_home_alpha")
        val WALLPAPER_BLUR_DP = intPreferencesKey("wallpaper_blur_dp")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val TEXT_COLOR_MODE = stringPreferencesKey("text_color_mode")
        val DOUBLE_TAP_TO_LOCK = booleanPreferencesKey("double_tap_to_lock")
        val EDGE_SIDE = stringPreferencesKey("edge_side")
        val SCRUB_STYLE = stringPreferencesKey("scrub_style")
        val SCRUB_BUBBLE_SHAPE = stringPreferencesKey("scrub_bubble_shape")
        val RIPPLE_SPEED = floatPreferencesKey("ripple_speed")
        val RIPPLE_DAMPING = floatPreferencesKey("ripple_damping")
        val RIPPLE_STIFFNESS = floatPreferencesKey("ripple_stiffness")
        val ALWAYS_SHOW_AZ = booleanPreferencesKey("always_show_az")
        val AZ_STRIP_VISIBILITY = stringPreferencesKey("az_strip_visibility")
        val AZ_STRIP_SIDE = stringPreferencesKey("az_strip_side")
        val HAPTIC_FEEDBACK = stringPreferencesKey("haptic_feedback")
        val HOME_TWO_COLUMN_PORTRAIT = booleanPreferencesKey("home_two_column_portrait")
        val HOME_TWO_COLUMN_LANDSCAPE = booleanPreferencesKey("home_two_column_landscape")
        val LIST_TWO_COLUMN_PORTRAIT = booleanPreferencesKey("list_two_column_portrait")
        val LIST_TWO_COLUMN_LANDSCAPE = booleanPreferencesKey("list_two_column_landscape")
        val TWO_COLUMN_LABELS = stringPreferencesKey("two_column_labels")
        val SHOW_ALPHABET = booleanPreferencesKey("show_alphabet")
        val SCRUB_REACH = floatPreferencesKey("scrub_reach")
        val ALIGN_RIGHT = booleanPreferencesKey("align_right")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val NOW_PLAYING_ENABLED = booleanPreferencesKey("now_playing_enabled")
        val WIDGET_ID = intPreferencesKey("widget_id")
        val WIDGET_POSITION = intPreferencesKey("widget_position")
        val HOME_LAYOUT = stringPreferencesKey("home_layout")
        val LONE_WIDGET_HEIGHTS = stringPreferencesKey("lone_widget_heights")
        val AZ_CLEAR_OF_WIDGETS = booleanPreferencesKey("az_clear_of_widgets")
        val WIDGET_HEIGHT_DP = intPreferencesKey("widget_height_dp")
        val DEFAULT_PROMPT_DISMISSED = booleanPreferencesKey("default_prompt_dismissed")
        val WIDGET_IDS = stringPreferencesKey("widget_ids")
        val WIDGETS_STACKED = booleanPreferencesKey("widgets_stacked")
        val WIDGET_HEIGHT_AUTO = booleanPreferencesKey("widget_height_auto")
        val WIDGET_PROVIDERS = stringPreferencesKey("widget_providers")
        val WIDGET_SIDE_PADDING_DP = intPreferencesKey("widget_side_padding_dp")
        val WIDGET_OFFSET_X_DP = intPreferencesKey("widget_offset_x_dp")
        val SWIPE_UP_OPENS_LIST = booleanPreferencesKey("swipe_up_opens_list")
        val SWIPE_UP_ACTION = stringPreferencesKey(PREF_SWIPE_UP_ACTION)
        val SWIPE_DOWN_ACTION = stringPreferencesKey(PREF_SWIPE_DOWN_ACTION)
        val APPLIST_SEARCH_ENABLED = booleanPreferencesKey("applist_search_enabled")
        val APPLIST_SEARCH_BOTTOM = booleanPreferencesKey("applist_search_bottom")
        val APPLIST_SEARCH_HIDDEN = booleanPreferencesKey("applist_search_hidden")
        val SORT_BY_USAGE = booleanPreferencesKey("sort_by_usage")
        val LAUNCH_COUNTS = stringPreferencesKey(PREF_LAUNCH_COUNTS)
        val EDGE_ZONE_WIDTH_DP = intPreferencesKey("edge_zone_width_dp")
        val EDGE_ZONE_INSET_DP = intPreferencesKey("edge_zone_inset_dp")
        val EDGE_ZONE_INSET_AUTO = booleanPreferencesKey("edge_zone_inset_auto")
        val QUICK_LAUNCH_LEFT = stringPreferencesKey(PREF_QUICK_LAUNCH_LEFT)
        val QUICK_LAUNCH_RIGHT = stringPreferencesKey(PREF_QUICK_LAUNCH_RIGHT)
        val QUICK_LAUNCH_LEFT_ACTION = stringPreferencesKey("quick_launch_left_action")
        val QUICK_LAUNCH_RIGHT_ACTION = stringPreferencesKey("quick_launch_right_action")
        val LAYOUT_DEFAULTS_VERSION = intPreferencesKey("layout_defaults_version")
        val CLOCK_DEFAULT_SEEDED = booleanPreferencesKey("clock_default_seeded")
        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
        val DIM_OTHERS_SCRUBBING = booleanPreferencesKey("dim_others_scrubbing")
        val MARK_WORK_APPS = booleanPreferencesKey("mark_work_apps")
        val TEXT_SHADOW = booleanPreferencesKey("text_shadow")
        val TEXT_SHADOW_STRENGTH = intPreferencesKey("text_shadow_strength")
        val COMPACT_TAP_AREA = booleanPreferencesKey("compact_tap_area")
        val STAY_AFTER_PRIVATE_UNLOCK = booleanPreferencesKey("stay_after_private_unlock")
        val PRIVATE_SPACE_SECTION = booleanPreferencesKey("private_space_section")
        val RECENT_SECTION = booleanPreferencesKey("recent_section")
        val RECENT_SECTION_COUNT = intPreferencesKey("recent_section_count")
        val SHOW_APP_ICONS = booleanPreferencesKey("show_app_icons")
        val SHOW_FAVORITE_ICONS = booleanPreferencesKey("show_favorite_icons")
        val FAVORITES_SOURCE = stringPreferencesKey("favorites_source")
        val FREQUENT_COUNT = intPreferencesKey("frequent_count")
        val SHOW_LIST_HEADERS = booleanPreferencesKey("show_list_headers")
        val NOTIFICATION_BADGES = booleanPreferencesKey("notification_badges")
        val NOTIFICATION_PREVIEW = booleanPreferencesKey("notification_preview")
        val NOTIFICATION_TEXT_SP = intPreferencesKey("notification_text_sp")
        val NOTIFICATION_COLOR = intPreferencesKey("notification_color")
        val NOTIFICATION_PANEL = booleanPreferencesKey("notification_panel")
        val DAILY_OPENS_DAY = stringPreferencesKey("daily_opens_day")
        val DAILY_OPENS = stringPreferencesKey(PREF_DAILY_OPENS)
        val SLEEP_RULES = stringPreferencesKey(PREF_SLEEP_RULES)
        val OPEN_LIMITS = stringPreferencesKey(PREF_OPEN_LIMITS)
        val LAST_LAUNCH = stringPreferencesKey(PREF_LAST_LAUNCH)
        val LIMIT_FROZEN_DAY = stringPreferencesKey("limit_frozen_day")
        val LIMIT_FROZEN = stringPreferencesKey(PREF_LIMIT_FROZEN)
        val FREEZE_RUN_LOG = stringPreferencesKey(PREF_FREEZE_RUN_LOG)
        val HANDOVER = stringPreferencesKey(PREF_HANDOVER)
        val HANDOVER_LOCKED = stringSetPreferencesKey("handover_locked")
        val FOCUS = stringPreferencesKey("focus_json")
        // Retired: read only to migrate an install or backup that only has the old switch.
        val DIM_PAUSED_APPS = booleanPreferencesKey("dim_paused_apps")
        val FROZEN_LOOK = stringPreferencesKey("frozen_look")
        val SCREENSHOT_MODE = booleanPreferencesKey("screenshot_mode")
        // Developer mode only: the whole UI at a made-up density, so one phone can stand in
        // for a smaller or larger one. 100 is off.
        val DEV_SCALE_PERCENT = intPreferencesKey("dev_scale_percent")
        val ALWAYS_DARK = booleanPreferencesKey("always_dark")
        val AUTO_DARK = booleanPreferencesKey("auto_dark")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val PINCH_TO_RESIZE = booleanPreferencesKey("pinch_to_resize")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val AUTO_FREQUENT_TAG = booleanPreferencesKey("auto_frequent_tag")
        val AUTO_FREQUENT_WORDS = stringSetPreferencesKey("auto_frequent_words")
        val LOCKED_APPS = stringSetPreferencesKey(PREF_LOCKED_APPS)
        val APP_LOCK_TIMEOUT = intPreferencesKey("app_lock_timeout")
        val APP_LOCK_SCREEN_OFF = booleanPreferencesKey("app_lock_screen_off")
        val APP_TAGS = stringPreferencesKey(PREF_APP_TAGS)
        val SECTION_TOP_PERCENT = intPreferencesKey("section_top_percent")
        val CLOSE_FOLDER_ON_LAUNCH = booleanPreferencesKey("close_folder_on_launch")
        val ONE_FOLDER_OPEN = booleanPreferencesKey("one_folder_open")
        val SHOW_SETTINGS_ROW = booleanPreferencesKey("show_settings_row")
        val APPLIST_FOLDERS = booleanPreferencesKey("applist_folders")
        val APPLIST_FOLDERS_AT_TOP = booleanPreferencesKey("applist_folders_at_top")
        val APPLIST_HIDE_FOLDER_APPS = booleanPreferencesKey("applist_hide_folder_apps")
        val RELEASE_TO_LAUNCH = booleanPreferencesKey("release_to_launch")
        val CORNER_BUTTON_KEY = stringPreferencesKey(PREF_CORNER_BUTTON_KEY)
        val CORNER_SWIPE_KEY = stringPreferencesKey(PREF_CORNER_SWIPE_KEY)
        val CORNER_X_PORTRAIT = floatPreferencesKey("corner_x_portrait")
        val CORNER_Y_PORTRAIT = floatPreferencesKey("corner_y_portrait")
        val CORNER_X_LANDSCAPE = floatPreferencesKey("corner_x_landscape")
        val CORNER_Y_LANDSCAPE = floatPreferencesKey("corner_y_landscape")
        val CORNER_TAP_ACTION = stringPreferencesKey("corner_tap_action")
        val CORNER_SWIPE_ACTION = stringPreferencesKey("corner_swipe_action")
        val AUTO_KEYBOARD = booleanPreferencesKey("auto_keyboard")
        val LAST_LETTER_TO_LINE = booleanPreferencesKey("last_letter_to_line")
        val FAVORITES_EVER_SET = booleanPreferencesKey("favorites_ever_set")
        val EDGE_ZONE_BAND_ONLY = booleanPreferencesKey("edge_zone_band_only")
        val HOLD_SCROLL = booleanPreferencesKey("hold_scroll")
        val STRIP_FOLLOWS_PAST_ENDS = booleanPreferencesKey("strip_follows_past_ends")
        val WEB_SEARCH_FALLBACK = booleanPreferencesKey("web_search_fallback")
        val SWIPE_UP_OPENS_SEARCH = booleanPreferencesKey("swipe_up_opens_search")
        val HOLD_SCROLL_SPEED = intPreferencesKey("hold_scroll_speed")
        val ALIGNMENT = stringPreferencesKey("alignment")
        val APPLIST_ALIGNMENT = stringPreferencesKey("applist_alignment")
        val ICON_SIDE = stringPreferencesKey("icon_side")
        val STATUS_BAR_PEEK_SECONDS = intPreferencesKey("status_bar_peek_seconds")
        val AZ_BAND_TOP_FRACTION = floatPreferencesKey("az_band_top_fraction")
        val AZ_BAND_HEIGHT_FRACTION = floatPreferencesKey("az_band_height_fraction")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val LAST_UPDATE_CHECK_FAILED = booleanPreferencesKey("last_update_check_failed")
        val UPDATE_KNOWN_VERSION = intPreferencesKey("update_known_version")
        val UPDATE_PROMPTED_VERSION = intPreferencesKey("update_prompted_version")
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
        val UPDATE_CONSENT = intPreferencesKey("update_consent")
        val LAST_UPDATE_PROMPT = longPreferencesKey("last_update_prompt")
        val FREEZE_ENABLED = booleanPreferencesKey("freeze_enabled")
        // What has to be put back for each hardened row, as JSON. Written after the commands,
        // so a crash mid-freeze cannot claim an undo that was never applied.
        val DEEP_FREEZE_JOURNAL = stringPreferencesKey("deep_freeze_journal")
        // Off by default. The external doors (broadcast, deluge:// link) are exported, so
        // without this switch and the token below any installed app or web page could lift
        // the whole list. Kept apart from the freeze switch: automation is opt-in.
        val EXTERNAL_CONTROL_ENABLED = booleanPreferencesKey("external_control_enabled")
        val EXTERNAL_CONTROL_TOKEN = stringPreferencesKey("external_control_token")
        val FREEZE_METHODS = stringPreferencesKey("freeze_methods")
        val FREEZE_APPLIED = stringSetPreferencesKey("freeze_applied")
        // Keys that Unfreeze all must leave frozen. Kept apart from the list: being on it says
        // nothing about whether a bulk lift is allowed to touch the app.
        val FREEZE_PINNED = stringSetPreferencesKey("freeze_pinned")
        // Rows only a single unfreeze may lift. Replaces the old pin's hidden meaning.
        val FREEZE_PERMANENT = stringSetPreferencesKey("freeze_permanent")
        val FREEZE_PERMANENT_MIGRATED = booleanPreferencesKey("freeze_permanent_migrated")
        // One channel per method, as JSON: a method name cannot be a DataStore key.
        val FREEZE_CHANNELS = stringPreferencesKey("freeze_channels_json")
        // The method a row joins the list with when the page adds it without asking.
        val FREEZE_DEFAULT_METHOD = stringPreferencesKey("freeze_default_method")
        val FREEZE_LABELS = stringPreferencesKey("freeze_labels")
        val FREEZE_COMPONENTS = stringPreferencesKey("freeze_components")
        val FREEZE_PROTECT = booleanPreferencesKey("freeze_protect")
        val FREEZE_DIALOG_READY = booleanPreferencesKey("freeze_dialog_ready")
        val FREEZE_AUTO_ENABLED = booleanPreferencesKey("freeze_auto_enabled")
        val FREEZE_AUTO_DELAY_SECONDS = intPreferencesKey("freeze_auto_delay_seconds")
        val FREEZE_UNFREEZE_ON_UNLOCK = booleanPreferencesKey("freeze_unfreeze_on_unlock")
        val FREEZE_SYSTEM_APPS = booleanPreferencesKey("freeze_system_apps")
        val FREEZE_AUTO_SKIP_CHARGING = booleanPreferencesKey("freeze_auto_skip_charging")
        val FREEZE_AUTO_SKIP_FOREGROUND = booleanPreferencesKey("freeze_auto_skip_foreground")
        val FREEZE_AUTO_SKIP_NOTIFICATIONS = booleanPreferencesKey("freeze_auto_skip_notifications")
        val FREEZE_SOURCE_FILTER = stringPreferencesKey("freeze_source_filter")
        val FREEZE_STATE_FILTER = stringPreferencesKey("freeze_state_filter")
        val FREEZE_SORT = stringPreferencesKey("freeze_sort")
        val FREEZE_QUERY = stringPreferencesKey("freeze_query")
        // Per-app network firewall. chain3 keeps no state of its own, so the intent and the
        // readback are stored separately: applied is a cache, never the truth.
        val NETWORK_MODE = stringPreferencesKey("network_mode")
        val NETWORK_BLOCKED = stringSetPreferencesKey("network_blocked")
        val NETWORK_APPLIED = stringSetPreferencesKey("network_applied")
        val NETWORK_PENDING = stringSetPreferencesKey("network_pending")
        val NETWORK_UNKNOWN = stringSetPreferencesKey("network_unknown")
        val NETWORK_BLOCK_NEW_APPS = booleanPreferencesKey("network_block_new_apps")
        val NETWORK_UNRESTRICTED = stringSetPreferencesKey("network_unrestricted")
        val NETWORK_LAST_SYNC = longPreferencesKey("network_last_sync")
    }

    /** Every padding a user can set by hand; their presence is what retires the first-run layout. */
    private val padKeys = listOf(
        Keys.NOW_PLAYING_PAD_TOP,
        Keys.NOW_PLAYING_PAD_BOTTOM,
        Keys.WIDGET_PAD_TOP,
        Keys.WIDGET_PAD_BOTTOM,
        Keys.FAVORITES_PAD_TOP,
        Keys.FAVORITES_PAD_BOTTOM,
    )

    private val data get() = context.dataStore.data

    /**
     * Every stored setting as JSON, for moving a set-up to another phone or keeping it.
     *
     * Written from the store itself rather than a list of keys kept alongside it, because a
     * list like that is only right until the next setting is added and nobody remembers it.
     * The type travels with each value, since JSON cannot tell 1 from 1L from 1.0f and the
     * store very much can.
     *
     * A custom font is a path into this app's own storage, so it points at nothing on another
     * phone; the font falls back to the default there until one is picked again.
     *
     * [privateSerial] is the private space's profile serial, when there is one, so its apps —
     * and how often they were opened — never leave the device in a file the user can save
     * anywhere. Passed in rather than looked up here because resolving it needs Android types
     * this class otherwise avoids; the caller already has it from the same read that decided
     * what to show on screen.
     */
    suspend fun exportJson(stripOtherProfiles: Boolean): ExportResult {
        val stored = data.first()
        val values = JSONObject()
        var omittedPrivateSpace = false
        stored.asMap().forEach { (key, rawValue) ->
            // Modes, not settings: a screenshot disguise must never travel in a backup.
            if (key.name in NEVER_EXPORT) return@forEach
            val value = stripPrivateSpaceFromExport(key.name, rawValue, stripOtherProfiles)
            if (value == null) {
                omittedPrivateSpace = true
                return@forEach
            }
            if (value != rawValue) omittedPrivateSpace = true
            // A malformed JSON we could not parse comes back as-is rather than crashing — but
            // "as-is" may still hold another profile's keys, so the backup must say it omitted.
            if (value == rawValue && value is String && stripOtherProfiles &&
                (key.name == PREF_FOLDERS || key.name == PREF_FAVORITE_RULES ||
                    key.name == PREF_SLEEP_RULES ||
                    key.name == PREF_NAME_OVERRIDES ||
                    key.name == PREF_ICON_OVERRIDES || key.name == PREF_LAUNCH_COUNTS ||
                    key.name == PREF_APP_TAGS || key.name == PREF_SEARCH_NICKNAMES ||
                    key.name == PREF_OPEN_LIMITS) &&
                ((value.trimStart().startsWith("{") && runCatching {
                    JSONObject(value.trimStart())
                }.isFailure) || (value.trimStart().startsWith("[") && runCatching {
                    JSONArray(value.trimStart())
                }.isFailure))
            ) {
                omittedPrivateSpace = true
            }
            val entry = JSONObject()
            when (value) {
                is Boolean -> entry.put("type", "boolean").put("value", value)
                is Int -> entry.put("type", "int").put("value", value)
                is Long -> entry.put("type", "long").put("value", value)
                is Float -> entry.put("type", "float").put("value", value.toDouble())
                is String -> entry.put("type", "string").put("value", value)
                is Set<*> -> entry.put("type", "stringSet")
                    .put("value", JSONArray().apply { value.forEach { put(it.toString()) } })
                else -> return@forEach
            }
            values.put(key.name, entry)
        }
        // The language lives outside the store (it must read before anything can suspend), so
        // it travels as its own entry rather than as a key. Blank means follow the system.
        values.put(
            PREF_LANGUAGE,
            JSONObject().put("type", "string").put("value", LanguagePrefs.read(context).orEmpty()),
        )
        val json = JSONObject()
            .put("format", EXPORT_FORMAT)
            .put("app", "Deluge Launcher")
            .put("values", values)
            .toString(2)
        return ExportResult(json, omittedPrivateSpace)
    }

    /**
     * Replaces every setting with the ones in [text]. Returns false if it is not ours.
     *
     * Parsed fully before anything is written: a half-read file that had already cleared the
     * store would leave someone with neither their old set-up nor the one they were restoring.
     */
    suspend fun importJson(text: String, onPartial: ((Int) -> Unit)? = null): Boolean {
        val parsed = parseImport(text) ?: return false

        context.dataStore.edit { store ->
            // Device facts and modes are not carried in a backup, but they are also not
            // something a restore should wipe: which apps are frozen, which version this
            // build last checked, whether the screenshot disguise is on. They are read out
            // here and put back, so restoring settings does not strand a frozen app with no
            // record of it or pretend a fresh install on a phone that has been running.
            val kept = store.asMap().entries
                .filter { (key, _) -> key.name in NEVER_EXPORT }
                .map { (key, value) -> Pair(key as Preferences.Key<Any>, value) }
            // A lock record points at an app that is hidden or suspended right now. Replacing
            // the set with an old backup's (possibly empty) one would strand those apps with
            // no row and no way back, so import adds locks and never removes one.
            val locksBefore = store[Keys.LOCKED_APPS] ?: emptySet()
            store.clear()
            kept.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                store[key as Preferences.Key<Any>] = value
            }
            parsed.values.forEach { (key, value) ->
                val merged = if (key.name == PREF_LOCKED_APPS && value is Set<*>) {
                    (locksBefore + value.filterIsInstance<String>()).toSet()
                } else {
                    value
                }
                @Suppress("UNCHECKED_CAST")
                store[key as Preferences.Key<Any>] = merged
            }
            // A backup from an older build, or from a phone that never locked an app, has no
            // lock entry at all. Clearing the store would then drop every lock this phone
            // holds, and a locked app is hidden and suspended with nothing left naming it.
            if (parsed.values.none { it.first.name == PREF_LOCKED_APPS } && locksBefore.isNotEmpty()) {
                store[Keys.LOCKED_APPS] = locksBefore
            }
        }
        // A cleared store reads as a fresh install; stamp it as an established one so the
        // first-run defaults (welcome, auto clock widget) do not fire on imported data.
        // Language kept only when the backup carried it — see above.
        ensureInstallMarker()
        // Applied on the next recreate, like a language picked by hand. Absent means the
        // backup predates the language entry: keep whatever language is set now. Blank
        // means follow the system, which LanguagePrefs.write maps back to removing the key.
        if (parsed.languagePresent) {
            LanguagePrefs.write(context, parsed.language?.takeIf { it.isNotBlank() })
        }
        // "Imported" over a file whose entries were half dropped is a lie; the caller says so.
        if (parsed.dropped > 0) onPartial?.invoke(parsed.dropped)
        return true
    }

    /** Favorites are stored as one newline-joined string; these are the only two readers. */
    private fun readFavorites(pref: Preferences): List<String> =
        pref[Keys.FAVORITES]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()

    private fun MutablePreferences.writeFavorites(list: List<String>) {
        this[Keys.FAVORITES] = list.joinToString("\n")
    }

    /**
     * Absent means this install predates multiple widgets, so the lone [Keys.WIDGET_ID] is
     * promoted. An empty string is different: it means every widget was removed, and must not
     * resurrect that old key.
     */
    private fun readWidgetIds(pref: Preferences): List<Int> {
        val raw = pref[Keys.WIDGET_IDS]
            ?: return listOfNotNull(pref[Keys.WIDGET_ID]?.takeIf { it > 0 })
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }
    }

    private fun MutablePreferences.writeWidgetIds(ids: List<Int>) {
        this[Keys.WIDGET_IDS] = ids.joinToString(",")
        // Mirrored so a downgrade to a single-widget build still finds one.
        this[Keys.WIDGET_ID] = ids.firstOrNull() ?: -1
    }

    val hiddenApps: Flow<Set<String>> =
        data.map { it[Keys.HIDDEN_APPS] ?: emptySet() }.distinctUntilChanged()

    /** Package name to the method chosen for it. Empty when the list is empty. */
    /**
     * Whether app freezing is offered at all.
     *
     * Turning it off is not just a hidden switch: the manager lifts every frozen app and
     * empties the list first, so no app is left disabled with no screen to bring it back.
     * On by default for installations that already have the feature.
     */
    val freezeEnabled: Flow<Boolean> =
        data.map { it[Keys.FREEZE_ENABLED] ?: true }.distinctUntilChanged()

    suspend fun freezeEnabledNow(): Boolean = freezeEnabled.first()

    /** The undo record for deep freeze, as JSON written by [DeepFreezeJournal]. */
    val deepFreezeJournal: Flow<String> =
        data.map { it[Keys.DEEP_FREEZE_JOURNAL] ?: "" }.distinctUntilChanged()

    suspend fun deepFreezeJournalNow(): String = deepFreezeJournal.first()

    suspend fun setDeepFreezeJournal(json: String) {
        context.dataStore.edit {
            if (json.isBlank()) it.remove(Keys.DEEP_FREEZE_JOURNAL)
            else it[Keys.DEEP_FREEZE_JOURNAL] = json
        }
    }

    /**
     * Whether the external doors accept commands at all. Off unless the user turned it on in
     * settings, which is what keeps a `deluge://` link from being a one-tap freeze button on
     * any web page.
     */
    val externalControlEnabled: Flow<Boolean> =
        data.map { it[Keys.EXTERNAL_CONTROL_ENABLED] ?: false }.distinctUntilChanged()

    suspend fun externalControlEnabledNow(): Boolean = externalControlEnabled.first()

    /** The shared secret the external callers must send; null until one is generated. */
    val externalControlToken: Flow<String?> =
        data.map { it[Keys.EXTERNAL_CONTROL_TOKEN] }.distinctUntilChanged()

    suspend fun externalControlTokenNow(): String? =
        data.first()[Keys.EXTERNAL_CONTROL_TOKEN]?.takeIf { it.isNotBlank() }

    /**
     * The token, generating one the first time it is asked for.
     *
     * 16 random bytes, hex, so it can be typed or pasted into a Tasker action without
     * escaping. It lives only in this app's private store, so reading it already requires
     * the launcher's own data directory.
     */
    suspend fun ensureExternalControlToken(): String {
        externalControlTokenNow()?.let { return it }
        val fresh = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        context.dataStore.edit { it[Keys.EXTERNAL_CONTROL_TOKEN] = fresh }
        return fresh
    }

    suspend fun setExternalControlEnabled(enabled: Boolean) {
        if (enabled) ensureExternalControlToken()
        context.dataStore.edit { it[Keys.EXTERNAL_CONTROL_ENABLED] = enabled }
    }

    /** A new secret, so a token that leaked into a log or a chat can be retired. */
    suspend fun regenerateExternalControlToken(): String {
        val fresh = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it) }
        context.dataStore.edit { it[Keys.EXTERNAL_CONTROL_TOKEN] = fresh }
        return fresh
    }

    val freezeMethods: Flow<Map<String, FreezeMethod>> = data.map { pref ->
        jsonToMap(pref[Keys.FREEZE_METHODS]).mapNotNull { (packageName, name) ->
            val method = runCatching { FreezeMethod.valueOf(name) }.getOrNull()
                ?: return@mapNotNull null
            packageName to method
        }.toMap()
    }.distinctUntilChanged()

    suspend fun freezeMethodsNow(): Map<String, FreezeMethod> = freezeMethods.first()

    /**
     * Packages from the list that are frozen at the moment.
     *
     * Choosing an app and freezing it are two steps: the list is what the user wants, this is
     * what has actually been applied, and a trigger — Freeze all, the corner button, the
     * automatic freeze — moves the whole list into it. Unfreezing takes an app back out and
     * leaves it in the list, which is what makes the next trigger put it back.
     */
    val freezeApplied: Flow<Set<String>> =
        data.map { it[Keys.FREEZE_APPLIED] ?: emptySet() }.distinctUntilChanged()

    suspend fun freezeAppliedNow(): Set<String> = freezeApplied.first()

    /**
     * Keys a bulk lift must leave alone, so an app the user never wants awake stays asleep
     * through Unfreeze all. A single unfreeze still works: the pin is about the batch, not
     * about that app.
     */
    val freezePinned: Flow<Set<String>> =
        data.map { it[Keys.FREEZE_PINNED] ?: emptySet() }.distinctUntilChanged()

    suspend fun freezePinnedNow(): Set<String> = freezePinned.first()

    /**
     * Rows that only a single unfreeze may lift.
     *
     * A permanent row is still an ordinary list row: the next trigger freezes it again after
     * a manual thaw, and marking it permanent does not freeze it now. The flag only narrows
     * which unlocks are allowed to touch it — bulk lifts, folder lifts, locks and the rule
     * engine skip it, while one row, a handover and turning the feature off do not.
     */
    val freezePermanent: Flow<Set<String>> =
        data.map { it[Keys.FREEZE_PERMANENT] ?: emptySet() }.distinctUntilChanged()

    suspend fun freezePermanentNow(): Set<String> = freezePermanent.first()

    /** Marks or unmarks one row; a row leaving the list also drops its flag. */
    suspend fun setFreezePermanent(key: String, permanent: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.FREEZE_PERMANENT] ?: emptySet()
            pref[Keys.FREEZE_PERMANENT] = if (permanent) current + key else current - key
        }
    }

    /** Replaces the whole set, for a caller that already knows the batch it wants. */
    suspend fun setFreezePermanentKeys(keys: Set<String>) {
        context.dataStore.edit { pref -> pref[Keys.FREEZE_PERMANENT] = keys }
    }

    // --- per-app network firewall (chain3) ---

    val networkMode: Flow<NetworkMode> =
        data.map { NetworkMode.parse(it[Keys.NETWORK_MODE]) }.distinctUntilChanged()

    suspend fun networkModeNow(): NetworkMode = networkMode.first()

    suspend fun setNetworkMode(mode: NetworkMode) {
        context.dataStore.edit { it[Keys.NETWORK_MODE] = mode.name }
    }

    /** Packages the user cut off explicitly; the list the page edits. */
    val networkBlocked: Flow<Set<String>> =
        data.map { it[Keys.NETWORK_BLOCKED] ?: emptySet() }.distinctUntilChanged()

    suspend fun networkBlockedNow(): Set<String> = networkBlocked.first()

    suspend fun setNetworkBlocked(packageName: String, blocked: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.NETWORK_BLOCKED] ?: emptySet()
            pref[Keys.NETWORK_BLOCKED] = if (blocked) current + packageName else current - packageName
        }
    }

    suspend fun setNetworkBlockedPackages(packages: Set<String>) {
        context.dataStore.edit { it[Keys.NETWORK_BLOCKED] = packages }
    }

    /** Packages the platform confirmed as denied. A cache, not the source of truth. */
    val networkApplied: Flow<Set<String>> =
        data.map { it[Keys.NETWORK_APPLIED] ?: emptySet() }.distinctUntilChanged()

    suspend fun networkAppliedNow(): Set<String> = networkApplied.first()

    val networkPending: Flow<Set<String>> =
        data.map { it[Keys.NETWORK_PENDING] ?: emptySet() }.distinctUntilChanged()

    suspend fun networkPendingNow(): Set<String> = networkPending.first()

    val networkUnknown: Flow<Set<String>> =
        data.map { it[Keys.NETWORK_UNKNOWN] ?: emptySet() }.distinctUntilChanged()

    suspend fun networkUnknownNow(): Set<String> = networkUnknown.first()

    /** One write for all three readback buckets, so a page cannot see half a sync. */
    suspend fun setNetworkState(applied: Set<String>, pending: Set<String>, unknown: Set<String>) {
        context.dataStore.edit { pref ->
            pref[Keys.NETWORK_APPLIED] = applied
            pref[Keys.NETWORK_PENDING] = pending
            pref[Keys.NETWORK_UNKNOWN] = unknown
        }
    }

    /**
     * Drops one package from all three readback buckets in the same edit, so a sync
     * writing in between cannot resurrect it from a snapshot taken before the removal.
     */
    suspend fun clearNetworkAppState(packageName: String) {
        context.dataStore.edit { pref ->
            pref[Keys.NETWORK_APPLIED] = (pref[Keys.NETWORK_APPLIED] ?: emptySet()) - packageName
            pref[Keys.NETWORK_PENDING] = (pref[Keys.NETWORK_PENDING] ?: emptySet()) - packageName
            pref[Keys.NETWORK_UNKNOWN] = (pref[Keys.NETWORK_UNKNOWN] ?: emptySet()) - packageName
        }
    }

    val networkBlockNewApps: Flow<Boolean> =
        data.map { it[Keys.NETWORK_BLOCK_NEW_APPS] ?: false }.distinctUntilChanged()

    suspend fun networkBlockNewAppsNow(): Boolean = networkBlockNewApps.first()

    suspend fun setNetworkBlockNewApps(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NETWORK_BLOCK_NEW_APPS] = enabled }
    }

    /** Frozen apps the freeze link must leave online. */
    val networkUnrestricted: Flow<Set<String>> =
        data.map { it[Keys.NETWORK_UNRESTRICTED] ?: emptySet() }.distinctUntilChanged()

    suspend fun networkUnrestrictedNow(): Set<String> = networkUnrestricted.first()

    /** Stores one row's three-state answer, keeping the two sets disjoint in one write. */
    suspend fun setNetworkAppState(packageName: String, state: NetworkAppState) {
        context.dataStore.edit { pref ->
            val blocked = pref[Keys.NETWORK_BLOCKED] ?: emptySet()
            val unrestricted = pref[Keys.NETWORK_UNRESTRICTED] ?: emptySet()
            when (state) {
                NetworkAppState.BLOCKED -> {
                    pref[Keys.NETWORK_BLOCKED] = blocked + packageName
                    pref[Keys.NETWORK_UNRESTRICTED] = unrestricted - packageName
                }
                NetworkAppState.UNRESTRICTED -> {
                    pref[Keys.NETWORK_BLOCKED] = blocked - packageName
                    pref[Keys.NETWORK_UNRESTRICTED] = unrestricted + packageName
                }
                NetworkAppState.FOLLOW_FREEZE -> {
                    pref[Keys.NETWORK_BLOCKED] = blocked - packageName
                    pref[Keys.NETWORK_UNRESTRICTED] = unrestricted - packageName
                }
                NetworkAppState.PROTECTED -> Unit
            }
        }
    }

    suspend fun networkLastSyncNow(): Long = data.first()[Keys.NETWORK_LAST_SYNC] ?: 0L

    suspend fun setNetworkLastSync(at: Long) {
        context.dataStore.edit { it[Keys.NETWORK_LAST_SYNC] = at }
    }

    suspend fun networkPolicyNow(): NetworkPolicy = NetworkPolicy(
        mode = networkModeNow(),
        blocked = networkBlockedNow(),
        blockNewApps = networkBlockNewAppsNow(),
        unrestricted = networkUnrestrictedNow(),
    )

    /** Adds flags in one transaction, so a concurrent toggle is not lost. */
    suspend fun addFreezePermanentKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        context.dataStore.edit { pref ->
            pref[Keys.FREEZE_PERMANENT] = (pref[Keys.FREEZE_PERMANENT] ?: emptySet()) + keys
        }
    }

    /**
     * The privileged identity each freeze method should use.
     *
     * Absent means [FreezeChannel.AUTO]: the old pick-the-fastest-that-works order. Unreadable
     * entries are dropped rather than failing the read, so a downgrade cannot wedge the page.
     */
    val freezeChannels: Flow<Map<FreezeMethod, FreezeChannel>> = data.map { pref ->
        jsonToMap(pref[Keys.FREEZE_CHANNELS]).mapNotNull { (name, value) ->
            val method = runCatching { FreezeMethod.valueOf(name) }.getOrNull() ?: return@mapNotNull null
            val channel = runCatching { FreezeChannel.valueOf(value) }.getOrNull() ?: return@mapNotNull null
            method to channel
        }.toMap()
    }.distinctUntilChanged()

    suspend fun freezeChannelsNow(): Map<FreezeMethod, FreezeChannel> = freezeChannels.first()

    /**
     * The method a new row joins with. Null means none: the page asks the user to choose one
     * the first time a switch is turned on, instead of silently picking a method they did not
     * see.
     */
    val freezeDefaultMethod: Flow<FreezeMethod?> = data.map { pref ->
        pref[Keys.FREEZE_DEFAULT_METHOD]
            ?.let { name -> runCatching { FreezeMethod.valueOf(name) }.getOrNull() }
    }.distinctUntilChanged()

    suspend fun freezeDefaultMethodNow(): FreezeMethod? = freezeDefaultMethod.first()

    /** Null clears the default, so the next new row asks again. */
    suspend fun setFreezeDefaultMethod(method: FreezeMethod?) {
        context.dataStore.edit { pref ->
            if (method == null) pref.remove(Keys.FREEZE_DEFAULT_METHOD)
            else pref[Keys.FREEZE_DEFAULT_METHOD] = method.name
        }
    }

    /** Sets one method's channel; [channel] null removes the override and means auto. */
    suspend fun setFreezeChannel(method: FreezeMethod, channel: FreezeChannel?) {
        context.dataStore.edit { pref ->
            val current = jsonToMap(pref[Keys.FREEZE_CHANNELS]).toMutableMap()
            if (channel == null) current.remove(method.name) else current[method.name] = channel.name
            pref[Keys.FREEZE_CHANNELS] = mapToJson(current)
        }
    }

    /**
     * What each listed app was called and which activity it launched when it joined the list.
     *
     * A disabled or hidden app cannot be listed by the launcher and, for another profile, its
     * label cannot be read either. Keeping both at join time is what lets its row come back
     * with the right name and the same key after a reboot.
     */
    val freezeRows: Flow<Map<String, FreezeRow>> = data.map { pref ->
        val labels = jsonToMap(pref[Keys.FREEZE_LABELS])
        val components = jsonToMap(pref[Keys.FREEZE_COMPONENTS])
        (labels.keys + components.keys).associateWith { key ->
            FreezeRow(labels[key], components[key])
        }
    }.distinctUntilChanged()

    suspend fun freezeRowsNow(): Map<String, FreezeRow> = freezeRows.first()

    /** Whether freezing skips the keyboard, the home app and the tools that grant access. */
    val freezeProtect: Flow<Boolean> =
        data.map { it[Keys.FREEZE_PROTECT] ?: true }.distinctUntilChanged()

    suspend fun freezeProtectNow(): Boolean = freezeProtect.first()

    /** Whether the apps paused before the pause dialog existed have been given it. */
    val freezeDialogReady: Flow<Boolean> =
        data.map { it[Keys.FREEZE_DIALOG_READY] ?: false }.distinctUntilChanged()

    suspend fun freezeDialogReadyNow(): Boolean = freezeDialogReady.first()

    val freezeAutoEnabled: Flow<Boolean> =
        data.map { it[Keys.FREEZE_AUTO_ENABLED] ?: false }.distinctUntilChanged()

    suspend fun freezeAutoEnabledNow(): Boolean = freezeAutoEnabled.first()

    /** Seconds the screen must stay off before the automatic freeze runs. */
    val freezeAutoDelaySeconds: Flow<Int> =
        data.map { it[Keys.FREEZE_AUTO_DELAY_SECONDS] ?: DEFAULT_FREEZE_DELAY_SECONDS }
            .distinctUntilChanged()

    // On by default: an app frozen for the lock screen has to be usable again the moment the
    // screen is back, or freezing looks like the launcher broke it.
    val freezeUnfreezeOnUnlock: Flow<Boolean> =
        data.map { it[Keys.FREEZE_UNFREEZE_ON_UNLOCK] ?: true }.distinctUntilChanged()

    val freezeSystemApps: Flow<Boolean> =
        data.map { it[Keys.FREEZE_SYSTEM_APPS] ?: false }.distinctUntilChanged()

    suspend fun freezeSystemAppsNow(): Boolean = freezeSystemApps.first()

    val freezeAutoSkipCharging: Flow<Boolean> =
        data.map { it[Keys.FREEZE_AUTO_SKIP_CHARGING] ?: true }.distinctUntilChanged()

    suspend fun freezeAutoSkipChargingNow(): Boolean = freezeAutoSkipCharging.first()

    val freezeAutoSkipForeground: Flow<Boolean> =
        data.map { it[Keys.FREEZE_AUTO_SKIP_FOREGROUND] ?: true }.distinctUntilChanged()

    suspend fun freezeAutoSkipForegroundNow(): Boolean = freezeAutoSkipForeground.first()

    val freezeAutoSkipNotifications: Flow<Boolean> =
        data.map { it[Keys.FREEZE_AUTO_SKIP_NOTIFICATIONS] ?: true }.distinctUntilChanged()

    suspend fun freezeAutoSkipNotificationsNow(): Boolean = freezeAutoSkipNotifications.first()

    /** Filters, order and query of the freeze screen: view state, but backed up like a setting. */
    val freezeSourceFilter: Flow<FreezeSourceFilter> =
        readEnum(Keys.FREEZE_SOURCE_FILTER, FreezeSourceFilter.USER)

    val freezeStateFilter: Flow<FreezeStateFilter> =
        readEnum(Keys.FREEZE_STATE_FILTER, FreezeStateFilter.ALL)

    val freezeSort: Flow<FreezeSort> = readEnum(Keys.FREEZE_SORT, FreezeSort.NAME_ASC)

    val freezeQuery: Flow<String> =
        data.map { it[Keys.FREEZE_QUERY] ?: "" }.distinctUntilChanged()

    val favorites: Flow<List<String>> =
        data.map { pref -> readFavorites(pref) }.distinctUntilChanged()

    val folders: Flow<List<Folder>> =
        data.map { pref -> foldersFromJson(pref[Keys.FOLDERS]) }.distinctUntilChanged()

    /** Which favorites are shown under which conditions. Empty means every favorite shows. */
    val favoriteRules: Flow<List<FavoriteRule>> =
        data.map { pref -> favoriteRulesFromJson(pref[Keys.FAVORITE_RULES]) }.distinctUntilChanged()

    /**
     * How many times each favorite was opened today, and which day that was.
     *
     * The day travels with the counts rather than being compared at read time: a stored map
     * from yesterday is simply yesterday's answer, and nothing has to remember to clear it.
     */
    val dailyOpens: Flow<DailyOpens> = data.map { pref ->
        DailyOpens(
            day = pref[Keys.DAILY_OPENS_DAY].orEmpty(),
            counts = jsonToMap(pref[Keys.DAILY_OPENS])
                .mapValues { (_, v) -> v.toIntOrNull() ?: 0 }
                .filterValues { it > 0 },
        )
    }.distinctUntilChanged()

    /** Rules that freeze or wake the freeze list by Wi-Fi, time, headphones, charging or battery. */
    val sleepRules: Flow<List<SleepRule>> =
        data.map { sleepRulesFromJson(it[Keys.SLEEP_RULES]) }.distinctUntilChanged()

    /** Per-app daily opens, zero or absent meaning no limit. */
    val openLimits: Flow<Map<String, Int>> = data.map { pref ->
        jsonToMap(pref[Keys.OPEN_LIMITS])
            .mapValues { (_, v) -> (v.toIntOrNull() ?: 0).coerceIn(0, MAX_DAILY_OPEN_LIMIT) }
            .filterValues { it > 0 }
    }.distinctUntilChanged()

    /** When each app was last opened, for the unused filter. */
    val lastLaunch: Flow<Map<String, Long>> = data.map { pref ->
        jsonToMap(pref[Keys.LAST_LAUNCH])
            .mapValues { (_, v) -> v.toLongOrNull() ?: 0L }
            .filterValues { it > 0 }
    }.distinctUntilChanged()

    /** What a running handover changed, and the apps it locks while it runs. */
    val handover: Flow<HandoverState> =
        data.map { HandoverState.fromJson(it[Keys.HANDOVER]) }.distinctUntilChanged()

    val handoverLocked: Flow<Set<String>> =
        data.map { it[Keys.HANDOVER_LOCKED] ?: emptySet() }.distinctUntilChanged()

    /** The app this phone is temporarily narrowed to, or an inactive session. */
    val focus: Flow<FocusSession> =
        data.map { focusSessionFromJson(it[Keys.FOCUS]) }.distinctUntilChanged()

    /** What the last sleep-rule run changed, for the freeze screen's undo line. */
    val freezeRun: Flow<FreezeRunLog?> =
        data.map { FreezeRunLog.fromJson(it[Keys.FREEZE_RUN_LOG]) }.distinctUntilChanged()

    /** The apps a daily limit froze, and the day it happened. */
    val limitFrozen: Flow<LimitFrozen> = data.map { pref ->
        LimitFrozen(
            day = pref[Keys.LIMIT_FROZEN_DAY].orEmpty(),
            keys = jsonToKeys(pref[Keys.LIMIT_FROZEN]),
        )
    }.distinctUntilChanged()

    val nameOverrides: Flow<Map<String, String>> =
        data.map { pref -> jsonToMap(pref[Keys.NAME_OVERRIDES]) }.distinctUntilChanged()

    val iconOverrides: Flow<Map<String, String>> =
        data.map { pref -> jsonToMap(pref[Keys.ICON_OVERRIDES]) }.distinctUntilChanged()

    /** Names search finds an app by, besides the name it shows (#206). */
    val searchNicknames: Flow<Map<String, String>> =
        data.map { pref -> jsonToMap(pref[Keys.SEARCH_NICKNAMES]) }.distinctUntilChanged()

    val iconSizeDp: Flow<Int> = data.map { it[Keys.ICON_SIZE_DP] ?: 56 }.distinctUntilChanged()

    val labelSizeSp: Flow<Int> = data.map { it[Keys.LABEL_SIZE_SP] ?: 16 }.distinctUntilChanged()

    /** Vertical gap between favorite rows. */
    val itemSpacingDp: Flow<Int> = data.map { it[Keys.ITEM_SPACING_DP] ?: 10 }.distinctUntilChanged()

    /** Left/right inset applied to every element on the home screen, so they stay in line. */
    val sidePaddingDp: Flow<Int> = data.map { it[Keys.SIDE_PADDING_DP] ?: 20 }.distinctUntilChanged()

    val nowPlayingHeightDp: Flow<Int> = data.map { it[Keys.NOW_PLAYING_HEIGHT_DP] ?: 64 }.distinctUntilChanged()

    /** Draggable top/bottom padding for each home block, set in edit mode. */
    val homePaddings: Flow<HomePaddings> = data.map {
        HomePaddings(
            nowPlayingTop = it[Keys.NOW_PLAYING_PAD_TOP] ?: 8,
            nowPlayingBottom = it[Keys.NOW_PLAYING_PAD_BOTTOM] ?: 8,
            widgetTop = it[Keys.WIDGET_PAD_TOP] ?: 8,
            widgetBottom = it[Keys.WIDGET_PAD_BOTTOM] ?: 8,
            favoritesTop = it[Keys.FAVORITES_PAD_TOP] ?: 8,
            favoritesBottom = it[Keys.FAVORITES_PAD_BOTTOM] ?: 24,
        )
    }.distinctUntilChanged()

    /** Absolute path of the typeface the user supplied, once it has been copied in. */
    val fontFile: Flow<String?> = data.map { it[Keys.FONT_FILE] }.distinctUntilChanged()

    /**
     * Whether swiping a row sideways offers the shortcuts its app publishes.
     *
     * On by default, since it is the quick way to reach them and the only one — they are not
     * in the long-press menu, which is for setting a row up rather than using it. Off is for
     * anyone who would rather their rows answered only to a tap.
     */
    /**
     * Falls back to the switch this replaced, so anyone who had turned it off stays off and
     * everyone else keeps the direction it always had.
     */
    val shortcutSwipe: Flow<ShortcutSwipe> =
        data.map { prefs ->
            prefs[Keys.SHORTCUT_SWIPE]
                ?.let { name -> runCatching { ShortcutSwipe.valueOf(name) }.getOrNull() }
                ?: if (prefs[Keys.SWIPE_FOR_SHORTCUTS] == false) ShortcutSwipe.OFF else ShortcutSwipe.RIGHT
        }.distinctUntilChanged()

    /**
     * Whether the launcher turns with the device.
     *
     * Null until it is set, which leaves the decision to the screen: a tablet has the height
     * for this sideways and a phone does not. Someone who wants it anyway — a phone in a car
     * mount is the case that came up — can say so.
     */
    val allowRotation: Flow<Boolean?> = data.map { it[Keys.ALLOW_ROTATION] }.distinctUntilChanged()

    /**
     * What the wallpaper is dimmed with, as an opaque RGB; the dim sliders set how much of it
     * lands. Black until the user picks otherwise, which is what it always was.
     */
    val dimColor: Flow<Int> =
        data.map { it[Keys.DIM_COLOR] ?: 0xFF000000.toInt() }.distinctUntilChanged()

    /** Used when the text color mode is CUSTOM. Opaque white until the user picks something. */
    val textColorCustom: Flow<Int> =
        data.map { it[Keys.TEXT_COLOR_CUSTOM] ?: 0xFFFFFFFF.toInt() }.distinctUntilChanged()

    /**
     * Draws the monochrome layer Android 13 added to adaptive icons, tinted to the system
     * palette, instead of the app's own colors. Apps that ship no such layer keep their
     * ordinary icon — there is nothing to derive one from.
     */
    val themedIcons: Flow<Boolean> = data.map { it[Keys.THEMED_ICONS] ?: false }.distinctUntilChanged()

    val iconShape: Flow<IconShape> = data.map { pref ->
        pref[Keys.ICON_SHAPE]?.let { runCatching { IconShape.valueOf(it) }.getOrNull() } ?: IconShape.SYSTEM
    }.distinctUntilChanged()

    val font: Flow<AppFont> = data.map {
        runCatching { AppFont.valueOf(it[Keys.FONT] ?: AppFont.SYSTEM.name) }.getOrDefault(AppFont.SYSTEM)
    }.distinctUntilChanged()

    /** Deluge blue until told otherwise; DYNAMIC follows the wallpaper on Android 12+. */
    val colorSchemeChoice: Flow<ColorSchemeChoice> = data.map {
        runCatching {
            ColorSchemeChoice.valueOf(it[Keys.COLOR_SCHEME] ?: ColorSchemeChoice.DELUGE_BLUE.name)
        }.getOrDefault(ColorSchemeChoice.DELUGE_BLUE)
    }.distinctUntilChanged()

    val hideStatusBar: Flow<Boolean> = data.map { it[Keys.HIDE_STATUS_BAR] ?: false }.distinctUntilChanged()

    /** The navigation bar or gesture handle, hidden until swiped back in. */
    val hideNavBar: Flow<Boolean> = data.map { it[Keys.HIDE_NAV_BAR] ?: false }.distinctUntilChanged()

    /**
     * The same choice for the app list, which used to follow the home screen's.
     *
     * Falls back to it until set, so nobody's status bar appears where it did not before.
     */
    val hideStatusBarAppList: Flow<Boolean> =
        data.map { it[Keys.HIDE_STATUS_BAR_APPLIST] ?: it[Keys.HIDE_STATUS_BAR] ?: false }
            .distinctUntilChanged()

    val dimWallpaperAlpha: Flow<Float> = data.map { it[Keys.DIM_WALLPAPER_ALPHA] ?: 0.35f }.distinctUntilChanged()

    /** How far the wallpaper behind the window is blurred, in dp. Zero is off. */
    val wallpaperBlurDp: Flow<Int> =
        data.map { (it[Keys.WALLPAPER_BLUR_DP] ?: 0).coerceIn(0, 80) }.distinctUntilChanged()

    /**
     * How hard the launcher taps back. Reads the old on/off answer when this has not been
     * set, so nobody's buzz appears or disappears on update.
     */
    val hapticFeedback: Flow<HapticFeedback> = data.map { pref ->
        pref[Keys.HAPTIC_FEEDBACK]?.let { runCatching { HapticFeedback.valueOf(it) }.getOrNull() }
            ?: if (pref[Keys.HAPTICS_ENABLED] == false) HapticFeedback.OFF else HapticFeedback.MEDIUM
    }.distinctUntilChanged()

    val dimHomeAlpha: Flow<Float> = data.map { it[Keys.DIM_HOME_ALPHA] ?: 0f }.distinctUntilChanged()

    val showFavoriteLabels: Flow<Boolean> =
        data.map { it[Keys.SHOW_FAVORITE_LABELS] ?: true }.distinctUntilChanged()

    val textColorMode: Flow<TextColorMode> = data.map {
        runCatching { TextColorMode.valueOf(it[Keys.TEXT_COLOR_MODE] ?: TextColorMode.AUTO.name) }
            .getOrDefault(TextColorMode.AUTO)
    }.distinctUntilChanged()

    val doubleTapToLock: Flow<Boolean> =
        data.map { it[Keys.DOUBLE_TAP_TO_LOCK] ?: false }.distinctUntilChanged()

    val edgeSide: Flow<EdgeSide> = data.map {
        runCatching { EdgeSide.valueOf(it[Keys.EDGE_SIDE] ?: EdgeSide.BOTH.name) }.getOrDefault(EdgeSide.BOTH)
    }.distinctUntilChanged()

    val scrubStyle: Flow<ScrubStyle> = data.map {
        runCatching { ScrubStyle.valueOf(it[Keys.SCRUB_STYLE] ?: ScrubStyle.BELL.name) }
            .getOrDefault(ScrubStyle.BELL)
    }.distinctUntilChanged()

    val scrubBubbleShape: Flow<ScrubBubbleShape> = data.map {
        runCatching {
            ScrubBubbleShape.valueOf(it[Keys.SCRUB_BUBBLE_SHAPE] ?: ScrubBubbleShape.ROUNDED.name)
        }.getOrDefault(ScrubBubbleShape.ROUNDED)
    }.distinctUntilChanged()

    val rippleParams: Flow<RippleParams> = data.map {
        val d = RippleParams()
        RippleParams(
            speed = (it[Keys.RIPPLE_SPEED] ?: d.speed).coerceIn(RippleParams.SPEED_RANGE),
            damping = (it[Keys.RIPPLE_DAMPING] ?: d.damping).coerceIn(RippleParams.DAMPING_RANGE),
            stiffness = (it[Keys.RIPPLE_STIFFNESS] ?: d.stiffness).coerceIn(RippleParams.STIFFNESS_RANGE),
        )
    }.distinctUntilChanged()

    /** Keep the A-Z strip on screen even when the app list is closed. */
    /**
     * When the strip sits on the home screen with no app list open.
     *
     * Reads the old on/off answer when this has not been set, so nobody's strip appears or
     * disappears on update. LANDSCAPE is for a phone in a car mount, where the strip earns
     * the room it takes and upright it does not.
     */
    val azStripVisibility: Flow<AzStripVisibility> = data.map { pref ->
        pref[Keys.AZ_STRIP_VISIBILITY]?.let { runCatching { AzStripVisibility.valueOf(it) }.getOrNull() }
            ?: if (pref[Keys.ALWAYS_SHOW_AZ] == true) AzStripVisibility.ALWAYS else AzStripVisibility.NEVER
    }.distinctUntilChanged()

    /**
     * Where the letters are drawn. Unset follows the old rule — the side the rows are not
     * aligned against — so an existing home screen does not move its strip on update.
     */
    val azStripSide: Flow<AzStripSide> = data.map { pref ->
        pref[Keys.AZ_STRIP_SIDE]?.let { runCatching { AzStripSide.valueOf(it) }.getOrNull() }
            ?: if (pref[Keys.ALIGN_RIGHT] == true) AzStripSide.LEFT else AzStripSide.RIGHT
    }.distinctUntilChanged()

    /** The A-Z strip inside the app list; the edge gesture still works without it. */
    val showAlphabet: Flow<Boolean> = data.map { it[Keys.SHOW_ALPHABET] ?: true }.distinctUntilChanged()

    /**
     * How far the A-Z wave and its letter bubble come in from the screen edge, as a
     * multiple of the built-in reach. 1 leaves the strip as it was.
     */
    val scrubReach: Flow<Float> = data.map { pref ->
        (pref[Keys.SCRUB_REACH] ?: 1f).coerceIn(MIN_SCRUB_REACH, MAX_SCRUB_REACH)
    }.distinctUntilChanged()

    /** Two favorites per home row, upright and sideways separately. */
    val homeTwoColumnPortrait: Flow<Boolean> =
        data.map { it[Keys.HOME_TWO_COLUMN_PORTRAIT] ?: false }.distinctUntilChanged()
    val homeTwoColumnLandscape: Flow<Boolean> =
        data.map { it[Keys.HOME_TWO_COLUMN_LANDSCAPE] ?: true }.distinctUntilChanged()

    /** Two apps per list row, upright and sideways separately. */
    val listTwoColumnPortrait: Flow<Boolean> =
        data.map { it[Keys.LIST_TWO_COLUMN_PORTRAIT] ?: false }.distinctUntilChanged()
    val listTwoColumnLandscape: Flow<Boolean> =
        data.map { it[Keys.LIST_TWO_COLUMN_LANDSCAPE] ?: true }.distinctUntilChanged()

    /** Where the name goes when a half cell leaves no room for it beside the icon. */
    val twoColumnLabels: Flow<TwoColumnLabels> = data.map { pref ->
        pref[Keys.TWO_COLUMN_LABELS]?.let { runCatching { TwoColumnLabels.valueOf(it) }.getOrNull() }
            ?: TwoColumnLabels.AUTO
    }.distinctUntilChanged()

    /** Lay icons and labels out from the right edge instead of the left. */
    val alignRight: Flow<Boolean> = data.map { it[Keys.ALIGN_RIGHT] ?: false }.distinctUntilChanged()

    val iconPackPackage: Flow<String?> = data.map { it[Keys.ICON_PACK_PACKAGE] }.distinctUntilChanged()

    val nowPlayingEnabled: Flow<Boolean> = data.map { it[Keys.NOW_PLAYING_ENABLED] ?: false }.distinctUntilChanged()

    val widgetId: Flow<Int> = data.map { it[Keys.WIDGET_ID] ?: -1 }.distinctUntilChanged()
    /** Index into the merged (favorites + widget) home list where the widget sits. 0 = top. */
    val widgetPosition: Flow<Int> = data.map { it[Keys.WIDGET_POSITION] ?: 0 }.distinctUntilChanged()

    val homeLayout: Flow<String?> = data.map { it[Keys.HOME_LAYOUT] }.distinctUntilChanged()

    val loneWidgetHeights: Flow<Map<Int, Int>> = data.map { pref ->
        jsonToMap(pref[Keys.LONE_WIDGET_HEIGHTS]).mapNotNull { (k, v) ->
            val id = k.toIntOrNull() ?: return@mapNotNull null
            val h = v.toIntOrNull() ?: return@mapNotNull null
            id to h
        }.toMap()
    }.distinctUntilChanged()

    val azClearOfWidgets: Flow<Boolean> = data.map { it[Keys.AZ_CLEAR_OF_WIDGETS] ?: true }.distinctUntilChanged()

    val widgetHeightDp: Flow<Int> = data.map { it[Keys.WIDGET_HEIGHT_DP] ?: 180 }.distinctUntilChanged()

    /** Home widgets one under another instead of swiped between. */
    val widgetsStacked: Flow<Boolean> =
        data.map { it[Keys.WIDGETS_STACKED] ?: false }.distinctUntilChanged()

    /** Our own clock takes the height of what it is showing, rather than the set height. */
    val widgetHeightAuto: Flow<Boolean> =
        data.map { it[Keys.WIDGET_HEIGHT_AUTO] ?: false }.distinctUntilChanged()

    val widgetIds: Flow<List<Int>> = data.map { readWidgetIds(it) }.distinctUntilChanged()

    /**
     * Whether the launcher's own "not the default home" prompt has been dismissed.
     *
     * Never cleared by anything: the prompt exists to tell someone who does not know, and
     * someone who has said "skip" knows. Asking again on every launch is the behaviour this
     * flag is here to avoid.
     */
    val defaultPromptDismissed: Flow<Boolean> =
        data.map { it[Keys.DEFAULT_PROMPT_DISMISSED] ?: false }.distinctUntilChanged()

    suspend fun dismissDefaultPrompt() {
        context.dataStore.edit { it[Keys.DEFAULT_PROMPT_DISMISSED] = true }
    }

    /** When the release page was last asked, or 0 before this device has ever asked. */
    val lastUpdateCheck: Flow<Long> =
        data.map { it[Keys.LAST_UPDATE_CHECK] ?: 0L }.distinctUntilChanged()

    /**
     * Whether that last ask came back with nothing.
     *
     * What the interval is measured against: a check that answered is not worth repeating for
     * hours, one that did not is worth repeating the next time the launcher is opened.
     */
    val lastUpdateCheckFailed: Flow<Boolean> =
        data.map { it[Keys.LAST_UPDATE_CHECK_FAILED] ?: false }.distinctUntilChanged()

    /**
     * The newest release any check has seen, or 0 while none has answered.
     *
     * Kept rather than only held in memory: a launcher is restarted often, and a check is
     * throttled, so without this the knowledge that an update exists would be forgotten
     * between launches and the row would go back to saying nothing.
     */
    val updateKnownVersion: Flow<Int> =
        data.map { it[Keys.UPDATE_KNOWN_VERSION] ?: 0 }.distinctUntilChanged()

    /** The newest release the user has already been told about, so it is only said once. */
    val updatePromptedVersion: Flow<Int> =
        data.map { it[Keys.UPDATE_PROMPTED_VERSION] ?: 0 }.distinctUntilChanged()

    /**
     * What the user answered when the launcher offered automatic checks on its first launch.
     *
     * Nothing is asked of the release page until this is [UpdateConsent.ALLOWED]. A build from
     * before the question existed is migrated: its switch was only ever turned on by the user,
     * so an "on" becomes an answer and anything else becomes "still to ask".
     */
    val updateConsent: Flow<UpdateConsent> =
        data.map { pref ->
            pref[Keys.UPDATE_CONSENT]?.let { UpdateConsent.entries.getOrElse(it) { UpdateConsent.UNASKED } }
                ?: if (pref[Keys.UPDATE_AUTO_CHECK] == true) UpdateConsent.ALLOWED else UpdateConsent.UNASKED
        }.distinctUntilChanged()

    suspend fun setUpdateConsent(value: UpdateConsent) {
        context.dataStore.edit { it[Keys.UPDATE_CONSENT] = value.ordinal }
    }

    /**
     * Whether the release page may be asked on its own, without being asked first.
     *
     * True only after the first-launch question was answered with "allow"; the manual "check for
     * updates" in Settings always works. A check nobody opted into reads as intrusive to some
     * stores, so the request happens only after that answer. The check itself reads the public
     * release page and sends nothing else; see [UpdateChecker].
     */
    val updateAutoCheck: Flow<Boolean> =
        updateConsent.map { it == UpdateConsent.ALLOWED }.distinctUntilChanged()

    suspend fun setUpdateAutoCheck(value: Boolean) {
        setUpdateConsent(if (value) UpdateConsent.ALLOWED else UpdateConsent.DENIED)
    }

    /** When the "update available" dialog was last shown, so a long-open app can throttle it. */
    val lastUpdatePrompt: Flow<Long> =
        data.map { it[Keys.LAST_UPDATE_PROMPT] ?: 0L }.distinctUntilChanged()

    /**
     * Records that a check ran just now, and what it saw.
     *
     * The timestamp is written whether or not the check answered, so an unreachable release
     * page is not retried on every one of the many times a launcher is opened in a day; [failed]
     * is what shortens the wait to the next one, so a phone that was offline or blocked for a
     * minute is not stuck saying so for the rest of the day. The version only ever moves
     * forward: a check that saw an older one — the answer to a comparison that is still "up to
     * date" — must not erase what a previous one found.
     */
    suspend fun recordUpdateCheck(knownVersion: Int, nowMillis: Long, failed: Boolean) {
        context.dataStore.edit { pref ->
            pref[Keys.LAST_UPDATE_CHECK] = nowMillis
            pref[Keys.LAST_UPDATE_CHECK_FAILED] = failed
            val seen = maxOf(pref[Keys.UPDATE_KNOWN_VERSION] ?: 0, knownVersion)
            if (seen > 0) pref[Keys.UPDATE_KNOWN_VERSION] = seen
        }
    }

    suspend fun markUpdatePrompted(version: Int, nowMillis: Long) {
        context.dataStore.edit {
            it[Keys.UPDATE_PROMPTED_VERSION] = version
            it[Keys.LAST_UPDATE_PROMPT] = nowMillis
        }
    }

    /**
     * The widget's own left/right inset. Absent means it has never been set apart, so it
     * follows the favorites and nothing moves the first time this key appears.
     */
    val widgetSidePaddingDp: Flow<Int> =
        data.map { it[Keys.WIDGET_SIDE_PADDING_DP] ?: it[Keys.SIDE_PADDING_DP] ?: 20 }.distinctUntilChanged()

    /**
     * How far the widget is shifted sideways, negative left and positive right.
     *
     * A third-party widget lays out its own contents and most clocks center theirs, which
     * nothing out here can reach inside. Moving the whole widget is what moves them. Side
     * padding already sets how wide it is; this is only where that width sits.
     */
    val widgetOffsetXDp: Flow<Int> =
        data.map { (it[Keys.WIDGET_OFFSET_X_DP] ?: 0).coerceIn(-200, 200) }.distinctUntilChanged()

    /** Opening the app list by swiping up from the home screen. */
    val swipeUpOpensList: Flow<Boolean> =
        data.map { it[Keys.SWIPE_UP_OPENS_LIST] ?: false }.distinctUntilChanged()

    /**
     * What pushing up past the end of the home screen does (#194): the app list, recent apps,
     * the assistant, or an app by its key. Null for nothing. The app list is kept in the
     * switch it always was, so a stored choice from before this means the same thing it did.
     */
    val swipeUpAction: Flow<String?> = data.map { pref ->
        swipeUpFrom(pref[Keys.SWIPE_UP_ACTION], pref[Keys.SWIPE_UP_OPENS_LIST] == true)
    }.distinctUntilChanged()

    /**
     * What pulling down on the home screen does (#225): the notifications unless told
     * otherwise, or null for nothing.
     */
    val swipeDownAction: Flow<String?> =
        data.map { pref -> swipeDownFrom(pref[Keys.SWIPE_DOWN_ACTION]) }.distinctUntilChanged()

    val appListSearchEnabled: Flow<Boolean> =
        data.map { it[Keys.APPLIST_SEARCH_ENABLED] ?: false }.distinctUntilChanged()

    /** Within thumb reach on a tall phone, rather than up by the status bar. */
    val appListSearchBottom: Flow<Boolean> =
        data.map { it[Keys.APPLIST_SEARCH_BOTTOM] ?: false }.distinctUntilChanged()

    /**
     * Lets a search reach apps hidden from the list.
     *
     * Off by default: hidden means hidden, and someone who hid an app did not ask for it back.
     */
    val appListSearchHidden: Flow<Boolean> =
        data.map { it[Keys.APPLIST_SEARCH_HIDDEN] ?: false }.distinctUntilChanged()

    /** Orders each letter's apps by how often they were opened from here, rather than by name. */
    val sortByUsage: Flow<Boolean> = data.map { it[Keys.SORT_BY_USAGE] ?: false }.distinctUntilChanged()

    val launchCounts: Flow<Map<String, Int>> = data.map { pref ->
        jsonToMap(pref[Keys.LAUNCH_COUNTS]).mapValues { (_, v) -> v.toIntOrNull() ?: 0 }
    }.distinctUntilChanged()

    /** Width of the invisible strip at each screen edge that opens the app list. */
    val edgeZoneWidthDp: Flow<Int> = data.map { it[Keys.EDGE_ZONE_WIDTH_DP] ?: 40 }.distinctUntilChanged()

    /**
     * How much of the very edge is left to the system rather than taken by the strip.
     *
     * Android's back gesture starts at the screen edge and so does this strip, so on a phone
     * with gesture navigation the two are reaching for the same pixels. Giving the outermost
     * few back means a swipe that starts right at the edge goes back and one that starts just
     * inside it scrubs.
     *
     * Zero by default: on a phone with buttons there is nothing to share with, and anyone the
     * conflict bothers can say so.
     */
    /**
     * Whether the room left for the back gesture follows the system's own gesture area.
     *
     * Android says exactly how far in from each edge its back gesture reaches, and says zero
     * when navigation is by buttons — so following it gives a phone with gesture navigation
     * the room it needs and changes nothing for one without. On unless someone has already
     * set the gap by hand, in which case their number stands.
     */
    val edgeZoneInsetAuto: Flow<Boolean> =
        data.map { it[Keys.EDGE_ZONE_INSET_AUTO] ?: (it[Keys.EDGE_ZONE_INSET_DP] == null) }
            .distinctUntilChanged()

    val edgeZoneInsetDp: Flow<Int> =
        data.map { (it[Keys.EDGE_ZONE_INSET_DP] ?: 0).coerceIn(EDGE_ZONE_INSET_RANGE) }
            .distinctUntilChanged()

    val quickLaunchLeft: Flow<String?> = data.map { it[Keys.QUICK_LAUNCH_LEFT] }.distinctUntilChanged()

    val quickLaunchRight: Flow<String?> = data.map { it[Keys.QUICK_LAUNCH_RIGHT] }.distinctUntilChanged()

    /** What a swipe under the favorites does, on each side. Same list the button offers. */
    val quickLaunchLeftAction: Flow<CornerAction> = readCornerAction(
        Keys.QUICK_LAUNCH_LEFT_ACTION, CornerAction.OPEN_APP,
    )

    val quickLaunchRightAction: Flow<CornerAction> = readCornerAction(
        Keys.QUICK_LAUNCH_RIGHT_ACTION, CornerAction.OPEN_APP,
    )

    /** Drawing icons at all; off leaves text-only rows everywhere. */
    val showAppIcons: Flow<Boolean> = data.map { it[Keys.SHOW_APP_ICONS] ?: true }.distinctUntilChanged()

    /**
     * Falls back to the one switch these two were split out of, so anyone who had turned icons
     * off keeps them off in both places rather than having half of them come back.
     */
    val showFavoriteIcons: Flow<Boolean> =
        data.map { it[Keys.SHOW_FAVORITE_ICONS] ?: it[Keys.SHOW_APP_ICONS] ?: true }
            .distinctUntilChanged()

    /**
     * Apps kept out of the computed favorites, while still in the A-Z list.
     *
     * Hiding an app takes it out of everywhere, which is the wrong tool for an app you open
     * often and would rather not have a tap away. Only consulted while the favorites are the
     * computed ones; a manual list already says what is on it.
     */
    val frequentExcluded: Flow<Set<String>> =
        data.map { it[Keys.FREQUENT_EXCLUDED] ?: emptySet() }.distinctUntilChanged()

    val frequentPinned: Flow<Set<String>> =
        data.map { it[Keys.FREQUENT_PINNED] ?: emptySet() }.distinctUntilChanged()

    val favoritesSource: Flow<FavoritesSource> =
        data.map { prefs ->
            prefs[Keys.FAVORITES_SOURCE]
                ?.let { name -> runCatching { FavoritesSource.valueOf(name) }.getOrNull() }
                ?: FavoritesSource.MANUAL
        }.distinctUntilChanged()

    /** How many of the most-opened apps the favorites section shows when it is computed. */
    val frequentCount: Flow<Int> =
        data.map { (it[Keys.FREQUENT_COUNT] ?: 6).coerceIn(FREQUENT_RANGE) }.distinctUntilChanged()

    val showListHeaders: Flow<Boolean> =
        data.map { it[Keys.SHOW_LIST_HEADERS] ?: true }.distinctUntilChanged()

    val notificationBadges: Flow<Boolean> =
        data.map { it[Keys.NOTIFICATION_BADGES] ?: false }.distinctUntilChanged()

    /**
     * Whether the newest notification's words are shown under an app's name.
     *
     * Off by default, and deliberately not tied to the badge: a count says something is waiting,
     * the text says what it is, and those are different amounts of the user's business.
     */
    val notificationPreview: Flow<Boolean> =
        data.map { it[Keys.NOTIFICATION_PREVIEW] ?: false }.distinctUntilChanged()

    /** ARGB for the notification previews; zero follows the theme. */
    val notificationColor: Flow<Int> =
        data.map { it[Keys.NOTIFICATION_COLOR] ?: 0 }.distinctUntilChanged()

    /** Point size for the notification lines under home screen apps. */
    val notificationTextSp: Flow<Int> =
        data.map { (it[Keys.NOTIFICATION_TEXT_SP] ?: 12).coerceIn(NOTIFICATION_TEXT_SP_RANGE) }
            .distinctUntilChanged()

    /**
     * Whether the launcher keeps whole notifications for its own panel.
     *
     * A larger step than the one-line preview: the panel shows what every app posted, with
     * its buttons. Off by default, and nothing is kept while it is off.
     */
    val notificationPanel: Flow<Boolean> =
        data.map { it[Keys.NOTIFICATION_PANEL] ?: false }.distinctUntilChanged()

    /** How a frozen (or paused) app is drawn so it reads as set aside. */
    val frozenLook: Flow<FrozenLook> =
        data.map { frozenLookOf(it[Keys.FROZEN_LOOK], it[Keys.DIM_PAUSED_APPS]) }
            .distinctUntilChanged()

    /**
     * Screenshot disguise: mainstream names and borrowed icons everywhere, status bar hidden.
     * Computed, never stored per app — switching it off restores everything by itself.
     * A mode, not a setting: backups never carry it (see NEVER_EXPORT).
     */
    val screenshotMode: Flow<Boolean> =
        data.map { it[Keys.SCREENSHOT_MODE] ?: false }.distinctUntilChanged()

    /**
     * Developer mode's fake screen density, as a percentage of the real one.
     *
     * 100 is the device as it is. Below 100 the screen holds more dp and reads as a larger
     * phone; above 100 it holds fewer and reads as a smaller one. Only developer mode may set
     * it, and leaving developer mode puts it back to 100.
     */
    val devScalePercent: Flow<Int> =
        data.map { (it[Keys.DEV_SCALE_PERCENT] ?: 100).coerceIn(MIN_DEV_SCALE, MAX_DEV_SCALE) }
            .distinctUntilChanged()

    suspend fun devScalePercentNow(): Int = devScalePercent.first()

    suspend fun setDevScalePercent(percent: Int) {
        context.dataStore.edit {
            it[Keys.DEV_SCALE_PERCENT] = percent.coerceIn(MIN_DEV_SCALE, MAX_DEV_SCALE)
        }
    }

    /** Dark theme all the time, whatever the system and the night window say. */
    val alwaysDark: Flow<Boolean> =
        data.map { it[Keys.ALWAYS_DARK] ?: false }.distinctUntilChanged()

    /** Dark theme on a nightly schedule instead of following the system. */
    val autoDark: Flow<Boolean> =
        data.map { it[Keys.AUTO_DARK] ?: false }.distinctUntilChanged()

    /** Night starts at this hour for the auto-dark schedule. */
    val nightStartHour: Flow<Int> =
        data.map { (it[Keys.NIGHT_START_HOUR] ?: 19).coerceIn(0, 23) }.distinctUntilChanged()

    /** Night ends at this hour for the auto-dark schedule. */
    val nightEndHour: Flow<Int> =
        data.map { (it[Keys.NIGHT_END_HOUR] ?: 7).coerceIn(0, 23) }.distinctUntilChanged()

    /** Two-finger pinch on the home screen resizes the icons. */
    val pinchToResize: Flow<Boolean> =
        data.map { it[Keys.PINCH_TO_RESIZE] ?: true }.distinctUntilChanged()

    /** Skip the launcher's own transitions, for anyone who finds them distracting. */
    val reduceMotion: Flow<Boolean> =
        data.map { it[Keys.REDUCE_MOTION] ?: false }.distinctUntilChanged()

    /** Whether the top-used apps carry the Frequent tag on their own, following the counts. */
    val autoFrequentTag: Flow<Boolean> =
        data.map { it[Keys.AUTO_FREQUENT_TAG] ?: false }.distinctUntilChanged()

    /**
     * Every word the auto-tagger has ever added, in whatever language was current. The static
     * reserved set covers the shipped languages; this covers any language added later, so its
     * word is refused by hand and taken back with the switch exactly like the others.
     */
    val autoFrequentWords: Flow<Set<String>> =
        data.map { it[Keys.AUTO_FREQUENT_WORDS] ?: emptySet() }.distinctUntilChanged()

    /** Apps that ask for the device's own lock before they open. */
    val lockedApps: Flow<Set<String>> =
        data.map { it[Keys.LOCKED_APPS] ?: emptySet() }.distinctUntilChanged()

    /**
     * How long an unlocked app stays open, in seconds; 0 asks on every tap.
     *
     * Kept short by default: the point of a lock is that handing the phone over does not
     * hand over the app with it.
     */
    val appLockTimeout: Flow<Int> =
        data.map { (it[Keys.APP_LOCK_TIMEOUT] ?: 0).coerceAtLeast(0) }.distinctUntilChanged()

    /** Whether a screen-off forgets which locked apps were opened. */
    val appLockScreenOff: Flow<Boolean> =
        data.map { it[Keys.APP_LOCK_SCREEN_OFF] ?: true }.distinctUntilChanged()

    suspend fun appLockTimeoutNow(): Int = appLockTimeout.first()

    suspend fun appLockScreenOffNow(): Boolean = appLockScreenOff.first()

    suspend fun lockedAppsNow(): Set<String> = lockedApps.first()

    /** Free-form tags per app, so an app can be gathered under several headings at once. */
    val appTags: Flow<Map<String, Set<String>>> = data.map { pref ->
        val raw = pref[Keys.APP_TAGS] ?: return@map emptyMap()
        runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    when (val v = obj.opt(k)) {
                        is org.json.JSONArray -> {
                            val set = buildSet {
                                for (i in 0 until v.length()) {
                                    v.optString(i).trim().takeIf { it.isNotEmpty() }?.let { add(it) }
                                }
                            }
                            if (set.isNotEmpty()) put(k, set)
                        }
                        // The first cut stored one tag as a plain string; read it as a set of one.
                        is String -> v.trim().takeIf { it.isNotEmpty() }?.let { put(k, setOf(it)) }
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }.distinctUntilChanged()

    /** How far down the screen a scrubbed letter is parked, as a percentage of the viewport. */
    val sectionTopPercent: Flow<Int> =
        data.map { (it[Keys.SECTION_TOP_PERCENT] ?: 26).coerceIn(SECTION_TOP_RANGE) }
            .distinctUntilChanged()

    /**
     * The app a button in the bottom corner opens, or null for no button at all.
     *
     * Null rather than a flag beside a key: there is nothing to draw without an app to draw it
     * for, so the two cannot disagree.
     */
    val cornerButtonKey: Flow<String?> = data.map { it[Keys.CORNER_BUTTON_KEY] }.distinctUntilChanged()

    /**
     * Whether opening the app list puts the cursor in the search box and the keyboard up.
     *
     * Off by default: the keyboard covers half of what was just opened, and most openings are
     * to look rather than to type.
     */
    val autoKeyboard: Flow<Boolean> =
        data.map { it[Keys.AUTO_KEYBOARD] ?: false }.distinctUntilChanged()

    /**
     * Whether the letters at the end of the list reach the same line as the rest.
     *
     * Off by default because the room they need is real: a screen's worth of empty space under
     * the last app, which is there whenever the list is open rather than only when it is used.
     */
    val lastLetterToLine: Flow<Boolean> =
        data.map { it[Keys.LAST_LETTER_TO_LINE] ?: true }.distinctUntilChanged()

    /**
     * Whether there has ever been a favorite on the home screen.
     *
     * The empty-favorites prompt is for someone who does not yet know how, and it had no way of
     * telling them from someone who knows exactly how and wants none — so a bare home screen by
     * choice carried the hint for good.
     */
    val favoritesEverSet: Flow<Boolean> =
        data.map { it[Keys.FAVORITES_EVER_SET] ?: false }.distinctUntilChanged()

    /**
     * Whether the edge that opens the app list is only as tall as the letters it shows.
     *
     * Off by default. The whole edge has always been live, and quietly taking that away is a
     * louder complaint than the one it answers — but on a home screen with a widget in reach of
     * the edge, a strip down the whole side is in the way of the widget.
     */
    val edgeZoneBandOnly: Flow<Boolean> =
        data.map { it[Keys.EDGE_ZONE_BAND_ONLY] ?: false }.distinctUntilChanged()

    /**
     * Whether a search that matches no app offers to hand the words to the browser.
     *
     * Off by default, and it is a row to tap rather than something that happens: typing in the
     * launcher does not reach a search engine because you stopped typing.
     */
    val webSearchFallback: Flow<Boolean> =
        data.map { it[Keys.WEB_SEARCH_FALLBACK] ?: false }.distinctUntilChanged()

    /** Whether swiping up puts the cursor in the search box rather than only opening the list. */
    val swipeUpOpensSearch: Flow<Boolean> =
        data.map { it[Keys.SWIPE_UP_OPENS_SEARCH] ?: false }.distinctUntilChanged()

    /**
     * Whether the private space's apps get a section of their own below the alphabet.
     *
     * Off by default. An app installed in both profiles has the same name in both, and only
     * someone who keeps a private space has any idea which of the two they are looking at.
     */
    val privateSpaceSection: Flow<Boolean> =
        data.map { it[Keys.PRIVATE_SPACE_SECTION] ?: false }.distinctUntilChanged()

    /** Whether the list ends with what was installed most recently. */
    val recentSection: Flow<Boolean> =
        data.map { it[Keys.RECENT_SECTION] ?: false }.distinctUntilChanged()

    /** How many of them. */
    val recentSectionCount: Flow<Int> =
        data.map { (it[Keys.RECENT_SECTION_COUNT] ?: 5).coerceIn(RECENT_SECTION_RANGE) }
            .distinctUntilChanged()

    /**
     * Whether unlocking the private space leaves the app list open.
     *
     * Off by default, as it always behaved: the list closes and the home screen comes back.
     * On, the list stays where the space's apps are about to appear.
     */
    val stayAfterPrivateUnlock: Flow<Boolean> =
        data.map { it[Keys.STAY_AFTER_PRIVATE_UNLOCK] ?: false }.distinctUntilChanged()

    /**
     * Whether a favorite answers a tap only on its icon and name.
     *
     * Off by default, which is how it always behaved: the whole line is the button. On, the
     * rest of the line is home screen again, for anyone opening apps they never meant to by
     * tapping beside a name.
     */
    val compactTapArea: Flow<Boolean> =
        data.map { it[Keys.COMPACT_TAP_AREA] ?: false }.distinctUntilChanged()

    /**
     * Whether launcher text carries a shadow, for reading it over a busy wallpaper.
     *
     * Only ever behind light text. A shadow under dark text on a light wallpaper muddies it
     * rather than separating it, so the setting asks for contrast and this decides where
     * contrast is actually gained.
     */
    val textShadow: Flow<Boolean> =
        data.map { it[Keys.TEXT_SHADOW] ?: false }.distinctUntilChanged()

    /** How strong that shadow is; the default is the look it shipped with. */
    val textShadowStrength: Flow<Int> =
        data.map { (it[Keys.TEXT_SHADOW_STRENGTH] ?: DEFAULT_SHADOW_STRENGTH).coerceIn(SHADOW_STRENGTH_RANGE) }
            .distinctUntilChanged()

    /**
     * Whether a work profile's apps say so after their name.
     *
     * On, since anyone with a work profile has two of several apps and no way to tell them
     * apart in a list of names. Nothing to see for anyone who has no second profile.
     */
    val markWorkApps: Flow<Boolean> =
        data.map { it[Keys.MARK_WORK_APPS] ?: true }.distinctUntilChanged()

    /**
     * Whether the rest of the list fades while a finger travels the alphabet.
     *
     * On, as it has always been — the fade is what makes the letter you are on findable. Off
     * for anyone who would rather keep sight of what is around it.
     */
    val dimOthersScrubbing: Flow<Boolean> =
        data.map { it[Keys.DIM_OTHERS_SCRUBBING] ?: true }.distinctUntilChanged()

    /** Whether resting a finger on a letter walks the list on through that letter's apps. */
    val holdScroll: Flow<Boolean> =
        data.map { it[Keys.HOLD_SCROLL] ?: false }.distinctUntilChanged()

    /**
     * Whether dragging past either end of the strip pushes it along instead of closing the
     * list, and whether dragging past Z goes to the end of the list.
     */
    val stripFollowsPastEnds: Flow<Boolean> =
        data.map { it[Keys.STRIP_FOLLOWS_PAST_ENDS] ?: false }.distinctUntilChanged()

    /** Rows a second while it does. */
    val holdScrollSpeed: Flow<Int> =
        data.map { (it[Keys.HOLD_SCROLL_SPEED] ?: 4).coerceIn(HOLD_SCROLL_RANGE) }
            .distinctUntilChanged()

    val showSettingsRow: Flow<Boolean> =
        data.map { it[Keys.SHOW_SETTINGS_ROW] ?: true }.distinctUntilChanged()

    /** Whether folders stand in the A-Z list by their own names. Off by default. */
    val appListFolders: Flow<Boolean> =
        data.map { it[Keys.APPLIST_FOLDERS] ?: false }.distinctUntilChanged()

    /** Whether those folders get a section of their own above the letters. Off by default. */
    val appListFoldersAtTop: Flow<Boolean> =
        data.map { it[Keys.APPLIST_FOLDERS_AT_TOP] ?: false }.distinctUntilChanged()

    /** Whether an app in a listed folder is left out from under its own letter. Off by default. */
    val appListHideFolderApps: Flow<Boolean> =
        data.map { it[Keys.APPLIST_HIDE_FOLDER_APPS] ?: false }.distinctUntilChanged()

    /**
     * Whether sliding off the letters onto the list and letting go on an app opens it. Off by
     * default: it turns the strip from an index into a launcher, and only some people want the
     * alphabet to also be a menu.
     */
    val releaseToLaunch: Flow<Boolean> =
        data.map { it[Keys.RELEASE_TO_LAUNCH] ?: false }.distinctUntilChanged()

    val closeFolderOnLaunch: Flow<Boolean> =
        data.map { it[Keys.CLOSE_FOLDER_ON_LAUNCH] ?: false }.distinctUntilChanged()

    /** Opening a folder on the home screen closes the others there. */
    val oneFolderOpen: Flow<Boolean> =
        data.map { it[Keys.ONE_FOLDER_OPEN] ?: false }.distinctUntilChanged()

    /**
     * Reads [key], falling back to the shared alignment and then to the old right-handed
     * boolean, so an upgrade keeps whichever side the user had chosen and splitting the two
     * lists apart starts them both where they already were.
     */
    private fun readAlignment(pref: Preferences, key: Preferences.Key<String>): HomeAlignment {
        val stored = pref[key] ?: pref[Keys.ALIGNMENT]
        return when {
            stored != null -> runCatching { HomeAlignment.valueOf(stored) }.getOrDefault(HomeAlignment.LEFT)
            pref[Keys.ALIGN_RIGHT] == true -> HomeAlignment.RIGHT
            else -> HomeAlignment.LEFT
        }
    }

    /** How the favorites on the home screen line up. */
    val alignment: Flow<HomeAlignment> =
        data.map { readAlignment(it, Keys.ALIGNMENT) }.distinctUntilChanged()

    /** How the A-Z list lines up, which people want to differ from the home screen. */
    val appListAlignment: Flow<HomeAlignment> =
        data.map { readAlignment(it, Keys.APPLIST_ALIGNMENT) }.distinctUntilChanged()

    val iconSide: Flow<IconSide> = data.map {
        runCatching { IconSide.valueOf(it[Keys.ICON_SIDE] ?: IconSide.LEFT.name) }
            .getOrDefault(IconSide.LEFT)
    }.distinctUntilChanged()

    /** How long a pull-down keeps the status bar on screen before it fades away again. */
    val statusBarPeekSeconds: Flow<Int> =
        data.map { it[Keys.STATUS_BAR_PEEK_SECONDS] ?: 5 }.distinctUntilChanged()

    /** Null while the A-Z strip follows the favorites; a set range is a fraction of the viewport. */
    val scrubBand: Flow<Pair<Float, Float>?> = data.map { pref ->
        val top = pref[Keys.AZ_BAND_TOP_FRACTION]
        val height = pref[Keys.AZ_BAND_HEIGHT_FRACTION]
        if (top != null && height != null) top to height else null
    }.distinctUntilChanged()

    /** 0 = installed before this scheme, 1 = a genuine first run. Absent until [ensureInstallMarker]. */
    val layoutDefaultsVersion: Flow<Int?> =
        data.map { it[Keys.LAYOUT_DEFAULTS_VERSION] }.distinctUntilChanged()

    /** Whether the first-run clock has already been offered, so a removed one never returns. */
    val clockDefaultSeeded: Flow<Boolean> =
        data.map { it[Keys.CLOCK_DEFAULT_SEEDED] ?: false }.distinctUntilChanged()

    val welcomeSeen: Flow<Boolean> = data.map { it[Keys.WELCOME_SEEN] ?: false }.distinctUntilChanged()

    /** True once any padding has been set by hand, which retires the computed first-run layout. */
    val hasCustomLayout: Flow<Boolean> =
        data.map { pref -> padKeys.any { pref.contains(it) } }.distinctUntilChanged()

    /**
     * Whether the favorites' own top gap has been set by hand.
     *
     * What retires the computed centred placement, rather than any layout padding at all.
     * Adjusting the gap *below* the favorites used to retire it too, which meant the centred
     * top had to be written out first to keep them where they were — and getting that wrong
     * sent them to the top of the screen with no obvious way back.
     */
    val hasCustomFavoritesTop: Flow<Boolean> =
        data.map { pref -> pref.contains(Keys.FAVORITES_PAD_TOP) }.distinctUntilChanged()

    suspend fun setHidden(componentKey: String, hidden: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.HIDDEN_APPS] ?: emptySet()
            pref[Keys.HIDDEN_APPS] = if (hidden) current + componentKey else current - componentKey
        }
    }

    /** Adds or moves an app in the freeze list, or drops it when [method] is null. */
    suspend fun setFreezeMethod(packageName: String, method: FreezeMethod?) {
        context.dataStore.edit { pref ->
            val current = jsonToMap(pref[Keys.FREEZE_METHODS]).toMutableMap()
            if (method == null) current.remove(packageName) else current[packageName] = method.name
            pref[Keys.FREEZE_METHODS] = mapToJson(current)
        }
    }

    /** Records how one listed app was drawn and launched, so its row can be rebuilt later. */
    suspend fun setFreezeRow(key: String, row: FreezeRow) {
        setFreezeRows(mapOf(key to row))
    }

    /** The same for a whole batch, in one store pass. */
    suspend fun setFreezeRows(rows: Map<String, FreezeRow>) {
        if (rows.isEmpty()) return
        context.dataStore.edit { pref ->
            val labels = jsonToMap(pref[Keys.FREEZE_LABELS]).toMutableMap()
            val components = jsonToMap(pref[Keys.FREEZE_COMPONENTS]).toMutableMap()
            rows.forEach { (key, row) ->
                val label = row.label?.takeIf { it.isNotBlank() }
                if (label == null) labels.remove(key) else labels[key] = label
                val component = row.component?.takeIf { it.isNotBlank() }
                if (component == null) components.remove(key) else components[key] = component
            }
            pref[Keys.FREEZE_LABELS] = mapToJson(labels)
            pref[Keys.FREEZE_COMPONENTS] = mapToJson(components)
        }
    }

    /** Adds or moves a whole batch in one write, so Select all is one store pass. */
    suspend fun setFreezeMethods(entries: Map<String, FreezeMethod>) {
        context.dataStore.edit { pref ->
            val current = jsonToMap(pref[Keys.FREEZE_METHODS]).toMutableMap()
            entries.forEach { (packageName, method) -> current[packageName] = method.name }
            pref[Keys.FREEZE_METHODS] = mapToJson(current)
        }
    }

    /** Drops an app from the list entirely, applied state and pin included. */
    suspend fun removeFreezeTarget(packageName: String) {
        context.dataStore.edit { pref ->
            val current = jsonToMap(pref[Keys.FREEZE_METHODS]).toMutableMap()
            current.remove(packageName)
            pref[Keys.FREEZE_METHODS] = mapToJson(current)
            pref[Keys.FREEZE_APPLIED] = (pref[Keys.FREEZE_APPLIED] ?: emptySet()) - packageName
            // A permanent flag on a row that left the list would name nothing and would
            // exempt the app if it were ever listed again.
            pref[Keys.FREEZE_PERMANENT] = (pref[Keys.FREEZE_PERMANENT] ?: emptySet()) - packageName
            // A pin on an app that left the list would name nothing and, worse, resurrect
            // the app's exemption if it were ever listed again.
            pref[Keys.FREEZE_PINNED] = (pref[Keys.FREEZE_PINNED] ?: emptySet()) - packageName
            pref[Keys.FREEZE_LABELS] = mapToJson(
                jsonToMap(pref[Keys.FREEZE_LABELS]).toMutableMap().apply { remove(packageName) }
            )
            pref[Keys.FREEZE_COMPONENTS] = mapToJson(
                jsonToMap(pref[Keys.FREEZE_COMPONENTS]).toMutableMap().apply { remove(packageName) }
            )
        }
    }

    /** Drops a whole batch from the list and from the applied set in one write. */
    suspend fun removeFreezeTargets(packages: Collection<String>) {
        if (packages.isEmpty()) return
        context.dataStore.edit { pref ->
            val current = jsonToMap(pref[Keys.FREEZE_METHODS]).toMutableMap()
            packages.forEach { current.remove(it) }
            pref[Keys.FREEZE_METHODS] = mapToJson(current)
            pref[Keys.FREEZE_APPLIED] = (pref[Keys.FREEZE_APPLIED] ?: emptySet()) - packages.toSet()
            pref[Keys.FREEZE_PERMANENT] = (pref[Keys.FREEZE_PERMANENT] ?: emptySet()) - packages.toSet()
            pref[Keys.FREEZE_PINNED] = (pref[Keys.FREEZE_PINNED] ?: emptySet()) - packages.toSet()
            listOf(Keys.FREEZE_LABELS, Keys.FREEZE_COMPONENTS).forEach { key ->
                pref[key] = mapToJson(
                    jsonToMap(pref[key]).toMutableMap().apply { packages.forEach { remove(it) } }
                )
            }
        }
    }

    /** Empties the freeze list and its applied set; used when the feature is turned off. */
    suspend fun clearFreezePlan(except: Set<String> = emptySet()) {
        context.dataStore.edit { pref ->
            if (except.isEmpty()) {
                pref.remove(Keys.FREEZE_METHODS)
                pref.remove(Keys.FREEZE_APPLIED)
                pref.remove(Keys.FREEZE_PINNED)
                pref.remove(Keys.FREEZE_PERMANENT)
                pref.remove(Keys.FREEZE_CHANNELS)
                pref.remove(Keys.FREEZE_LABELS)
                pref.remove(Keys.FREEZE_COMPONENTS)
            } else {
                // A locked key keeps its record: the feature going away must not discard the
                // only description of a state the lock still has to be able to undo.
                val methods = jsonToMap(pref[Keys.FREEZE_METHODS]).toMutableMap()
                val labels = jsonToMap(pref[Keys.FREEZE_LABELS]).toMutableMap()
                val components = jsonToMap(pref[Keys.FREEZE_COMPONENTS]).toMutableMap()
                val drop = (methods.keys + labels.keys + components.keys).filterNot { it in except }
                drop.forEach {
                    methods.remove(it)
                    labels.remove(it)
                    components.remove(it)
                }
                pref[Keys.FREEZE_METHODS] = mapToJson(methods)
                pref[Keys.FREEZE_APPLIED] =
                    (pref[Keys.FREEZE_APPLIED] ?: emptySet()).filterNot { it in except }.toSet()
                pref[Keys.FREEZE_PINNED] =
                    (pref[Keys.FREEZE_PINNED] ?: emptySet()).filterNot { it in except }.toSet()
                pref[Keys.FREEZE_PERMANENT] =
                    (pref[Keys.FREEZE_PERMANENT] ?: emptySet()).filterNot { it in except }.toSet()
                // Turning the feature off forgets the channel preference as well: it is only
                // meaningful while there is a list to freeze.
                pref.remove(Keys.FREEZE_CHANNELS)
                pref[Keys.FREEZE_LABELS] = mapToJson(labels)
                pref[Keys.FREEZE_COMPONENTS] = mapToJson(components)
            }
            pref[Keys.FREEZE_AUTO_ENABLED] = false
            pref[Keys.FREEZE_SYSTEM_APPS] = false
        }
    }

    suspend fun setFreezeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_ENABLED] = enabled }
    }

    /**
     * Turns off the two gesture actions that only exist for freezing.
     *
     * Leaving one selected while its option is gone would keep freezing apps from a button
     * the user can no longer explain.
     */
    suspend fun clearFreezeActionBindings() {
        val freezeActions = setOf(CornerAction.FREEZE_ALL.name, CornerAction.UNFREEZE_ALL.name)
        context.dataStore.edit { pref ->
            listOf(
                Keys.QUICK_LAUNCH_LEFT_ACTION,
                Keys.QUICK_LAUNCH_RIGHT_ACTION,
                Keys.CORNER_TAP_ACTION,
                Keys.CORNER_SWIPE_ACTION,
            ).forEach { key ->
                if (pref[key] in freezeActions) pref[key] = CornerAction.DO_NOTHING.name
            }
        }
    }

    /** Pins or unpins one key: whether a bulk lift may touch it. */
    suspend fun setFreezePinned(key: String, pinned: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.FREEZE_PINNED] ?: emptySet()
            pref[Keys.FREEZE_PINNED] = if (pinned) current + key else current - key
        }
    }

    /** Replaces the whole pinned set, for a caller that already knows the batch it wants. */
    suspend fun setFreezePinnedKeys(keys: Set<String>) {
        context.dataStore.edit { pref -> pref[Keys.FREEZE_PINNED] = keys }
    }

    /** Adds pins in one transaction, so a concurrent toggle is not lost to a read-then-write. */
    suspend fun addFreezePinnedKeys(keys: Set<String>) {
        if (keys.isEmpty()) return
        context.dataStore.edit { pref ->
            pref[Keys.FREEZE_PINNED] = (pref[Keys.FREEZE_PINNED] ?: emptySet()) + keys
        }
    }

    /** Marks packages as actually frozen, or no longer, with [applied] saying which. */
    suspend fun setFreezeApplied(packages: Set<String>, applied: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.FREEZE_APPLIED] ?: emptySet()
            pref[Keys.FREEZE_APPLIED] = if (applied) current + packages else current - packages
        }
    }

    suspend fun setFreezeDialogReady() {
        context.dataStore.edit { it[Keys.FREEZE_DIALOG_READY] = true }
    }

    /**
     * One-time carry-over from the build that recorded the apps *let out* rather than the ones
     * frozen. The list is unchanged and the other set is its complement, so an app that was
     * frozen stays frozen and one that was lifted stays lifted.
     *
     * Returns whether it wrote anything, so the caller only reloads when the answer changed.
     */
    suspend fun migrateFreezeApplied(): Boolean {
        var wrote = false
        context.dataStore.edit { pref ->
            if (pref.contains(Keys.FREEZE_APPLIED)) return@edit
            val plan = jsonToMap(pref[Keys.FREEZE_METHODS]).keys
            // An unreadable list is not an empty one: writing the complement of nothing
            // would consume the one-time migration and leave every frozen app unrecorded.
            if (plan.isEmpty()) return@edit
            val lifted = pref[stringSetPreferencesKey("freeze_lifted")] ?: emptySet()
            pref[Keys.FREEZE_APPLIED] = plan - lifted
            wrote = true
        }
        return wrote
    }

    /**
     * One-time: turns the old pins into the permanent flag.
     *
     * The pin used to mean "Unfreeze all must skip this" as well as "there is a shortcut".
     * Bulk lifts honour the permanent flag now, so the users who relied on the old behaviour
     * have to keep it across this upgrade. Pins stay: they are the shortcut's record. The
     * marker is written even when there is nothing to seed, or the first pin added after this
     * build would silently become permanent.
     */
    suspend fun migrateFreezePermanent(): Boolean {
        var wrote = false
        context.dataStore.edit { pref ->
            if (pref[Keys.FREEZE_PERMANENT_MIGRATED] == true) return@edit
            val methods = jsonToMap(pref[Keys.FREEZE_METHODS]).mapNotNull { (key, name) ->
                runCatching { FreezeMethod.valueOf(name) }.getOrNull()?.let { key to it }
            }.toMap()
            pref[Keys.FREEZE_PERMANENT] = FreezePermanent.seed(
                pinned = pref[Keys.FREEZE_PINNED] ?: emptySet(),
                methods = methods,
                existing = pref[Keys.FREEZE_PERMANENT] ?: emptySet(),
            )
            pref[Keys.FREEZE_PERMANENT_MIGRATED] = true
            wrote = true
        }
        return wrote
    }

    suspend fun setFreezeAutoEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_AUTO_ENABLED] = enabled }
    }

    suspend fun setFreezeAutoDelaySeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.FREEZE_AUTO_DELAY_SECONDS] = seconds }
    }

    suspend fun setFreezeUnfreezeOnUnlock(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_UNFREEZE_ON_UNLOCK] = enabled }
    }

    suspend fun setFreezeSystemApps(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_SYSTEM_APPS] = enabled }
    }

    suspend fun setFreezeAutoSkipCharging(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_AUTO_SKIP_CHARGING] = enabled }
    }

    suspend fun setFreezeAutoSkipForeground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_AUTO_SKIP_FOREGROUND] = enabled }
    }

    suspend fun setFreezeAutoSkipNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_AUTO_SKIP_NOTIFICATIONS] = enabled }
    }

    suspend fun setFreezeProtect(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREEZE_PROTECT] = enabled }
    }

    suspend fun setFreezeSourceFilter(filter: FreezeSourceFilter) {
        context.dataStore.edit { it[Keys.FREEZE_SOURCE_FILTER] = filter.name }
    }

    suspend fun setFreezeStateFilter(filter: FreezeStateFilter) {
        context.dataStore.edit { it[Keys.FREEZE_STATE_FILTER] = filter.name }
    }

    suspend fun setFreezeSort(sort: FreezeSort) {
        context.dataStore.edit { it[Keys.FREEZE_SORT] = sort.name }
    }

    suspend fun setFreezeQuery(query: String) {
        context.dataStore.edit {
            if (query.isEmpty()) it.remove(Keys.FREEZE_QUERY) else it[Keys.FREEZE_QUERY] = query
        }
    }

    suspend fun setFavorites(list: List<String>) {
        context.dataStore.edit { it.writeFavorites(list) }
    }

    suspend fun setFavoriteRules(rules: List<FavoriteRule>) {
        context.dataStore.edit { it[Keys.FAVORITE_RULES] = favoriteRulesToJson(rules) }
    }

    suspend fun upsertFavoriteRule(rule: FavoriteRule) {
        context.dataStore.edit { pref ->
            val current = favoriteRulesFromJson(pref[Keys.FAVORITE_RULES])
            val next = if (current.any { it.id == rule.id }) {
                current.map { if (it.id == rule.id) rule else it }
            } else {
                current + rule
            }
            pref[Keys.FAVORITE_RULES] = favoriteRulesToJson(next)
        }
    }

    suspend fun deleteFavoriteRule(id: String) {
        context.dataStore.edit { pref ->
            pref[Keys.FAVORITE_RULES] = favoriteRulesToJson(
                favoriteRulesFromJson(pref[Keys.FAVORITE_RULES]).filterNot { it.id == id }
            )
        }
    }

    suspend fun addFavorite(componentKey: String) {
        context.dataStore.edit { pref ->
            val current = readFavorites(pref)
            if (componentKey !in current) pref.writeFavorites(current + componentKey)
        }
    }

    suspend fun removeFavorite(componentKey: String) {
        context.dataStore.edit { pref ->
            pref.writeFavorites(readFavorites(pref) - componentKey)
        }
    }

    /**
     * Everything stored about one row, dropped in a single write. Only for a row that is gone
     * for good — a shortcut its publisher withdrew, which [AppRepository.unpin] calls once the
     * system itself has unpinned it. Never for a row that might merely be unreachable right
     * now: an app in a locked private space or a paused work profile also drops out of the
     * list, but its name, icon and place are still waiting when the profile comes back, so
     * unticking it in Manage Favorites only removes the favorite ([removeFavorite]), not this.
     *
     * A shortcut that has been unpinned does not come back, so what is kept under its key is
     * only clutter nothing can reach, and it would be restored onto a new phone by the settings
     * backup as well.
     *
     * One transaction rather than seven, so a row cannot end up half forgotten.
     */
    suspend fun forgetEntry(componentKey: String) {
        context.dataStore.edit { pref ->
            val favorites = readFavorites(pref)
            if (componentKey in favorites) pref.writeFavorites(favorites - componentKey)

            val folders = foldersFromJson(pref[Keys.FOLDERS])
            if (folders.any { componentKey in it.apps }) {
                pref[Keys.FOLDERS] = foldersToJson(folders.map { it.copy(apps = it.apps - componentKey) })
            }
            val rules = favoriteRulesFromJson(pref[Keys.FAVORITE_RULES])
            if (rules.any { componentKey in it.tokens }) {
                pref[Keys.FAVORITE_RULES] = favoriteRulesToJson(
                    rules.map { it.copy(tokens = it.tokens - componentKey) }
                        .filter { it.tokens.isNotEmpty() }
                )
            }

            val names = jsonToMap(pref[Keys.NAME_OVERRIDES])
            if (componentKey in names) pref[Keys.NAME_OVERRIDES] = mapToJson(names - componentKey)

            val icons = jsonToMap(pref[Keys.ICON_OVERRIDES])
            if (componentKey in icons) pref[Keys.ICON_OVERRIDES] = mapToJson(icons - componentKey)

            val hidden = pref[Keys.HIDDEN_APPS] ?: emptySet()
            if (componentKey in hidden) pref[Keys.HIDDEN_APPS] = hidden - componentKey

            val counts = jsonToMap(pref[Keys.LAUNCH_COUNTS])
            if (componentKey in counts) pref[Keys.LAUNCH_COUNTS] = mapToJson(counts - componentKey)

            // Per-app sets keyed the same way: an unpinned app must not keep its lock, its
            // tags, or its opt-out of the frequent list behind, or a backup carries them
            // back in for an app that is gone.
            val excluded = pref[Keys.FREQUENT_EXCLUDED] ?: emptySet()
            if (componentKey in excluded) pref[Keys.FREQUENT_EXCLUDED] = excluded - componentKey

            val pinned = pref[Keys.FREQUENT_PINNED] ?: emptySet()
            if (componentKey in pinned) pref[Keys.FREQUENT_PINNED] = pinned - componentKey

            val locked = pref[Keys.LOCKED_APPS] ?: emptySet()
            if (componentKey in locked) pref[Keys.LOCKED_APPS] = locked - componentKey

            runCatching {
                val tags = org.json.JSONObject(pref[Keys.APP_TAGS] ?: "{}")
                if (tags.has(componentKey)) {
                    tags.remove(componentKey)
                    pref[Keys.APP_TAGS] = tags.toString()
                }
            }

            // A quick-launch slot that still points at this key would otherwise swipe to
            // nothing once the row is gone for good. The corner's tap and slide-up keep
            // their own targets, so both are cleared here.
            if (pref[Keys.CORNER_BUTTON_KEY] == componentKey) pref.remove(Keys.CORNER_BUTTON_KEY)
            if (pref[Keys.CORNER_SWIPE_KEY] == componentKey) pref.remove(Keys.CORNER_SWIPE_KEY)
            if (pref[Keys.QUICK_LAUNCH_LEFT] == componentKey) pref.remove(Keys.QUICK_LAUNCH_LEFT)
            if (pref[Keys.QUICK_LAUNCH_RIGHT] == componentKey) pref.remove(Keys.QUICK_LAUNCH_RIGHT)
        }
    }

    /**
     * Moves what is stored under an app's old activity onto the one an update replaced it with,
     * so the favorite, its place in a folder, its name and its icon follow the app. [current] is
     * every app key the launcher can see right now. Where the new key already has a name or icon
     * of its own, that one is kept.
     */
    suspend fun followMovedActivities(current: Collection<String>) {
        context.dataStore.edit { pref ->
            val favorites = readFavorites(pref)
            val foldersRaw = pref[Keys.FOLDERS]
            val foldersOk = jsonArrayOk(foldersRaw)
            val folders = if (foldersOk) foldersFromJson(foldersRaw) else emptyList()
            val namesRaw = pref[Keys.NAME_OVERRIDES]
            val namesOk = jsonObjectOk(namesRaw)
            val names = if (namesOk) jsonToMap(namesRaw) else emptyMap()
            val iconsRaw = pref[Keys.ICON_OVERRIDES]
            val iconsOk = jsonObjectOk(iconsRaw)
            val icons = if (iconsOk) jsonToMap(iconsRaw) else emptyMap()
            val hidden = pref[Keys.HIDDEN_APPS] ?: emptySet()
            val countsRaw = pref[Keys.LAUNCH_COUNTS]
            val countsOk = jsonObjectOk(countsRaw)
            val counts = if (countsOk) jsonToMap(countsRaw) else emptyMap()
            val rulesRaw = pref[Keys.FAVORITE_RULES]
            val rulesOk = jsonArrayOk(rulesRaw)
            val rules = if (rulesOk) favoriteRulesFromJson(rulesRaw) else emptyList()
            val tagsRaw = pref[Keys.APP_TAGS]
            val tagsOk = jsonObjectOk(tagsRaw)
            val tags = if (tagsOk) {
                runCatching { JSONObject(tagsRaw ?: "{}") }.getOrDefault(JSONObject())
            } else {
                JSONObject()
            }
            val frequentExcluded = pref[Keys.FREQUENT_EXCLUDED] ?: emptySet()
            val frequentPinnedStored = pref[Keys.FREQUENT_PINNED] ?: emptySet()
            val limitsRaw = pref[Keys.OPEN_LIMITS]
            val limitsOk = jsonObjectOk(limitsRaw)
            val dailyLimits = if (limitsOk) jsonToMap(limitsRaw) else emptyMap()
            val nicknamesRaw = pref[Keys.SEARCH_NICKNAMES]
            val nicknamesOk = jsonObjectOk(nicknamesRaw)
            val nicknames = if (nicknamesOk) jsonToMap(nicknamesRaw) else emptyMap()
            val sleepRaw = pref[Keys.SLEEP_RULES]
            val sleepOk = jsonArrayOk(sleepRaw)
            val sleepRules = if (sleepOk) sleepRulesFromJson(sleepRaw) else emptyList()
            // A reader-filtered list is only rewritten when nothing was filtered out:
            // foldersFromJson/favoriteRulesFromJson/sleepRulesFromJson drop entries they
            // cannot read, and an unrelated rename must not delete those rows for good.
            fun rawArrayCount(raw: String?, ok: Boolean): Int =
                if (ok && !raw.isNullOrBlank()) {
                    runCatching { JSONArray(raw).length() }.getOrDefault(-1)
                } else {
                    0
                }
            val foldersRawCount = rawArrayCount(foldersRaw, foldersOk)
            val rulesRawCount = rawArrayCount(rulesRaw, rulesOk)
            val sleepRawCount = rawArrayCount(sleepRaw, sleepOk)
            val slots = listOf(
                Keys.CORNER_BUTTON_KEY,
                Keys.CORNER_SWIPE_KEY,
                Keys.QUICK_LAUNCH_LEFT,
                Keys.QUICK_LAUNCH_RIGHT,
                Keys.SWIPE_UP_ACTION,
                Keys.SWIPE_DOWN_ACTION,
            )
            val stored = favorites + folders.flatMap { it.apps } + names.keys + icons.keys + hidden +
                counts.keys + rules.flatMap { it.tokens } + tags.keys().asSequence().toList() + frequentExcluded + frequentPinnedStored +
                dailyLimits.keys + nicknames.keys + sleepRules.flatMap { it.tokens } +
                slots.mapNotNull { pref[it] }
            val moves = EntryKeys.movedActivities(stored.toSet(), current)
            if (moves.isEmpty()) return@edit
            fun moved(key: String) = moves[key] ?: key

            pref.writeFavorites(favorites.map(::moved).distinct())
            fun <V> MutableMap<String, V>.follow() = moves.forEach { (old, new) ->
                remove(old)?.let { if (new !in this) this[new] = it }
            }
            if (foldersOk && foldersRawCount == folders.size) {
                pref[Keys.FOLDERS] = foldersToJson(folders.map {
                    it.copy(apps = it.apps.map(::moved).distinct())
                })
            }
            if (namesOk) pref[Keys.NAME_OVERRIDES] = mapToJson(names.toMutableMap().apply { follow() })
            if (iconsOk) pref[Keys.ICON_OVERRIDES] = mapToJson(icons.toMutableMap().apply { follow() })
            pref[Keys.HIDDEN_APPS] = hidden.map(::moved).toSet()
            if (countsOk) pref[Keys.LAUNCH_COUNTS] = mapToJson(counts.toMutableMap().apply { follow() })
            if (rulesOk && rulesRawCount == rules.size) {
                pref[Keys.FAVORITE_RULES] = favoriteRulesToJson(
                    rules.map { it.copy(tokens = it.tokens.map(::moved).toSet()) },
                )
            }
            if (tagsOk) {
                // Entries already at their final key keep their value; a moved entry only
                // fills a gap, in line with the keep-new rule the maps above follow.
                val movedTags = JSONObject()
                val tagKeys = tags.keys().asSequence().toList()
                tagKeys.filter { moved(it) == it }.forEach { movedTags.put(it, tags.opt(it)) }
                tagKeys.filter { moved(it) != it }.forEach { key ->
                    val target = moved(key)
                    if (!movedTags.has(target)) movedTags.put(target, tags.opt(key))
                }
                pref[Keys.APP_TAGS] = movedTags.toString()
            }
            pref[Keys.FREQUENT_EXCLUDED] = frequentExcluded.map(::moved).toSet()
            pref[Keys.FREQUENT_PINNED] = frequentPinnedStored.map(::moved).toSet()
            if (limitsOk) pref[Keys.OPEN_LIMITS] = mapToJson(dailyLimits.toMutableMap().apply { follow() })
            if (nicknamesOk) {
                pref[Keys.SEARCH_NICKNAMES] = mapToJson(nicknames.toMutableMap().apply { follow() })
            }
            if (sleepOk && sleepRawCount == sleepRules.size) {
                pref[Keys.SLEEP_RULES] = sleepRulesToJson(
                    sleepRules.map { it.copy(tokens = it.tokens.map(::moved).toSet()) },
                )
            }
            slots.forEach { slot -> pref[slot]?.let { pref[slot] = moved(it) } }
        }
    }

    /** Changes one folder in place, leaving the rest of the list as it was. */
    private suspend fun updateFolder(folderId: String, change: (Folder) -> Folder) {
        context.dataStore.edit { pref ->
            val updated = foldersFromJson(pref[Keys.FOLDERS])
                .map { if (it.id == folderId) change(it) else it }
            pref[Keys.FOLDERS] = foldersToJson(updated)
        }
    }

    suspend fun addFolderWidget(folderId: String, widgetId: Int) = updateFolder(folderId) {
        it.copy(widgets = it.widgets + FolderWidget(widgetId, FOLDER_WIDGET_DEFAULT_HEIGHT_DP))
    }

    suspend fun removeFolderWidget(folderId: String, widgetId: Int) = updateFolder(folderId) {
        it.copy(widgets = it.widgets.filterNot { w -> w.id == widgetId })
    }

    suspend fun setFolderWidgetHeight(folderId: String, widgetId: Int, heightDp: Int) = updateFolder(folderId) {
        it.copy(widgets = it.widgets.map { w -> if (w.id == widgetId) w.copy(heightDp = heightDp) else w })
    }

    suspend fun setFolderNowPlaying(folderId: String, on: Boolean) = updateFolder(folderId) {
        it.copy(nowPlaying = on)
    }

    suspend fun upsertFolder(folder: Folder) {
        context.dataStore.edit { pref ->
            val existing = foldersFromJson(pref[Keys.FOLDERS])
            val updated = if (existing.any { it.id == folder.id }) {
                existing.map { if (it.id == folder.id) folder else it }
            } else {
                existing + folder
            }
            pref[Keys.FOLDERS] = foldersToJson(updated)
        }
    }

    /** Removes the folder and its row; the apps themselves are untouched. */
    suspend fun deleteFolder(id: String) {
        context.dataStore.edit { pref ->
            pref[Keys.FOLDERS] = foldersToJson(foldersFromJson(pref[Keys.FOLDERS]).filterNot { it.id == id })
            pref.writeFavorites(readFavorites(pref).filterNot { it == folderToken(id) })
        }
    }

    suspend fun setFolderIcon(id: String, icon: String?) {
        context.dataStore.edit { pref ->
            val updated = foldersFromJson(pref[Keys.FOLDERS])
                .map { if (it.id == id) it.copy(icon = icon) else it }
            pref[Keys.FOLDERS] = foldersToJson(updated)
        }
    }

    suspend fun setFolderApps(id: String, apps: List<String>) {
        context.dataStore.edit { pref ->
            val updated = foldersFromJson(pref[Keys.FOLDERS])
                .map { if (it.id == id) it.copy(apps = apps) else it }
            pref[Keys.FOLDERS] = foldersToJson(updated)
        }
    }

    /**
     * Puts [componentKey] in the folder. An app that was a top-level favorite moves into it
     * rather than being duplicated in both places.
     */
    suspend fun addAppToFolder(folderId: String, componentKey: String) {
        context.dataStore.edit { pref ->
            val updated = foldersFromJson(pref[Keys.FOLDERS]).map { folder ->
                if (folder.id == folderId && componentKey !in folder.apps) {
                    folder.copy(apps = folder.apps + componentKey)
                } else {
                    folder
                }
            }
            pref[Keys.FOLDERS] = foldersToJson(updated)
            pref.writeFavorites(readFavorites(pref).filterNot { it == componentKey })
        }
    }

    suspend fun removeAppFromFolder(folderId: String, componentKey: String) {
        context.dataStore.edit { pref ->
            val updated = foldersFromJson(pref[Keys.FOLDERS]).map { folder ->
                if (folder.id == folderId) folder.copy(apps = folder.apps - componentKey) else folder
            }
            pref[Keys.FOLDERS] = foldersToJson(updated)
        }
    }

    suspend fun setNameOverride(componentKey: String, name: String?) {
        context.dataStore.edit { pref ->
            val map = jsonToMap(pref[Keys.NAME_OVERRIDES]).toMutableMap()
            if (name.isNullOrBlank()) map.remove(componentKey) else map[componentKey] = name
            pref[Keys.NAME_OVERRIDES] = mapToJson(map)
        }
    }

    /**
     * Other names search finds this app by, besides the one it shows (#206). Removing the
     * nickname leaves the display name as the only way in, which is where the app starts.
     */
    suspend fun setSearchNickname(componentKey: String, nickname: String?) {
        context.dataStore.edit { pref ->
            val map = jsonToMap(pref[Keys.SEARCH_NICKNAMES]).toMutableMap()
            if (nickname.isNullOrBlank()) map.remove(componentKey) else map[componentKey] = nickname.trim()
            pref[Keys.SEARCH_NICKNAMES] = mapToJson(map)
        }
    }

    suspend fun setIconOverride(componentKey: String, uri: String?) {
        context.dataStore.edit { pref ->
            val map = jsonToMap(pref[Keys.ICON_OVERRIDES]).toMutableMap()
            if (uri.isNullOrBlank()) map.remove(componentKey) else map[componentKey] = uri
            pref[Keys.ICON_OVERRIDES] = mapToJson(map)
        }
    }

    suspend fun setIconSizeDp(v: Int) {
        context.dataStore.edit { it[Keys.ICON_SIZE_DP] = v }
    }

    suspend fun setLabelSizeSp(v: Int) {
        context.dataStore.edit { it[Keys.LABEL_SIZE_SP] = v }
    }

    suspend fun setSidePaddingDp(v: Int) {
        context.dataStore.edit { it[Keys.SIDE_PADDING_DP] = v }
    }

    suspend fun setItemSpacingDp(v: Int) {
        context.dataStore.edit { it[Keys.ITEM_SPACING_DP] = v }
    }

    suspend fun setNowPlayingHeightDp(v: Int) {
        context.dataStore.edit { it[Keys.NOW_PLAYING_HEIGHT_DP] = v }
    }

    suspend fun setHomePadding(slot: PaddingSlot, v: Int) {
        val key = when (slot) {
            PaddingSlot.NOW_PLAYING_TOP -> Keys.NOW_PLAYING_PAD_TOP
            PaddingSlot.NOW_PLAYING_BOTTOM -> Keys.NOW_PLAYING_PAD_BOTTOM
            PaddingSlot.WIDGET_TOP -> Keys.WIDGET_PAD_TOP
            PaddingSlot.WIDGET_BOTTOM -> Keys.WIDGET_PAD_BOTTOM
            PaddingSlot.FAVORITES_TOP -> Keys.FAVORITES_PAD_TOP
            PaddingSlot.FAVORITES_BOTTOM -> Keys.FAVORITES_PAD_BOTTOM
        }
        context.dataStore.edit { it[key] = v }
    }

    suspend fun setFontFile(path: String?) {
        context.dataStore.edit { pref ->
            if (path == null) pref.remove(Keys.FONT_FILE) else pref[Keys.FONT_FILE] = path
        }
    }

    suspend fun setShortcutSwipe(v: ShortcutSwipe) {
        context.dataStore.edit {
            it[Keys.SHORTCUT_SWIPE] = v.name
            // Mirrored, so a downgrade to the version that only had a switch reads it right.
            it[Keys.SWIPE_FOR_SHORTCUTS] = v != ShortcutSwipe.OFF
        }
    }

    suspend fun setAllowRotation(v: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_ROTATION] = v }
    }

    suspend fun setDimColor(argb: Int) {
        context.dataStore.edit { it[Keys.DIM_COLOR] = argb }
    }

    suspend fun setTextColorCustom(argb: Int) {
        context.dataStore.edit { it[Keys.TEXT_COLOR_CUSTOM] = argb }
    }

    suspend fun setThemedIcons(v: Boolean) {
        context.dataStore.edit { it[Keys.THEMED_ICONS] = v }
    }

    suspend fun setIconShape(v: IconShape) {
        context.dataStore.edit { it[Keys.ICON_SHAPE] = v.name }
    }

    suspend fun setFont(f: AppFont) {
        context.dataStore.edit { it[Keys.FONT] = f.name }
    }

    suspend fun setColorSchemeChoice(c: ColorSchemeChoice) {
        context.dataStore.edit { it[Keys.COLOR_SCHEME] = c.name }
    }

    suspend fun setHideStatusBarAppList(v: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_STATUS_BAR_APPLIST] = v }
    }

    suspend fun setHideNavBar(v: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_NAV_BAR] = v }
    }

    suspend fun setHideStatusBar(v: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_STATUS_BAR] = v }
    }

    suspend fun setDimWallpaperAlpha(v: Float) {
        context.dataStore.edit { it[Keys.DIM_WALLPAPER_ALPHA] = v }
    }

    suspend fun setWallpaperBlurDp(v: Int) {
        context.dataStore.edit { it[Keys.WALLPAPER_BLUR_DP] = v.coerceIn(0, 80) }
    }

    suspend fun setDimHomeAlpha(v: Float) {
        context.dataStore.edit { it[Keys.DIM_HOME_ALPHA] = v }
    }

    suspend fun setShowFavoriteLabels(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FAVORITE_LABELS] = v }
    }

    suspend fun setTextColorMode(v: TextColorMode) {
        context.dataStore.edit { it[Keys.TEXT_COLOR_MODE] = v.name }
    }

    suspend fun setDoubleTapToLock(v: Boolean) {
        context.dataStore.edit { it[Keys.DOUBLE_TAP_TO_LOCK] = v }
    }

    suspend fun setHapticFeedback(v: HapticFeedback) {
        context.dataStore.edit {
            it[Keys.HAPTIC_FEEDBACK] = v.name
            // The old switch follows, so a downgrade back reads the same answer.
            it[Keys.HAPTICS_ENABLED] = v != HapticFeedback.OFF
        }
    }

    suspend fun setShowAlphabet(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ALPHABET] = v }
    }

    suspend fun setScrubReach(v: Float) {
        context.dataStore.edit { it[Keys.SCRUB_REACH] = v.coerceIn(MIN_SCRUB_REACH, MAX_SCRUB_REACH) }
    }

    suspend fun setTwoColumn(which: TwoColumnSlot, v: Boolean) {
        context.dataStore.edit {
            it[when (which) {
                TwoColumnSlot.HOME_PORTRAIT -> Keys.HOME_TWO_COLUMN_PORTRAIT
                TwoColumnSlot.HOME_LANDSCAPE -> Keys.HOME_TWO_COLUMN_LANDSCAPE
                TwoColumnSlot.LIST_PORTRAIT -> Keys.LIST_TWO_COLUMN_PORTRAIT
                TwoColumnSlot.LIST_LANDSCAPE -> Keys.LIST_TWO_COLUMN_LANDSCAPE
            }] = v
        }
    }

    suspend fun setTwoColumnLabels(v: TwoColumnLabels) {
        context.dataStore.edit { it[Keys.TWO_COLUMN_LABELS] = v.name }
    }

    suspend fun setAlignRight(v: Boolean) {
        context.dataStore.edit { it[Keys.ALIGN_RIGHT] = v }
    }

    suspend fun setAzStripSide(v: AzStripSide) {
        context.dataStore.edit { it[Keys.AZ_STRIP_SIDE] = v.name }
    }

    suspend fun setAzStripVisibility(v: AzStripVisibility) {
        context.dataStore.edit {
            it[Keys.AZ_STRIP_VISIBILITY] = v.name
            // Kept in step so an older build reads something sensible if one is installed.
            it[Keys.ALWAYS_SHOW_AZ] = v == AzStripVisibility.ALWAYS
        }
    }

    suspend fun setEdgeSide(v: EdgeSide) {
        context.dataStore.edit { it[Keys.EDGE_SIDE] = v.name }
    }

    suspend fun setScrubStyle(v: ScrubStyle) {
        context.dataStore.edit { it[Keys.SCRUB_STYLE] = v.name }
    }

    suspend fun setScrubBubbleShape(v: ScrubBubbleShape) {
        context.dataStore.edit { it[Keys.SCRUB_BUBBLE_SHAPE] = v.name }
    }

    suspend fun setRippleParams(v: RippleParams) {
        context.dataStore.edit {
            it[Keys.RIPPLE_SPEED] = v.speed
            it[Keys.RIPPLE_DAMPING] = v.damping
            it[Keys.RIPPLE_STIFFNESS] = v.stiffness
        }
    }

    suspend fun setIconPackPackage(pkg: String?) {
        context.dataStore.edit { pref ->
            if (pkg.isNullOrBlank()) pref.remove(Keys.ICON_PACK_PACKAGE) else pref[Keys.ICON_PACK_PACKAGE] = pkg
        }
    }

    suspend fun setWidgetId(id: Int) {
        context.dataStore.edit { it[Keys.WIDGET_ID] = id }
    }

    suspend fun setNowPlayingEnabled(v: Boolean) {
        context.dataStore.edit { it[Keys.NOW_PLAYING_ENABLED] = v }
    }

    suspend fun setWidgetPosition(v: Int) {
        context.dataStore.edit { it[Keys.WIDGET_POSITION] = v }
    }

    suspend fun setWidgetHeightDp(v: Int) {
        context.dataStore.edit { it[Keys.WIDGET_HEIGHT_DP] = v }
    }

    suspend fun setWidgetsStacked(v: Boolean) {
        context.dataStore.edit { it[Keys.WIDGETS_STACKED] = v }
    }

    suspend fun setWidgetHeightAuto(v: Boolean) {
        context.dataStore.edit { it[Keys.WIDGET_HEIGHT_AUTO] = v }
    }

    /**
     * Whether the widget height was ever set by hand. Absent means it follows the
     * installed widgets (see the auto height in the nav host); clearing it hands the
     * decision back.
     */
    val hasCustomWidgetHeight: Flow<Boolean> =
        data.map { it.contains(Keys.WIDGET_HEIGHT_DP) }.distinctUntilChanged()

    suspend fun clearWidgetHeightDp() {
        context.dataStore.edit { it.remove(Keys.WIDGET_HEIGHT_DP) }
    }

    suspend fun addWidgetId(id: Int) {
        context.dataStore.edit { pref ->
            val current = readWidgetIds(pref)
            if (id !in current) pref.writeWidgetIds(current + id)
        }
    }

    suspend fun swapWidgetIds(a: Int, b: Int) {
        context.dataStore.edit { pref ->
            val ids = readWidgetIds(pref).toMutableList()
            val i = ids.indexOf(a)
            val j = ids.indexOf(b)
            if (i < 0 || j < 0) return@edit
            ids[i] = b
            ids[j] = a
            pref.writeWidgetIds(ids)
        }
    }

    suspend fun setHomeLayout(raw: String, widgetPosition: Int) {
        context.dataStore.edit {
            it[Keys.HOME_LAYOUT] = raw
            it[Keys.WIDGET_POSITION] = widgetPosition
        }
    }

    suspend fun setWidgetLone(id: Int, lone: Boolean) {
        context.dataStore.edit { pref ->
            val layout = HomeLayout.parse(pref[Keys.HOME_LAYOUT], pref[Keys.WIDGET_POSITION] ?: 0, hasWidget = true)
            pref[Keys.HOME_LAYOUT] = HomeLayout.encode(
                if (lone) HomeLayout.detach(layout, id) else HomeLayout.attach(layout, id),
            )
        }
    }

    suspend fun setLoneWidgetHeight(id: Int, heightDp: Int) {
        context.dataStore.edit { pref ->
            val map = jsonToMap(pref[Keys.LONE_WIDGET_HEIGHTS]).toMutableMap()
            map[id.toString()] = heightDp.toString()
            pref[Keys.LONE_WIDGET_HEIGHTS] = mapToJson(map)
        }
    }

    suspend fun setAzClearOfWidgets(v: Boolean) {
        context.dataStore.edit { it[Keys.AZ_CLEAR_OF_WIDGETS] = v }
    }

    /**
     * Which package provides each widget id, so a dead one can be told apart.
     *
     * A null provider info means two different things: the package is gone (uninstall — the
     * id should go) or it is still installed but frozen or suspended (temporary — the id must
     * stay, or unfreezing finds the widget deleted). The info itself names no package when it
     * is null, so the mapping is written at bind time, when the provider is known.
     */
    val widgetProviders: Flow<Map<Int, String>> = data.map { pref ->
        val raw = pref[Keys.WIDGET_PROVIDERS] ?: return@map emptyMap()
        runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    k.toIntOrNull()?.let { id ->
                        obj.optString(k).takeIf { it.isNotEmpty() }?.let { put(id, it) }
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }.distinctUntilChanged()

    suspend fun setWidgetProvider(id: Int, packageName: String) {
        context.dataStore.edit { pref ->
            // Unreadable table: writing this one entry would drop every other widget's
            // provider and leave its page pointing at nothing.
            val text = mergeStoredObject(pref[Keys.WIDGET_PROVIDERS], id.toString(), packageName)
                ?: return@edit
            pref[Keys.WIDGET_PROVIDERS] = text
        }
    }

    /**
     * Keeps only the widget ids [keep] accepts, for the ids whose provider has gone.
     *
     * A widget whose app was uninstalled leaves a dead page that says so and has to be
     * removed by hand; an id restored from a backup onto a device that never had that widget
     * is the same page on first sight. Both are answered here.
     */
    suspend fun keepWidgetIds(keep: (Int) -> Boolean, onRemoved: (List<Int>) -> Unit = {}): List<Int> {
        var removed: List<Int> = emptyList()
        context.dataStore.edit { pref ->
            val current = readWidgetIds(pref)
            val kept = current.filter(keep)
            val keptSet = kept.toSet()
            removed = current.filterNot { it in keptSet }
            if (kept.size != current.size) {
                pref.writeWidgetIds(kept)
                onRemoved(removed)
                // The provider map would otherwise keep rows for widgets that no longer
                // exist, like removeWidgetId already avoids doing one at a time.
                runCatching {
                    val obj = JSONObject(pref[Keys.WIDGET_PROVIDERS] ?: "{}")
                    val keptStrings = kept.map { it.toString() }.toSet()
                    obj.keys().forEach { id -> if (id !in keptStrings) obj.remove(id) }
                    pref[Keys.WIDGET_PROVIDERS] = obj.toString()
                }
            }
        }
        return removed
    }

    suspend fun removeWidgetId(id: Int) {
        context.dataStore.edit { pref ->
            pref.writeWidgetIds(readWidgetIds(pref) - id)
            pref[Keys.HOME_LAYOUT]?.let { raw ->
                val layout = HomeLayout.parse(raw, pref[Keys.WIDGET_POSITION] ?: 0, hasWidget = true)
                pref[Keys.HOME_LAYOUT] = HomeLayout.encode(HomeLayout.attach(layout, id))
            }
            runCatching {
                val obj = JSONObject(pref[Keys.WIDGET_PROVIDERS] ?: "{}")
                obj.remove(id.toString())
                pref[Keys.WIDGET_PROVIDERS] = obj.toString()
            }
        }
    }

    suspend fun setWidgetSidePaddingDp(v: Int) {
        context.dataStore.edit { it[Keys.WIDGET_SIDE_PADDING_DP] = v }
    }

    suspend fun setWidgetOffsetXDp(v: Int) {
        context.dataStore.edit { it[Keys.WIDGET_OFFSET_X_DP] = v.coerceIn(-200, 200) }
    }

    /**
     * Stores what swiping up does. The app list keeps using the old switch so a build that
     * only knows that switch still reads the same answer; "nothing" and an app are new keys.
     */
    suspend fun setSwipeUpAction(key: String?) {
        context.dataStore.edit { pref ->
            pref[Keys.SWIPE_UP_OPENS_LIST] = key == EntryKeys.APP_LIST
            if (key == null || key == EntryKeys.APP_LIST) pref.remove(Keys.SWIPE_UP_ACTION)
            else pref[Keys.SWIPE_UP_ACTION] = key
        }
    }

    /** [EntryKeys.NOTHING] is the stored word for a swipe that does nothing. */
    suspend fun setSwipeDownAction(key: String?) {
        context.dataStore.edit { pref ->
            when (key) {
                EntryKeys.NOTIFICATIONS -> pref.remove(Keys.SWIPE_DOWN_ACTION)
                null -> pref[Keys.SWIPE_DOWN_ACTION] = EntryKeys.NOTHING
                else -> pref[Keys.SWIPE_DOWN_ACTION] = key
            }
        }
    }

    suspend fun setAppListSearchEnabled(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_SEARCH_ENABLED] = v }
    }

    suspend fun setAppListSearchBottom(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_SEARCH_BOTTOM] = v }
    }

    suspend fun setAppListSearchHidden(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_SEARCH_HIDDEN] = v }
    }

    suspend fun setSortByUsage(v: Boolean) {
        context.dataStore.edit { it[Keys.SORT_BY_USAGE] = v }
    }

    /**
     * Counted for every launch, not just while the usage sort is on, so turning the sort on
     * later has a history to order by rather than starting from nothing.
     */
    suspend fun incrementLaunchCount(componentKey: String) {
        context.dataStore.edit { pref ->
            val map = jsonToMap(pref[Keys.LAUNCH_COUNTS]).toMutableMap()
            map[componentKey] = ((map[componentKey]?.toIntOrNull() ?: 0) + 1).toString()
            pref[Keys.LAUNCH_COUNTS] = mapToJson(map)
            // The same write, so a daily limit never sees a launch the total count missed.
            val today = localDay()
            val daily = if (pref[Keys.DAILY_OPENS_DAY] == today) {
                jsonToMap(pref[Keys.DAILY_OPENS]).toMutableMap()
            } else {
                pref[Keys.DAILY_OPENS_DAY] = today
                mutableMapOf()
            }
            // Daily limits are keyed by app, not by whichever activity happened to open.
            // Both readers — the limit and the favorites rule — ask with the package key.
            val appKey = EntryKeys.appPackage(componentKey)
                ?.let { EntryKeys.app(it.first, it.second) }
                ?: componentKey
            daily[appKey] = ((daily[appKey]?.toIntOrNull() ?: 0) + 1).toString()
            pref[Keys.DAILY_OPENS] = mapToJson(daily)
            // When it was last opened, for the unused filter. The same write again: a
            // timestamp that lags its count would report an app as unused right after a tap.
            val launches = jsonToMap(pref[Keys.LAST_LAUNCH]).toMutableMap()
            launches[appKey] = System.currentTimeMillis().toString()
            if (launches.size > MAX_LAST_LAUNCH_KEYS) {
                val keep = launches.entries
                    .sortedByDescending { it.value.toLongOrNull() ?: 0L }
                    .take(MAX_LAST_LAUNCH_KEYS)
                launches.clear()
                keep.forEach { launches[it.key] = it.value }
            }
            pref[Keys.LAST_LAUNCH] = mapToJson(launches)
        }
    }

    suspend fun sleepRulesNow(): List<SleepRule> = sleepRules.first()

    suspend fun openLimitsNow(): Map<String, Int> = openLimits.first()

    suspend fun dailyOpensNow(): DailyOpens = dailyOpens.first()

    suspend fun limitFrozenNow(): LimitFrozen = limitFrozen.first()

    suspend fun freezeRunNow(): FreezeRunLog? = freezeRun.first()

    suspend fun setFreezeRun(log: FreezeRunLog) {
        context.dataStore.edit { it[Keys.FREEZE_RUN_LOG] = FreezeRunLog.toJson(log) }
    }

    /** The log describes one run; once undone it would only invite a second undo. */
    suspend fun clearFreezeRun() {
        context.dataStore.edit { it.remove(Keys.FREEZE_RUN_LOG) }
    }

    suspend fun setSleepRules(rules: List<SleepRule>) {
        context.dataStore.edit { it[Keys.SLEEP_RULES] = sleepRulesToJson(rules) }
    }

    /** Zero removes the limit instead of storing "never open". */
    suspend fun setOpenLimit(componentKey: String, limit: Int) {
        val clean = sanitizeOpenLimit(limit)
        context.dataStore.edit { pref ->
            val limits = jsonToMap(pref[Keys.OPEN_LIMITS]).toMutableMap()
            if (clean == 0) limits.remove(componentKey) else limits[componentKey] = clean.toString()
            if (limits.isEmpty()) pref.remove(Keys.OPEN_LIMITS) else pref[Keys.OPEN_LIMITS] = mapToJson(limits)
        }
    }

    suspend fun setLimitFrozen(day: String, keys: Set<String>) {
        context.dataStore.edit { pref ->
            if (keys.isEmpty()) {
                pref.remove(Keys.LIMIT_FROZEN)
                pref.remove(Keys.LIMIT_FROZEN_DAY)
            } else {
                pref[Keys.LIMIT_FROZEN_DAY] = day
                pref[Keys.LIMIT_FROZEN] = keysToJson(keys)
            }
        }
    }

    suspend fun clearLimitFrozen() = setLimitFrozen(localDay(), emptySet())

    suspend fun handoverNow(): HandoverState = handover.first()

    suspend fun setHandover(state: HandoverState) {
        context.dataStore.edit { pref ->
            if (!state.active && state.frozenBefore.isEmpty() && state.lockedBefore.isEmpty()) {
                pref.remove(Keys.HANDOVER)
            } else {
                pref[Keys.HANDOVER] = HandoverState.toJson(state)
            }
        }
    }

    suspend fun setHandoverLocked(keys: Set<String>) {
        context.dataStore.edit { pref ->
            if (keys.isEmpty()) pref.remove(Keys.HANDOVER_LOCKED) else pref[Keys.HANDOVER_LOCKED] = keys
        }
    }

    suspend fun focusNow(): FocusSession = focus.first()

    suspend fun setFocus(session: FocusSession) {
        context.dataStore.edit { pref ->
            if (!session.active || session.packageName.isBlank()) {
                pref.remove(Keys.FOCUS)
            } else {
                pref[Keys.FOCUS] = focusSessionToJson(session)
            }
        }
    }

    suspend fun setEdgeZoneWidthDp(v: Int) {
        context.dataStore.edit { it[Keys.EDGE_ZONE_WIDTH_DP] = v }
    }

    suspend fun setQuickLaunch(slot: QuickLaunchSlot, componentKey: String?) {
        val key = when (slot) {
            QuickLaunchSlot.LEFT -> Keys.QUICK_LAUNCH_LEFT
            QuickLaunchSlot.RIGHT -> Keys.QUICK_LAUNCH_RIGHT
        }
        context.dataStore.edit { pref ->
            if (componentKey.isNullOrBlank()) pref.remove(key) else pref[key] = componentKey
        }
    }

    suspend fun setQuickLaunchAction(slot: QuickLaunchSlot, action: CornerAction) {
        context.dataStore.edit { pref ->
            pref[when (slot) {
                QuickLaunchSlot.LEFT -> Keys.QUICK_LAUNCH_LEFT_ACTION
                QuickLaunchSlot.RIGHT -> Keys.QUICK_LAUNCH_RIGHT_ACTION
            }] = action.name
        }
    }

    suspend fun setShowAppIcons(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_APP_ICONS] = v }
    }

    suspend fun setShowFavoriteIcons(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_FAVORITE_ICONS] = v }
    }

    suspend fun setFavoritesSource(v: FavoritesSource) {
        context.dataStore.edit { it[Keys.FAVORITES_SOURCE] = v.name }
    }

    suspend fun setFrequentCount(v: Int) {
        context.dataStore.edit { it[Keys.FREQUENT_COUNT] = v.coerceIn(FREQUENT_RANGE) }
    }

    suspend fun setShowListHeaders(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_LIST_HEADERS] = v }
    }

    suspend fun setNotificationBadges(v: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_BADGES] = v }
    }

    suspend fun setNotificationColor(v: Int) {
        context.dataStore.edit {
            if (v == 0) it.remove(Keys.NOTIFICATION_COLOR) else it[Keys.NOTIFICATION_COLOR] = v
        }
    }

    suspend fun setNotificationTextSp(v: Int) {
        context.dataStore.edit { it[Keys.NOTIFICATION_TEXT_SP] = v.coerceIn(NOTIFICATION_TEXT_SP_RANGE) }
    }

    suspend fun setNotificationPreview(v: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_PREVIEW] = v }
    }

    suspend fun setNotificationPanel(v: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATION_PANEL] = v }
    }

    suspend fun setFrozenLook(v: FrozenLook) {
        context.dataStore.edit {
            it[Keys.FROZEN_LOOK] = v.name
            // The three-way choice replaces the old switch; drop its key so there is one
            // source, and a later downgrade still lands on a sane value.
            it.remove(Keys.DIM_PAUSED_APPS)
        }
    }

    suspend fun setScreenshotMode(v: Boolean) {
        context.dataStore.edit { pref ->
            pref[Keys.SCREENSHOT_MODE] = v
            // Leaving developer mode must not leave the launcher looking like another phone.
            if (!v) pref[Keys.DEV_SCALE_PERCENT] = 100
        }
    }

    suspend fun setAlwaysDark(v: Boolean) {
        context.dataStore.edit { it[Keys.ALWAYS_DARK] = v }
    }

    suspend fun setAutoDark(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DARK] = v }
    }

    suspend fun setNightStartHour(v: Int) {
        context.dataStore.edit { it[Keys.NIGHT_START_HOUR] = v.coerceIn(0, 23) }
    }

    suspend fun setNightEndHour(v: Int) {
        context.dataStore.edit { it[Keys.NIGHT_END_HOUR] = v.coerceIn(0, 23) }
    }

    suspend fun setPinchToResize(v: Boolean) {
        context.dataStore.edit { it[Keys.PINCH_TO_RESIZE] = v }
    }

    suspend fun setReduceMotion(v: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = v }
    }

    suspend fun setAutoFrequentTag(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_FREQUENT_TAG] = v }
    }

    /** Remembers a word the auto-tagger added, so later languages' words stay reserved too. */
    suspend fun recordAutoFrequentWord(word: String) {
        val clean = word.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { pref ->
            pref[Keys.AUTO_FREQUENT_WORDS] = (pref[Keys.AUTO_FREQUENT_WORDS] ?: emptySet()) + clean
        }
    }

    suspend fun setAppLocked(key: String, locked: Boolean) {
        context.dataStore.edit { pref ->
            val current = pref[Keys.LOCKED_APPS] ?: emptySet()
            pref[Keys.LOCKED_APPS] = EntryKeys.withAppLocked(current, key, locked)
        }
    }

    /** Restores many lock keys in one edit; a reinstall must not pay one edit per app. */
    suspend fun addAppLocks(keys: Collection<String>) {
        if (keys.isEmpty()) return
        context.dataStore.edit { pref ->
            var current = pref[Keys.LOCKED_APPS] ?: emptySet()
            keys.forEach { current = EntryKeys.withAppLocked(current, it, true) }
            pref[Keys.LOCKED_APPS] = current
        }
    }

    suspend fun setAppLockTimeout(seconds: Int) {
        context.dataStore.edit { it[Keys.APP_LOCK_TIMEOUT] = seconds.coerceAtLeast(0) }
    }

    suspend fun setAppLockScreenOff(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_SCREEN_OFF] = enabled }
    }

    suspend fun setAppTags(key: String, tags: Set<String>) {
        context.dataStore.edit { pref ->
            val clean = tags.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            // Same rule as the widget table: a corrupt map is left alone, not replaced.
            val text = updateStoredObject(pref[Keys.APP_TAGS]) { obj ->
                if (clean.isEmpty()) obj.remove(key) else obj.put(key, JSONArray(clean.toList()))
            } ?: return@edit
            pref[Keys.APP_TAGS] = text
        }
    }

    /** Writes the whole tag map at once: N apps retagged cost one edit, not N. */
    suspend fun setAllAppTags(tags: Map<String, Set<String>>) {
        context.dataStore.edit { pref ->
            val obj = org.json.JSONObject()
            tags.forEach { (key, set) ->
                val clean = set.map { it.trim() }.filter { it.isNotEmpty() }
                if (clean.isNotEmpty()) obj.put(key, org.json.JSONArray(clean))
            }
            pref[Keys.APP_TAGS] = obj.toString()
        }
    }

    suspend fun setSectionTopPercent(v: Int) {
        context.dataStore.edit { it[Keys.SECTION_TOP_PERCENT] = v.coerceIn(SECTION_TOP_RANGE) }
    }

    suspend fun setCornerButton(componentKey: String?) {
        context.dataStore.edit { pref ->
            if (componentKey.isNullOrBlank()) pref.remove(Keys.CORNER_BUTTON_KEY)
            else pref[Keys.CORNER_BUTTON_KEY] = componentKey
        }
    }

    /** The slide-up's own target: the tap keeps the button key above, never shared. */
    val cornerSwipeKey: Flow<String?> = data.map { it[Keys.CORNER_SWIPE_KEY] }.distinctUntilChanged()

    suspend fun setCornerSwipeKey(componentKey: String?) {
        context.dataStore.edit { pref ->
            if (componentKey.isNullOrBlank()) pref.remove(Keys.CORNER_SWIPE_KEY)
            else pref[Keys.CORNER_SWIPE_KEY] = componentKey
        }
    }

    /**
     * Where the home button sits, as fractions of its middle over the viewport — [Pair.x]
     * across, [Pair.y] down, each 0..1. Portrait and landscape are stored apart and never
     * share. Null until the user drags it there; until then the default (bottom right,
     * clear of the strip) is computed, not stored.
     *
     * Plain floats, so a backup carries them like any other number — and clamps them on
     * the way back in, so a hand-edited file cannot park the button off screen for good.
     */
    val cornerPosPortrait: Flow<Pair<Float, Float>?> = data.map { pref ->
        cornerPair(pref, Keys.CORNER_X_PORTRAIT, Keys.CORNER_Y_PORTRAIT)
    }.distinctUntilChanged()

    val cornerPosLandscape: Flow<Pair<Float, Float>?> = data.map { pref ->
        cornerPair(pref, Keys.CORNER_X_LANDSCAPE, Keys.CORNER_Y_LANDSCAPE)
    }.distinctUntilChanged()

    private fun cornerPair(
        pref: Preferences,
        xKey: Preferences.Key<Float>,
        yKey: Preferences.Key<Float>,
    ): Pair<Float, Float>? {
        val x = pref[xKey] ?: return null
        val y = pref[yKey] ?: return null
        if (!x.isFinite() || !y.isFinite()) return null
        return x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f)
    }

    suspend fun setCornerPos(portrait: Boolean, x: Float, y: Float) {
        context.dataStore.edit { pref ->
            if (portrait) {
                pref[Keys.CORNER_X_PORTRAIT] = x.coerceIn(0f, 1f)
                pref[Keys.CORNER_Y_PORTRAIT] = y.coerceIn(0f, 1f)
            } else {
                pref[Keys.CORNER_X_LANDSCAPE] = x.coerceIn(0f, 1f)
                pref[Keys.CORNER_Y_LANDSCAPE] = y.coerceIn(0f, 1f)
            }
        }
    }

    /** A stored enum by name, with a default for anything unrecognised. */
    private inline fun <reified T : Enum<T>> readEnum(
        key: Preferences.Key<String>,
        default: T,
    ): Flow<T> = data.map { pref ->
        pref[key]?.let { stored -> runCatching { enumValueOf<T>(stored) }.getOrNull() } ?: default
    }.distinctUntilChanged()

    private fun readCornerAction(key: Preferences.Key<String>, default: CornerAction): Flow<CornerAction> =        data.map { pref ->
            pref[key]?.let { stored ->
                // The combined option was split in two: an old binding opens whatever it
                // points at, which is what opening an app does.
                if (stored == "APP_OR_SHORTCUT") CornerAction.OPEN_APP
                else runCatching { CornerAction.valueOf(stored) }.getOrNull()
            } ?: default
        }.distinctUntilChanged()

    /** What a tap on the corner button does. */
    val cornerTapAction: Flow<CornerAction> =
        readCornerAction(Keys.CORNER_TAP_ACTION, CornerAction.OPEN_APP)

    /** What hold-slide-up on the corner button does. */
    val cornerSwipeAction: Flow<CornerAction> =
        readCornerAction(Keys.CORNER_SWIPE_ACTION, CornerAction.APP_LIST)

    suspend fun setCornerTapAction(action: CornerAction) {
        context.dataStore.edit { it[Keys.CORNER_TAP_ACTION] = action.name }
    }

    suspend fun setCornerSwipeAction(action: CornerAction) {
        context.dataStore.edit { it[Keys.CORNER_SWIPE_ACTION] = action.name }
    }

    suspend fun setLastLetterToLine(v: Boolean) {
        context.dataStore.edit { it[Keys.LAST_LETTER_TO_LINE] = v }
    }

    suspend fun setAutoKeyboard(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_KEYBOARD] = v }
    }

    suspend fun setWebSearchFallback(v: Boolean) {
        context.dataStore.edit { it[Keys.WEB_SEARCH_FALLBACK] = v }
    }

    suspend fun setSwipeUpOpensSearch(v: Boolean) {
        context.dataStore.edit { it[Keys.SWIPE_UP_OPENS_SEARCH] = v }
    }

    /**
     * Settings a fresh install should start with, which an existing one must not be given.
     *
     * Some defaults are only right for someone who has not used this before. Confining the live
     * edge to the letters is the better first experience; changing it under someone who has
     * been swiping the whole side for months is not an improvement, it is their launcher
     * behaving differently one morning. So it is written once, when the welcome is dismissed —
     * a screen only a new install ever sees — and only where nothing has been chosen already.
     */
    suspend fun applyNewInstallDefaults() {
        context.dataStore.edit {
            if (it[Keys.EDGE_ZONE_BAND_ONLY] == null) it[Keys.EDGE_ZONE_BAND_ONLY] = true
        }
    }

    suspend fun setEdgeZoneInsetAuto(v: Boolean) {
        context.dataStore.edit { it[Keys.EDGE_ZONE_INSET_AUTO] = v }
    }

    suspend fun setEdgeZoneInsetDp(v: Int) {
        context.dataStore.edit { it[Keys.EDGE_ZONE_INSET_DP] = v.coerceIn(EDGE_ZONE_INSET_RANGE) }
    }

    suspend fun setFrequentExcluded(key: String, excluded: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FREQUENT_EXCLUDED] ?: emptySet()
            prefs[Keys.FREQUENT_EXCLUDED] =
                if (excluded) current + key else current - key
        }
    }

    suspend fun setFrequentPinned(key: String, pinned: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FREQUENT_PINNED] ?: emptySet()
            prefs[Keys.FREQUENT_PINNED] = if (pinned) current + key else current - key
            if (pinned) {
                val excluded = prefs[Keys.FREQUENT_EXCLUDED] ?: emptySet()
                if (key in excluded) prefs[Keys.FREQUENT_EXCLUDED] = excluded - key
            }
        }
    }

    suspend fun setPrivateSpaceSection(v: Boolean) {
        context.dataStore.edit { it[Keys.PRIVATE_SPACE_SECTION] = v }
    }

    suspend fun setRecentSection(v: Boolean) {
        context.dataStore.edit { it[Keys.RECENT_SECTION] = v }
    }

    suspend fun setRecentSectionCount(v: Int) {
        context.dataStore.edit { it[Keys.RECENT_SECTION_COUNT] = v.coerceIn(RECENT_SECTION_RANGE) }
    }

    suspend fun setStayAfterPrivateUnlock(v: Boolean) {
        context.dataStore.edit { it[Keys.STAY_AFTER_PRIVATE_UNLOCK] = v }
    }

    suspend fun setCompactTapArea(v: Boolean) {
        context.dataStore.edit { it[Keys.COMPACT_TAP_AREA] = v }
    }

    suspend fun setTextShadowStrength(v: Int) {
        context.dataStore.edit { it[Keys.TEXT_SHADOW_STRENGTH] = v.coerceIn(SHADOW_STRENGTH_RANGE) }
    }

    suspend fun setTextShadow(v: Boolean) {
        context.dataStore.edit { it[Keys.TEXT_SHADOW] = v }
    }

    suspend fun setMarkWorkApps(v: Boolean) {
        context.dataStore.edit { it[Keys.MARK_WORK_APPS] = v }
    }

    suspend fun setDimOthersScrubbing(v: Boolean) {
        context.dataStore.edit { it[Keys.DIM_OTHERS_SCRUBBING] = v }
    }

    suspend fun setHoldScroll(v: Boolean) {
        context.dataStore.edit { it[Keys.HOLD_SCROLL] = v }
    }

    suspend fun setStripFollowsPastEnds(v: Boolean) {
        context.dataStore.edit { it[Keys.STRIP_FOLLOWS_PAST_ENDS] = v }
    }

    suspend fun setHoldScrollSpeed(v: Int) {
        context.dataStore.edit { it[Keys.HOLD_SCROLL_SPEED] = v.coerceIn(HOLD_SCROLL_RANGE) }
    }

    suspend fun setEdgeZoneBandOnly(v: Boolean) {
        context.dataStore.edit { it[Keys.EDGE_ZONE_BAND_ONLY] = v }
    }

    suspend fun markFavoritesEverSet() {
        context.dataStore.edit {
            if (it[Keys.FAVORITES_EVER_SET] != true) it[Keys.FAVORITES_EVER_SET] = true
        }
    }

    suspend fun setAppListFolders(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_FOLDERS] = v }
    }

    suspend fun setAppListFoldersAtTop(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_FOLDERS_AT_TOP] = v }
    }

    suspend fun setAppListHideFolderApps(v: Boolean) {
        context.dataStore.edit { it[Keys.APPLIST_HIDE_FOLDER_APPS] = v }
    }

    suspend fun setReleaseToLaunch(v: Boolean) {
        context.dataStore.edit { it[Keys.RELEASE_TO_LAUNCH] = v }
    }

    suspend fun setShowSettingsRow(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SETTINGS_ROW] = v }
    }

    suspend fun setCloseFolderOnLaunch(v: Boolean) {
        context.dataStore.edit { it[Keys.CLOSE_FOLDER_ON_LAUNCH] = v }
    }

    suspend fun setOneFolderOpen(v: Boolean) {
        context.dataStore.edit { it[Keys.ONE_FOLDER_OPEN] = v }
    }

    suspend fun setAlignment(v: HomeAlignment) {
        context.dataStore.edit {
            it[Keys.ALIGNMENT] = v.name
            // Kept in step so a downgrade still lands on the side the user picked.
            it[Keys.ALIGN_RIGHT] = v == HomeAlignment.RIGHT
        }
    }

    suspend fun setAppListAlignment(v: HomeAlignment) {
        context.dataStore.edit { it[Keys.APPLIST_ALIGNMENT] = v.name }
    }

    suspend fun setIconSide(v: IconSide) {
        context.dataStore.edit { it[Keys.ICON_SIDE] = v.name }
    }

    suspend fun setStatusBarPeekSeconds(v: Int) {
        context.dataStore.edit { it[Keys.STATUS_BAR_PEEK_SECONDS] = v }
    }

    suspend fun setScrubBand(topFraction: Float, heightFraction: Float) {
        context.dataStore.edit {
            it[Keys.AZ_BAND_TOP_FRACTION] = topFraction
            it[Keys.AZ_BAND_HEIGHT_FRACTION] = heightFraction
        }
    }

    /** Hands the strip back to following the favorites list. */
    suspend fun clearScrubBand() {
        context.dataStore.edit {
            it.remove(Keys.AZ_BAND_TOP_FRACTION)
            it.remove(Keys.AZ_BAND_HEIGHT_FRACTION)
        }
    }

    suspend fun setWelcomeSeen(v: Boolean) {
        context.dataStore.edit { it[Keys.WELCOME_SEEN] = v }
    }

    suspend fun setClockDefaultSeeded(v: Boolean) {
        context.dataStore.edit { it[Keys.CLOCK_DEFAULT_SEEDED] = v }
    }

    /**
     * Stamps whether this install is new, once. The store cannot answer that: startup migrations
     * write to it before the first frame, so an empty store only means "no migration has run".
     * The package's own install times can: a package that was never updated has the same first
     * and last update time, while an upgrade is later than the install.
     */
    suspend fun ensureInstallMarker() {
        val info = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val freshInstall = info != null && info.lastUpdateTime <= info.firstInstallTime
        context.dataStore.edit { pref ->
            if (pref[Keys.LAYOUT_DEFAULTS_VERSION] == null) {
                pref[Keys.LAYOUT_DEFAULTS_VERSION] = if (freshInstall) 1 else 0
            }
        }
    }

    private fun jsonToKeys(json: String?): Set<String> {
        if (json.isNullOrBlank()) return emptySet()
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length())
                .mapNotNull { array.optString(it).takeIf { key -> key.isNotBlank() } }
                .toSet()
        }.getOrDefault(emptySet())
    }

    private fun keysToJson(keys: Set<String>): String =
        JSONArray().apply { keys.sorted().forEach { put(it) } }.toString()

    /** A migration must never overwrite a stored value it could not parse. */
    private fun jsonArrayOk(raw: String?): Boolean =
        raw.isNullOrBlank() || runCatching { JSONArray(raw); true }.getOrDefault(false)

    private fun jsonObjectOk(raw: String?): Boolean =
        raw.isNullOrBlank() || runCatching { JSONObject(raw); true }.getOrDefault(false)

    private fun jsonToMap(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, String>()
            // Per-entry tolerance: one hand-edited non-string value (a backup with
            // {"a":123}) must not blank the whole map — the next setter would then
            // rewrite storage from empty and destroy every other entry for good.
            obj.keys().forEach { k ->
                (obj.opt(k) as? String)?.let { map[k] = it }
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun mapToJson(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }
}
/**
 * Runs [change] on the JSON object stored in [existing], or answers null when that text is not
 * an object at all.
 *
 * Null is the whole point: a table that cannot be parsed is left untouched, where overwriting
 * it with the row being written would silently drop every other row it used to hold.
 */
internal fun updateStoredObject(existing: String?, change: (JSONObject) -> Unit): String? {
    val obj = if (existing.isNullOrBlank()) {
        JSONObject()
    } else {
        runCatching { JSONObject(existing) }.getOrNull() ?: return null
    }
    change(obj)
    return obj.toString()
}

/** [updateStoredObject] for the common one-key case. */
internal fun mergeStoredObject(existing: String?, key: String, value: Any): String? =
    updateStoredObject(existing) { it.put(key, value) }

/** What a settings file yielded, and how many of its entries had to be left out. */
internal class ImportParse(
    val values: List<Pair<Preferences.Key<*>, Any>>,
    val language: String?,
    val languagePresent: Boolean,
    val dropped: Int,
)

/**
 * Reads a settings file without touching the store.
 *
 * A newer file stays readable: entries this build does not understand skip themselves rather
 * than rejecting the whole restore. What they must not do is disappear quietly, so they are
 * counted and the caller can say how many did not land.
 */
internal fun parseImport(text: String): ImportParse? {
    if (text.length > ImportLimits.MAX_BYTES) return null
    var language: String? = null
    var languagePresent = false
    var dropped = 0
    return runCatching {
        val root = JSONObject(text)
        if (root.optInt("format") < EXPORT_FORMAT) return null
        val values = root.getJSONObject("values")
        val entries = buildList {
            values.keys().forEach { name ->
                val entry = runCatching { values.getJSONObject(name) }.getOrNull()
                if (entry == null) {
                    dropped++
                    return@forEach
                }
                // The language is not a store key; it goes back to its own file. Absent in
                // old backups, which keep the language they have; blank means follow the
                // system, tracked separately so it is not mistaken for absent.
                if (name == PREF_LANGUAGE && entry.optString("type") == "string") {
                    language = entry.optString("value")
                    languagePresent = true
                    return@forEach
                }
                // Modes, not settings: a hand-edited backup must not smuggle back what export
                // refuses to carry (screenshot_mode and friends).
                if (name in NEVER_EXPORT) {
                    // Blocked/unrestricted are settings a person made, not device facts: a
                    // backup from before they stopped travelling loses them on a new phone,
                    // and the partial-import notice should say something was left behind.
                    // The device-fact keys above stay uncounted, as they always have.
                    if (name == "network_blocked" || name == "network_unrestricted") dropped++
                    return@forEach
                }
                // A known key with the wrong declared type would be written under a same-named
                // Key of the real type and crash the next read. Skip that entry and count it.
                val expected = IMPORT_TYPES[name]
                if (expected != null && entry.optString("type") != expected) {
                    dropped++
                    return@forEach
                }
                // Pair(...) rather than `to`: DataStore has an infix `to` of its own on Key.
                val pair: Pair<Preferences.Key<*>, Any>? = runCatching {
                    when (entry.getString("type")) {
                        "boolean" -> Pair(booleanPreferencesKey(name), entry.getBoolean("value"))
                        "int" -> Pair(intPreferencesKey(name), entry.getInt("value"))
                        "long" -> Pair(longPreferencesKey(name), entry.getLong("value"))
                        "float" -> Pair(floatPreferencesKey(name), entry.getDouble("value").toFloat())
                        "string" -> Pair(stringPreferencesKey(name), entry.getString("value"))
                        "stringSet" -> {
                            val array = entry.getJSONArray("value")
                            if (array.length() > ImportLimits.MAX_SET_ITEMS) {
                                throw IllegalArgumentException("set too large")
                            }
                            Pair(
                                stringSetPreferencesKey(name),
                                (0 until array.length()).map { array.getString(it) }.toSet(),
                            )
                        }
                        else -> throw IllegalArgumentException("unknown type")
                    }
                }.getOrNull()
                if (pair == null) {
                    dropped++
                    return@forEach
                }
                val safe: Any? = when (val value = pair.second) {
                    is Int -> ImportLimits.int(name, value)
                    is Float -> ImportLimits.float(name, value)
                    is String -> ImportLimits.string(value)
                    is Set<*> -> ImportLimits.stringSet(value.filterIsInstance<String>().toSet())
                    else -> value
                }
                if (safe == null) {
                    dropped++
                    return@forEach
                }
                // A hand-edited backup can smuggle a shortcut id carrying a newline, which
                // would corrupt the whole favorites list on the way back in. The pin flow
                // refuses such ids; import does the same rather than storing them.
                if (name == PREF_FAVORITES && safe is String) {
                    val lines = safe.split("\n").filter { line ->
                        if (!EntryKeys.isShortcut(line)) true
                        else EntryKeys.parseShortcut(line)?.let {
                            EntryKeys.isStorableShortcutId(it.shortcutId)
                        } == true
                    }
                    add(Pair(pair.first, lines.joinToString("\n")))
                } else {
                    add(Pair(pair.first, safe))
                }
            }
        }
        ImportParse(entries, language, languagePresent, dropped)
    }.getOrNull()
}

/**
 * What a stored swipe-down key means (#225).
 *
 * Nothing stored is the gesture's usual job, the notifications; [EntryKeys.NOTHING] is the
 * stored word for a pull that does nothing, and reads back as null because "no action" is
 * what every caller branches on. Anything else is itself.
 *
 * A top-level function so the mapping can be tested without a DataStore behind it.
 */
internal fun swipeDownFrom(stored: String?): String? = when (stored) {
    null -> EntryKeys.NOTIFICATIONS
    EntryKeys.NOTHING -> null
    // The up pull's word in the down pull's slot can only arrive from a hand-edited
    // backup; it names no down gesture, so it reads as the down pull's default rather
    // than dispatching to nothing while its row announces the app list.
    EntryKeys.APP_LIST -> EntryKeys.NOTIFICATIONS
    else -> stored
}

/**
 * What a stored swipe-up key means (#194).
 *
 * The app list is the only choice that predates this setting, so it is kept in the old
 * on/off switch and read from there when no key is stored: a phone configured before this
 * existed keeps opening the list, and one that never opted in keeps doing nothing.
 *
 * A top-level function so the mapping can be tested without a DataStore behind it.
 */
internal fun swipeUpFrom(stored: String?, opensList: Boolean): String? =
    // The down pull's word in the up pull's slot can only arrive from a hand-edited
    // backup; the up dispatch has no verb for it, so it reads as unset (the row would
    // otherwise announce notifications the gesture silently never runs).
    if (stored == EntryKeys.NOTIFICATIONS) {
        EntryKeys.APP_LIST.takeIf { opensList }
    } else {
        stored ?: EntryKeys.APP_LIST.takeIf { opensList }
    }
