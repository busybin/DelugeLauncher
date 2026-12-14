// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.home

import androidx.compose.ui.platform.LocalResources
import dev.delugelauncher.ui.common.AbsoluteCenterLeft
import dev.delugelauncher.ui.common.AbsoluteCenterRight
import dev.delugelauncher.ui.common.AbsoluteTopLeft
import dev.delugelauncher.ui.common.AbsoluteTopRight
import dev.delugelauncher.ui.common.topBarInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import android.app.KeyguardManager
import android.app.SearchManager
import android.Manifest
import android.content.Intent
import android.provider.Settings
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import dev.delugelauncher.data.CornerAction
import android.content.Context
import dev.delugelauncher.data.FreezeAccess
import dev.delugelauncher.data.FreezeMethod
import dev.delugelauncher.data.FreezeOutcome
import dev.delugelauncher.data.FreezeSelection
import dev.delugelauncher.data.FreezeStatus
import dev.delugelauncher.data.LockCapabilities
import dev.delugelauncher.data.targetKind
import android.graphics.Rect
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.delugelauncher.TypedKey
import dev.delugelauncher.DelugeApp
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.EntryKind
import dev.delugelauncher.data.PRIVATE_SPACE_SDK
import dev.delugelauncher.data.PrivateSpace
import dev.delugelauncher.data.ProtectStep
import dev.delugelauncher.data.protectStepFor
import dev.delugelauncher.data.protectionKind
import dev.delugelauncher.data.restoreConcealed
import dev.delugelauncher.data.userId
import dev.delugelauncher.data.AzStripSide
import dev.delugelauncher.data.AzStripVisibility
import dev.delugelauncher.data.EdgeSide
import dev.delugelauncher.data.FrozenLook
import dev.delugelauncher.data.RippleParams
import dev.delugelauncher.data.ScrubBubbleShape
import dev.delugelauncher.data.ScrubStyle
import dev.delugelauncher.data.FavoritesSource
import dev.delugelauncher.data.ShortcutSwipe
import dev.delugelauncher.data.HomeAlignment
import dev.delugelauncher.data.IconSide
import dev.delugelauncher.data.Folder
import dev.delugelauncher.data.HomePaddings
import dev.delugelauncher.data.AppLock
import dev.delugelauncher.data.isPackageLocked
import dev.delugelauncher.data.EntryKeys
import dev.delugelauncher.data.QuickLaunchSlot
import dev.delugelauncher.data.PaddingSlot
import dev.delugelauncher.data.folderIdFromToken
import dev.delugelauncher.data.folderToken
import dev.delugelauncher.media.NotificationPreviewBus
import dev.delugelauncher.media.NowPlayingBus
import dev.delugelauncher.media.openNowPlayingApp
import dev.delugelauncher.media.isListenerEnabled
import dev.delugelauncher.service.DelugeAccessibilityService
import dev.delugelauncher.service.SystemUi
import dev.delugelauncher.ui.applist.AppListModel
import dev.delugelauncher.ui.applist.AppListScreen
import dev.delugelauncher.ui.applist.BandEditOverlay
import dev.delugelauncher.ui.applist.EdgeScrubber
import dev.delugelauncher.ui.applist.EdgeTouchZone
import dev.delugelauncher.ui.applist.STRIP_LETTER_REACH_DP
import dev.delugelauncher.ui.applist.ScrubBand
import dev.delugelauncher.ui.applist.ScrubberGeometry
import dev.delugelauncher.ui.applist.ScrubState
import dev.delugelauncher.data.HapticFeedback
import dev.delugelauncher.ui.common.LaunchOrigin
import dev.delugelauncher.ui.common.LockCapabilityDialog
import dev.delugelauncher.ui.common.PrivateSpaceProtectDialog
import dev.delugelauncher.ui.common.rememberAppLockRequest
import dev.delugelauncher.ui.common.UninstallGuard
import dev.delugelauncher.ui.common.rememberUninstallGuard
import dev.delugelauncher.ui.common.ScreenshotDisguise
import dev.delugelauncher.ui.applist.buildAppListModel
import dev.delugelauncher.ui.applist.edgeZoneWidth
import dev.delugelauncher.ui.applist.stripLetters
import dev.delugelauncher.data.Pinyin
import dev.delugelauncher.ui.common.BrickWarning
import dev.delugelauncher.ui.common.BrickWarningHolder
import dev.delugelauncher.ui.common.FolderPickerDialog
import dev.delugelauncher.ui.common.FreezeActions
import dev.delugelauncher.ui.common.FreezeToast
import dev.delugelauncher.ui.common.LocalBrickWarning
import dev.delugelauncher.widget.WidgetSlotActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.Immutable
import android.content.res.Configuration
import android.net.Uri
import dev.delugelauncher.R

/** Width of the invisible strip at each screen edge that opens the app list. */
/** Android only honors this much gesture exclusion per side, so spend it on the strip. */
private const val GESTURE_EXCLUSION_CAP_DP = 200

/** Whether the idle A-Z strip is on for this orientation. */
private fun stripIsVisible(visibility: AzStripVisibility, landscape: Boolean): Boolean =
    when (visibility) {
        AzStripVisibility.NEVER -> false
        AzStripVisibility.ALWAYS -> true
        AzStripVisibility.LANDSCAPE -> landscape
    }

/** Width each edge zone takes, so the caller does not repeat the branch twice. */
private fun edgeZoneWidths(
    side: EdgeSide,
    widthDp: Int,
    insetLeftDp: Int,
    insetRightDp: Int,
): Pair<Dp, Dp> = (when (side) {
    EdgeSide.LEFT, EdgeSide.BOTH -> edgeZoneWidth(widthDp.dp, insetLeftDp.dp)
    EdgeSide.RIGHT, EdgeSide.NONE -> 0.dp
}) to (when (side) {
    EdgeSide.RIGHT, EdgeSide.BOTH -> edgeZoneWidth(widthDp.dp, insetRightDp.dp)
    EdgeSide.LEFT, EdgeSide.NONE -> 0.dp
})

/** How long a launch is given to take us off screen before the overlay closes itself. */
private const val LAUNCH_CLOSE_TIMEOUT_MS = 2000L

/** Long enough to read as a settle, short enough not to stand between you and the icons. */
/** Room each letter wants on the strip before it stops being something anyone can hit. */
private val MIN_LETTER_HEIGHT = 15.dp

private const val HOME_FADE_MS = 220

/**
 * How far a swipe up carries the app list in. The same distance a pull collapses it over, so
 * opening is literally the closing animation run backwards.
 */
private val SWIPE_OPEN_DISTANCE = 150.dp

/**
 * The home destination: the home screen itself, the app-list overlay layered over it, and the
 * edge zones that move between them.
 *
 * The overlay is kept composed and measured even while hidden — just never placed — because
 * building the whole list from scratch on every open is what made it take a beat to appear.
 */
@Composable
fun HomeRoute(
    app: DelugeApp,
    homeIntentTick: Int,
    /**
     * The app a corner button opens, or null for no button.
     *
     * Passed beside [settings] rather than inside it: HomeSettings is at the size a data
     * class constructor will still resolve — one more field and every argument to it fails
     * to typecheck against itself — and this is a resolved row rather than a stored value.
     */
    cornerButtonApp: AppInfo?,
    /** True when the corner opens the search instead of launching an app. */
    cornerButtonIsSearch: Boolean,
    /** Whether opening the app list puts the cursor in its search box. */
    autoKeyboard: Boolean,
    /** Whether the last letters reach the same line as the first. */
    lastLetterToLine: Boolean,
    /** Whether a pull down opens the launcher's own notification panel instead of the shade. */
    notificationPanelEnabled: Boolean,
    typedToSearch: List<TypedKey>,
    onTypedToSearchHandled: (List<TypedKey>) -> Unit,
    settings: HomeSettings,
    homePaddings: HomePaddings,
    favorites: List<FavoriteEntry>,
    appsByKey: Map<String, AppInfo>,
    folders: List<Folder>,
    favoriteKeys: List<String>,
    hiddenApps: Set<String>,
    frequentPinned: Set<String> = emptySet(),
    nameOverrides: Map<String, String>,
    widgetIds: List<Int>,
    widgetPosition: Int,
    widgetHeightDp: Int,
    widgetActions: WidgetSlotActions,
    /** Bumped on every package event, so frozen and unfrozen providers re-read. */
    widgetTick: Int,
    launchCounts: Map<String, Int>,
    showWelcome: Boolean,
    /** Whether to offer the "make this your home screen" card, already decided by the caller. */
    showDefaultPrompt: Boolean,
    onDismissDefaultPrompt: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onWelcomeDismissed: () -> Unit,
    scrubBandFractions: Pair<Float, Float>?,
    onSetScrubBand: (Float, Float) -> Unit,
    onClearScrubBand: () -> Unit,
    onPeekStatusBar: () -> Unit,
    onAppListVisibleChange: (Boolean) -> Unit,
    /** Locks an open private space or asks for a locked one to be opened, off this thread. */
    onTogglePrivateSpace: () -> Unit,
    /** Re-reads the app list after the lock changed what the system will list. */
    onAppsChanged: () -> Unit,
    onNavigate: (String) -> Unit,
    /** Fake names by app key while the screenshot disguise is on; empty otherwise. */
    disguiseNames: Map<String, String>,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    // An uninstall of the app that lends Deluge its freeze power asks first; everything else
    // goes straight to the system uninstaller as before.
    val uninstallGuard = rememberUninstallGuard { app.appRepository.uninstall(it) }
    // Read here because the models are built off the main thread, where a string resource
    // cannot be asked for.
    val privateSectionLabel = stringResource(R.string.applist_private_space_section)
        .takeIf { settings.privateSpaceSection }
    // An unnamed folder files under the letter of the word it is shown with, so read that
    // here too: the model is built off the main thread.
    val unnamedFolderLabel = stringResource(R.string.folder_unnamed)
    // Read here for the same reason: a section heading, and folders in the list at all are
    // what the two switches below are about.
    val foldersSectionLabel = stringResource(R.string.applist_folders_section)
        .takeIf { settings.folderList.atTop }
    val hideFolderApps = settings.folderList.hideApps && settings.appListFolders &&
        folders.isNotEmpty()
    val recentSectionArg = if (settings.recentSection) {
        stringResource(R.string.applist_recent_section) to settings.recentSectionCount
    } else {
        null
    }
    // Asked once: whether anything on this phone handles a web search at all.
    val webSearchAvailable = remember(context) {
        runCatching {
            context.packageManager.resolveActivity(Intent(Intent.ACTION_WEB_SEARCH), 0) != null
        }.getOrDefault(false)
    }
    // A Chinese launcher files and orders Chinese app names by their pinyin, which is how a
    // reader of the language expects to find Alipay — under Z, not under the A of its English
    // name. Asked once rather than per app: switching language recreates the activity.
    val pinyinSort = remember { Pinyin.ordering() }
    // Read from the configuration so a change of language, which recreates this, is picked up.
    val japaneseSort = LocalConfiguration.current.locales[0].language == "ja"
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Folder cover names while disguised, by folder id. Empty otherwise.
    val folderDisguise = remember(disguiseNames, folders) {
        if (disguiseNames.isEmpty()) emptyMap()
        else folders.associate { it.id to ScreenshotDisguise.folderName(it.id) }
    }
    val appTags by app.prefs.appTags.collectAsState(initial = emptyMap())
    // The auto tag in any language it ever wore: the picker refuses these by hand and keeps
    // them through a confirm, exactly like the static set.
    val autoFrequentWords by app.prefs.autoFrequentWords.collectAsState(initial = emptySet<String>())
    val reservedTags = remember(autoFrequentWords, context) {
        dev.delugelauncher.ui.applist.autoTagWords(context) + autoFrequentWords
    }
    // Tags gathered into groups for the list's own sections. Built here rather than in the
    // background model because it is a handful of apps, not the whole alphabet.
    val tagSections = remember(appTags, appsByKey, hiddenApps) {
        val byTag = mutableMapOf<String, MutableList<AppInfo>>()
        appTags.forEach { (key, tags) ->
            val appInfo = appsByKey[key] ?: return@forEach
            if (key in hiddenApps) return@forEach
            tags.forEach { tag -> byTag.getOrPut(tag) { mutableListOf() }.add(appInfo) }
        }
        byTag.toSortedMap().map { (tag, list) -> tag to list }
    }
    val allTags = remember(appTags) { appTags.values.flatten().toSortedSet().toList() }

    // Hidden apps are left out of the model the list draws from, so reaching them by name
    // needs a model of its own. Apps left out from under their letters need one for the same
    // reason, and both fall back to the list's own model when neither asks for one.
    val includeHiddenInSearch = settings.appListSearchHidden && hiddenApps.isNotEmpty()
    val (listModel, hiddenSearchModel) = rememberAppListModels(
        app = app,
        appsByKey = appsByKey,
        hiddenApps = hiddenApps,
        nameOverrides = nameOverrides,
        disguiseNames = disguiseNames,
        launchCounts = launchCounts,
        sortByUsage = settings.sortByUsage,
        showHeaders = settings.showListHeaders,
        tagSections = tagSections,
        folders = folders,
        showFolders = settings.appListFolders,
        foldersSectionLabel = foldersSectionLabel,
        hideFolderApps = hideFolderApps,
        includeHiddenInSearch = includeHiddenInSearch,
        privateSectionLabel = privateSectionLabel,
        recentSectionArg = recentSectionArg,
        unnamedFolderLabel = unnamedFolderLabel,
        pinyinSort = pinyinSort,
        japaneseSort = japaneseSort,
    )
    val searchModel = hiddenSearchModel ?: listModel

    var appListVisible by remember { mutableStateOf(false) }
    val scrub = remember { ScrubState() }
    SideEffect { scrub.reduceMotion = settings.reduceMotion }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var favBounds by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    // The corner button's bounds in root pixels: the edge zone leaves that rect alone so a
    // tap on the button reaches the button, and the strip stops above it. Reported by the
    // button itself, nulled when it leaves.
    var cornerBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    // The app list's search button sits in the same corner the edge strip runs through; the
    // strip is told where it is, so a tap there belongs to the button.
    var appListSearchBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val cornerTapAction by app.prefs.cornerTapAction.collectAsState(initial = CornerAction.OPEN_APP)
    val cornerSwipeAction by app.prefs.cornerSwipeAction.collectAsState(initial = CornerAction.APP_LIST)
    // Everything freeze-shaped is hidden while the feature is off.
    val freezeEnabled by app.prefs.freezeEnabled.collectAsState(initial = true)
    val freezeAccess by app.freezeManager.status.collectAsState()
    // A menu entry that cannot act is worse than none: with no channel the freeze actions are
    // hidden and the freeze page, which explains why, is the only way in.
    val freezeUsable = freezeEnabled && freezeAccess.access != FreezeAccess.NONE
    // The method picker asks the channel what it can run, so it never offers a verb that
    // will silently fail on this phone.
    val freezeStatus by app.freezeManager.status.collectAsState()
    // The slide-up's own target; the tap keeps the button key and never shares it.
    val cornerSwipeKey by app.prefs.cornerSwipeKey.collectAsState(initial = null)
    // The freeze list, so a row menu can put an app back under the method it remembers.
    val freezeMethods by app.prefs.freezeMethods.collectAsState(initial = emptyMap())
    // The picker counts what the freeze screen's tabs count: apps that are still installed.
    // A record kept across an uninstall is useful, but counting it would make the same method
    // read two different numbers in two places.
    val installedFreezeKeys = remember(appsByKey) {
        appsByKey.values.mapTo(mutableSetOf()) { it.freezeKey }
    }
    val freezeActions = remember(freezeMethods, installedFreezeKeys, freezeStatus) {
        buildFreezeActions(
            app = app,
            context = context,
            scope = scope,
            freezeMethods = freezeMethods,
            installedFreezeKeys = installedFreezeKeys,
            freezeStatus = freezeStatus,
        )
    }
    // Portrait and landscape each keep their own position and never share: turning the
    // phone must not drag the button somewhere it was never put.
    val cornerPosPortrait by app.prefs.cornerPosPortrait.collectAsState(initial = null)
    val cornerPosLandscape by app.prefs.cornerPosLandscape.collectAsState(initial = null)
    // Enough height for every letter to be worth aiming at. Counted per letter rather than set
    // as one number, since an alphabet with accents in it has more letters to find room for.
    val minBandHeightPx = with(LocalDensity.current) {
        (listModel.letters.size * MIN_LETTER_HEIGHT.toPx())
    }
    val homeLayoutRaw by app.prefs.homeLayout.collectAsState(initial = null)
    val loneWidgetHeights by app.prefs.loneWidgetHeights.collectAsState(initial = emptyMap())
    val azClearOfWidgets by app.prefs.azClearOfWidgets.collectAsState(initial = true)
    var widgetBlocks by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    // Derived from the bounds rather than stored as a band: on a cold start the favorites are
    // laid out before the app list has loaded, so nothing needed room for letters yet and the
    // strip kept that height until the favorites next moved (upstream #171).
    val favBand = favBandFor(favBounds, viewportHeightPx, minBandHeightPx, widgetBlocks, azClearOfWidgets)
    var homeEditMode by remember { mutableStateOf(false) }
    var folderPickerFor by remember { mutableStateOf<AppInfo?>(null) }

    val nowPlaying by NowPlayingBus.state.collectAsState()
    val previewWanted by app.prefs.notificationPreview.collectAsState(initial = false)
    val notificationTextSp by app.prefs.notificationTextSp.collectAsState(initial = 12)
    val notificationColor by app.prefs.notificationColor.collectAsState(initial = 0)
    val previews by NotificationPreviewBus.previews.collectAsState()
    // The grant lives in system Settings, so a BACK from there resumes without a HOME
    // intent: re-check on every resume, not just when the tick moves.
    var resumeTick by remember { mutableStateOf(0) }
    val listenerGranted = remember(homeIntentTick, resumeTick) { isListenerEnabled(context) }
    // Don't reserve the block (or its padding) unless there is something to render:
    // no live session means the whole thing collapses, padding included.
    val nowPlayingHasContent = settings.nowPlayingEnabled && (!listenerGranted || nowPlaying != null)
    // The corner button owns the finger from its hold to its release: the same upward
    // travel is also a swipe-up-to-open-list, and without this both fire — the action
    // runs and the list opens under it, frozen mid-animation and translucent, because
    // the button consumes the rest of the gesture and the home drag never ends it.
    var cornerOwnsGesture by remember { mutableStateOf(false) }
    var listOpenBeforeCorner by remember { mutableStateOf(false) }
    // While the band is being edited the live value wins; otherwise a range the user set by
    // hand wins over the measured favorites, which is what makes it stop following them.
    var bandEditMode by remember { mutableStateOf(false) }
    val homeContentAlpha by animateFloatAsState(
        if (bandEditMode) 0f else 1f,
        label = "homeContentAlpha",
    )
    // Edit mode borrows the app list's dim. Its controls are small text over whatever the
    // wallpaper happens to be, and on a busy one they were barely readable — the home screen's
    // own dim is usually off, since nothing normally sits there needing to be read.
    val homeDim =
        if (homeEditMode) maxOf(settings.dimHomeAlpha, settings.dimWallpaperAlpha) else settings.dimHomeAlpha
    var liveBand by remember { mutableStateOf<ScrubBand?>(null) }
    // Clamped on the way back in as well as on the way out: a range stored from a bad
    // measurement would otherwise put the strip off screen for good, with no gesture left to
    // reach it and fix it.
    val storedBand = scrubBandFractions
        ?.takeIf { (top, height) -> top.isFinite() && height.isFinite() && height > 0f }
        ?.let { (top, height) ->
            val bandHeight = (viewportHeightPx * height).coerceIn(0f, viewportHeightPx.toFloat())
            val bandTop = (viewportHeightPx * top)
                .coerceIn(0f, (viewportHeightPx - bandHeight).coerceAtLeast(0f))
            ScrubBand(topPx = bandTop, heightPx = bandHeight)
        }
    // A range set by hand is honoured as set: clamping it is one thing, but growing it
    // would undo an explicit choice. Only the bands the launcher works out itself get a
    // floor, which is where the squeezed strip came from.
    val autoBand = liveBand ?: storedBand ?: favBand ?: ScrubBand.fallbackFor(viewportHeightPx)
    // Sideways the screen is short, and half of it is a strip of letters squeezed into a few
    // centimetres. The strip takes the whole height there instead, and goes back to its band
    // the moment the phone is upright again.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val band = if (landscape) {
        ScrubBand(0f, viewportHeightPx.toFloat())
    } else if (liveBand != null || storedBand != null) {
        ScrubberGeometry.capHeight(autoBand, viewportHeightPx.toFloat())
    } else {
        // A favourites list taller than the screen leaves the crop centered around its middle,
        // which lands the strip in the upper half and reads as sitting at the top. The default
        // is held down in the lower half — the fallback's own line — and only follows the
        // favourites further down from there.
        val floored = ScrubberGeometry.floorHeight(
            ScrubberGeometry.capHeight(autoBand, viewportHeightPx.toFloat()),
            viewportHeightPx.toFloat(),
        )
        val minTop = viewportHeightPx * ScrubberGeometry.FALLBACK_TOP_FRACTION
        floored.copy(topPx = floored.topPx.coerceAtLeast(minTop))
    }

    // The corner button occupies a stretch of the idle strip when they share a side:
    // letters painted over the button read as broken. Only the idle strip hides letters —
    // the band editor, the app list and the touch zone all keep the true range, because
    // the touch zone and the strip it is scrubbing are drawn by the same geometry and a
    // second, shorter band leaves the lit letter wherever the squeeze put it rather than
    // under the finger. A gap rather than a squeeze, for the same reason.
    // Mirrors the button's own visibility below: the strip yields exactly when the mark
    // is on screen.
    val cornerTapBound = cornerButtonApp != null || cornerButtonIsSearch
    val cornerSwipeBound = cornerSwipeKey != null &&
        (cornerSwipeKey == EntryKeys.SEARCH || appsByKey.containsKey(cornerSwipeKey))
    val cornerButtonOnScreen = homeEditMode ||
        (cornerTapAction != CornerAction.DO_NOTHING &&
            (cornerTapAction.targetKind() == null || cornerTapBound)) ||
        (cornerSwipeAction != CornerAction.DO_NOTHING &&
            (cornerSwipeAction.targetKind() == null || cornerSwipeBound))
    val stripMarginPx = with(LocalDensity.current) { 12.dp.toPx() }
    // Portrait and landscape resolve apart, and only the stored value is passed down: the
    // default spot is computed in HomeScreen from the measured frame (CornerGeometry), so
    // there is one place that decides it rather than two that can disagree.
    val portrait =
        LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE
    val cornerPos = if (portrait) cornerPosPortrait else cornerPosLandscape

    /** Locking is a strip gesture now, so the toast that explains it lives with the strip. */
    fun lockOrExplain() {
        if (SystemUi.lockScreenNow()) return
        // No accessibility grant. Root or Shizuku can press the sleep key instead, which is
        // the route most users of this launcher already have; the settings page is only for
        // the case where neither answers.
        scope.launch {
            if (withContext(Dispatchers.IO) { SystemUi.lockScreenElevated(context) }) return@launch
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.onFailure {
                Toast.makeText(
                    context,
                    resources.getString(R.string.settings_lock_setup),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    // Set while a launched app is expected to take over the screen; see closeAfterLaunch.
    var launchClose by remember { mutableStateOf<Job?>(null) }
    val openDistancePx = with(LocalDensity.current) { SWIPE_OPEN_DISTANCE.toPx() }
    val openAnim = remember { Animatable(0f) }
    val appListState = rememberLazyListState()
    // Set once a swipe has carried past fully open and started scrolling the list, so the
    // flick that ends it can be handed on rather than stopping dead.
    var swipeScrolledList by remember { mutableStateOf(false) }
    val flingDecay = rememberSplineBasedDecay<Float>()

    // The home screen fades back in when we put the list away ourselves, but not when the
    // system did it for us: laying our own fade over Android's home transition — or running it
    // on resume for a close that happened while we were backgrounded — just reads as noise.
    var snapHome by remember { mutableStateOf(false) }

    // Hoisted so closing the list clears it; the overlay stays composed while hidden, so a
    // query left behind would still be filtering the next time it opened.
    var appListQuery by remember { mutableStateOf("") }
    // Set when the corner button opened the list as a search: the field is shown for this
    // opening even while the app-list search setting is off, because tapping a search
    // button that opens a list with no search box is a dead end. Cleared with the query.
    var forceSearch by remember { mutableStateOf(false) }
    // Bumped to ask the list for the cursor, for the openings that are a search rather than
    // a look — the corner button set to it. A count because the same request can come twice.
    var searchFocusTick by remember { mutableIntStateOf(0) }

    fun openCornerList() {
        appListVisible = true
        // Opened the whole way, as tapping the edge does. Marking it visible is not
        // opening it: the list is drawn against this, so without it the button produced
        // the half-faded list of a swipe abandoned part way.
        scope.launch { openAnim.snapTo(openDistancePx) }
    }

    fun openCornerSearch() {
        appListVisible = true
        appListQuery = ""
        forceSearch = true
        scope.launch { openAnim.snapTo(openDistancePx) }
        searchFocusTick++
    }

    fun expandShade() {
        // Say so rather than failing silently — that way a pull that does nothing tells
        // you whether the gesture or the permission is at fault.
        if (!SystemUi.expandNotificationShade(context)) {
            Toast.makeText(
                context,
                resources.getString(R.string.toast_enable_accessibility_shade),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun resolveCameraIntent(): Intent? = runCatching {
        // Two ways in: the capture intent first, which hands the shot straight to whichever
        // camera app wants it, and the plain "show me the camera" action when nothing
        // answers that — a stripped-down camera app that only takes the second one.
        listOf(
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        ).firstOrNull { it.resolveActivity(context.packageManager) != null }
    }.getOrNull()

    fun startCamera(target: Intent?): Boolean {
        val started = runCatching {
            target?.let {
                context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } ?: false
        }.getOrDefault(false)
        if (!started) {
            Toast.makeText(
                context,
                resources.getString(R.string.corner_action_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
        return started
    }

    fun openCamera() {
        startCamera(resolveCameraIntent())
    }

    fun revealThenStartCamera(packageName: String, label: String, start: () -> Boolean) {
        scope.launch {
            val revealed = withContext(Dispatchers.IO) {
                app.appRepository.revealForLock(packageName)
            }
            if (!revealed) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_reveal_failed, label),
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }
            if (!start()) {
                // Nothing came forward, so the lock's layers go back up instead of waiting
                // for the launcher to resume.
                withContext(Dispatchers.IO) { app.appRepository.rehideLockedApps() }
            }
        }
    }

    // The flashlight: back camera with a flash, toggled. The camera permission is asked
    // for on first use rather than up front — most corners never point here.
    val cameraManager = remember(context) {
        runCatching { context.getSystemService(CameraManager::class.java) }.getOrNull()
    }
    val torchCameraId = remember(cameraManager) {
        runCatching {
            val ids = cameraManager?.cameraIdList?.toList().orEmpty()
            ids.firstOrNull { id ->
                val chars = cameraManager?.getCameraCharacteristics(id)
                chars?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraMetadata.LENS_FACING_BACK
            } ?: ids.firstOrNull { id ->
                cameraManager?.getCameraCharacteristics(id)
                    ?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var torchRetry by remember { mutableStateOf(false) }
    // What the granted permission is waiting to do. A state rather than a direct call because
    // the fun below is not in scope inside a launcher declared before it.
    var torchPendingOn by remember { mutableStateOf<Boolean?>(null) }
    val torchPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // Granted: do the thing that was being asked for. Refused: state stays, and the
        // next tap asks again rather than silently doing nothing.
        if (granted && torchRetry) {
            torchRetry = false
            torchPendingOn = !torchOn
        } else {
            torchRetry = false
        }
    }
    fun setTorchWanted(on: Boolean) {
        val id = torchCameraId
        if (cameraManager == null || id == null) {
            Toast.makeText(
                context,
                resources.getString(R.string.corner_action_failed),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            // Ask; the answer comes back through the launcher above, which is the only
            // place that sets what the grant was waiting for. Setting it here too would
            // fire the effect below while permission is still missing, re-asking in a loop.
            torchRetry = true
            torchPermission.launch(Manifest.permission.CAMERA)
            return
        }
        runCatching { cameraManager.setTorchMode(id, on) }
            .onSuccess {
                torchOn = on
                Toast.makeText(
                    context,
                    resources.getString(if (on) R.string.torch_on else R.string.torch_off),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            .onFailure {
                Toast.makeText(
                    context,
                    resources.getString(R.string.corner_action_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
    }
    // Placed after the fun it drives, and applies whatever a granted permission was waiting for.
    LaunchedEffect(torchPendingOn) {
        val want = torchPendingOn ?: return@LaunchedEffect
        torchPendingOn = null
        setTorchWanted(want)
    }

    // A keystroke on the home screen opens the list already searching for it. Only when there
    // is a search field to type into: without one the query filters a list showing no sign of
    // why, and there would be nothing on screen to clear it with.
    LaunchedEffect(typedToSearch) {
        if (typedToSearch.isEmpty()) return@LaunchedEffect
        val taken = typedToSearch
        onTypedToSearchHandled(taken)
        if (!settings.appListSearch || homeEditMode || bandEditMode) return@LaunchedEffect
        if (!appListVisible) {
            appListVisible = true
            openAnim.snapTo(openDistancePx)
        }
        appListQuery = taken.fold(appListQuery) { text, key ->
            if (key.char == null) text.dropLast(1) else text + key.char
        }
    }

    fun closeAppList(snap: Boolean = false) {
        appListQuery = ""
        forceSearch = false
        scope.launch { openAnim.snapTo(0f) }
        launchClose?.cancel()
        launchClose = null
        snapHome = snap
        appListVisible = false
        scrub.cancel()
    }

    // Closing the overlay the moment an app is launched puts the home screen on screen for
    // the few frames before that app's window arrives, which reads as a jolt back to home.
    // Leave the list up and let it go when we are actually backgrounded instead: by then
    // nothing of ours is visible, so the close costs nothing and can snap.
    fun closeAfterLaunch() {
        launchClose?.cancel()
        launchClose = scope.launch {
            // Nothing ever came to the foreground. Rather than leave the list stuck open,
            // put it away the ordinary animated way.
            delay(LAUNCH_CLOSE_TIMEOUT_MS)
            launchClose = null
            closeAppList()
        }
    }

    // The one place a row press is turned into something happening. Every row in the launcher
    // arrives here, so a row that is not an app is recognised once, here, rather than in each
    // of the four places a press is wired up.
    fun actuallyLaunch(entry: AppInfo): Boolean = when (entry.kind) {
        // Handed off rather than done here: locking or unlocking is several binder calls and
        // possibly the system's own authentication screen, which is not a press's work to do
        // on the main thread. True because the press was acted on — there is simply nothing
        // coming to the foreground to wait for.
        EntryKind.PRIVATE_SPACE -> {
            onTogglePrivateSpace()
            true
        }
        else -> app.appRepository.launch(entry, LaunchOrigin.of(entry))
    }

    // A locked app asks for the device's own lock screen before it opens, every time it is
    // opened. Holding an unlock for the run of the launcher let anyone who picked the phone
    // up after the first successful prompt straight into every locked app afterwards.
    // Null until the store answers: while loading, a tap is asked for credentials rather than
    // waved through, so the first frame cannot be timed to skip the lock.
    val lockedAppsOrNull by app.prefs.lockedApps.collectAsState(initial = null)
    val lockedApps = lockedAppsOrNull ?: emptySet()
    val lockLoaded = lockedAppsOrNull != null
    val lockTimeout by app.prefs.appLockTimeout.collectAsState(initial = 0)
    // The device lock is the only credential the app lock accepts. Without one there is
    // nothing to verify, so a new lock would only be a way to make the app unreachable.
    fun deviceSecure(): Boolean = runCatching {
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    }.getOrDefault(false)
    val requestUnlock = rememberAppLockRequest()
    // Removing a lock is a change to the protection itself, so it asks the same question as
    // opening the app would; otherwise the menu item is a one-tap way around the lock.
    val requestUnlockRemoval = rememberAppLockRequest(
        R.string.app_unlock_title,
        R.string.app_unlock_prompt,
    )

    // The now-playing card starts the player directly, which is another way into a locked
    // app: a session can outlive `pm suspend`, and the card would otherwise bring it forward
    // without asking. It goes through the same gate as an app row.
    fun openNowPlaying(): Boolean {
        val packageName = NowPlayingBus.state.value?.controller?.packageName ?: return false
        val entry = appsByKey.values.firstOrNull {
            it.kind == EntryKind.APP && it.packageName == packageName && it.userSerial == 0L
        }
        // A hidden locked app may have no row in the list, but its session still names the
        // package. The package-level answer closes the card's way around the lock.
        val locked = entry?.lockedBy(lockedApps)
            ?: isPackageLocked(lockedApps, packageName, 0L)
        fun open() {
            scope.launch {
                val revealed = withContext(Dispatchers.IO) {
                    app.appRepository.revealForLock(packageName)
                }
                if (!revealed) {
                    Toast.makeText(
                        context,
                        resources.getString(
                            R.string.app_lock_reveal_failed,
                            entry?.label ?: packageName,
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                    return@launch
                }
                if (!openNowPlayingApp(context)) {
                    withContext(Dispatchers.IO) { app.appRepository.rehideLockedApps() }
                    Toast.makeText(
                        context,
                        resources.getString(R.string.now_playing_open_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
        if (!lockLoaded ||
            (locked && (entry == null || !AppLock.isOpen(entry.key, lockTimeout)))
        ) {
            requestUnlock(entry?.label ?: packageName) { open() }
            return true
        }
        if (locked) {
            // The timeout lets it through without a prompt, but the app is still hidden:
            // it needs the same reveal before it can come forward.
            open()
            return true
        }
        return openNowPlayingApp(context)
    }

    // The camera corner is another direct start. If the app that answers it is locked, it
    // goes through the same prompt and reveal as an app row; otherwise the corner would be
    // the one-tap way around the lock.
    fun openCameraGated() {
        val target = resolveCameraIntent() ?: run { openCamera(); return }
        val packageName = context.packageManager
            .resolveActivity(target, 0)?.activityInfo?.packageName
            ?: run { startCamera(target); return }
        val entry = appsByKey.values.firstOrNull {
            it.kind == EntryKind.APP && it.packageName == packageName && it.userSerial == 0L
        }
        // A hidden locked camera has no row, but the resolver still names its package.
        val locked = entry?.lockedBy(lockedApps)
            ?: isPackageLocked(lockedApps, packageName, 0L)
        val label = entry?.label ?: packageName
        if (!lockLoaded ||
            (locked && (entry == null || !AppLock.isOpen(entry.key, lockTimeout)))
        ) {
            requestUnlock(label) {
                revealThenStartCamera(packageName, label) { startCamera(target) }
            }
            return
        }
        if (locked) {
            // The timeout let it through without a prompt, but the app is still hidden.
            revealThenStartCamera(packageName, label) { startCamera(target) }
            return
        }
        startCamera(target)
    }

    // Locking an app in the main profile asks one question beyond the lock itself: whether to
    // move it behind the private space, the only boundary Android gives a launcher without
    // root. The flow is one step at a time because every step but the last is the system's
    // own screen — creating the space, authenticating it, installing through its store, and
    // confirming the uninstall. What this launcher can do is carry the app through those
    // screens in order, and pick the flow up again when the owner comes back.
    var protectTarget by remember { mutableStateOf<AppInfo?>(null) }
    var protectStep by remember { mutableStateOf(ProtectStep.NONE) }
    var pendingLock by remember { mutableStateOf<AppInfo?>(null) }
    var pendingLockCapabilities by remember { mutableStateOf(LockCapabilities()) }

    fun protectLabel(entry: AppInfo): String =
        disguiseNames[entry.key] ?: nameOverrides[entry.key] ?: entry.label

    fun stopProtection() {
        protectTarget = null
        protectStep = ProtectStep.NONE
    }

    /** Whether the private space can be reached from here at all. */
    fun canProtect(entry: AppInfo): Boolean =
        entry.kind == EntryKind.APP && entry.packageName != context.packageName &&
            entry.userSerial == 0L && !entry.privateProfile &&
            android.os.Build.VERSION.SDK_INT >= PRIVATE_SPACE_SDK &&
            runCatching {
                context.getSystemService(android.app.role.RoleManager::class.java)
                    ?.isRoleHeld(android.app.role.RoleManager.ROLE_HOME) == true
            }.getOrDefault(false)

    /** The menu offers the action only where the flow can actually finish. */
    val privateSpaceAddAvailable = remember(context) {
        android.os.Build.VERSION.SDK_INT >= PRIVATE_SPACE_SDK &&
            runCatching {
                context.getSystemService(android.app.role.RoleManager::class.java)
                    ?.isRoleHeld(android.app.role.RoleManager.ROLE_HOME) == true
            }.getOrDefault(false)
    }

    suspend fun nextProtectStep(entry: AppInfo, from: ProtectStep): ProtectStep =
        withContext(Dispatchers.IO) {
            val space = app.appRepository.privateSpace()
            val shell = app.appRepository.shellAvailable()
            val profile = space.user?.userId
            // With a shell the profile can be read while it is locked, which is what lets a
            // sideloaded app be installed without opening the space or visiting a store.
            val installedInSpace = if (shell && profile != null) {
                app.appRepository.profileHas(entry.packageName, profile)
                    ?: app.appRepository.privateSpaceHas(entry.packageName)
            } else {
                app.appRepository.privateSpaceHas(entry.packageName)
            }
            protectStepFor(
                space = space.protectionKind,
                installedInSpace = installedInSpace,
                installedInMain = app.appRepository.mainProfileHas(entry.packageName),
                shellAvailable = shell,
                afterRemoval = from == ProtectStep.REMOVE_MAIN,
            )
        }

    // The lock's own key is dropped together with the outside copy: leaving it behind would
    // lock a later reinstall that nobody asked to lock, and it is protection for a copy that
    // no longer exists.
    suspend fun forgetOutsideLocks(entry: AppInfo) {
        app.prefs.setAppLocked(entry.key, false)
        lockedApps.filter {
            !EntryKeys.isShortcut(it) && it.substringBefore('/') == entry.packageName &&
                EntryKeys.userSerial(it) == 0L
        }.forEach { app.prefs.setAppLocked(it, false) }
        // The collector is asynchronous; make the removal durable before the process can die.
        runCatching { app.freezeManager.writeBackup() }
    }

    fun applyProtectStep(entry: AppInfo, step: ProtectStep) {
        if (protectTarget?.key != entry.key) return
        if (step == ProtectStep.DONE) {
            Toast.makeText(
                context,
                resources.getString(R.string.app_lock_space_done, protectLabel(entry)),
                Toast.LENGTH_LONG,
            ).show()
            scope.launch {
                forgetOutsideLocks(entry)
                // The guard still has the old key until it is told; without this the moved
                // app stays suspended and hidden after its lock record is gone.
                app.appRepository.onLockedAppsChanged()
                onAppsChanged()
            }
            stopProtection()
        } else if (step != ProtectStep.NONE) {
            protectStep = step
        }
    }

    fun advanceProtection(entry: AppInfo, from: ProtectStep = protectStep) {
        scope.launch { applyProtectStep(entry, nextProtectStep(entry, from)) }
    }

    fun beginProtection(entry: AppInfo) {
        protectTarget = entry
        protectStep = ProtectStep.NONE
        advanceProtection(entry)
    }

    fun startProtection(entry: AppInfo) {
        if (!canProtect(entry)) return
        // The lock list decides whether this removes protection, so nothing is moved until it
        // has answered. An empty read here would wave a locked app through.
        if (!lockLoaded) {
            Toast.makeText(context, R.string.app_lock_loading, Toast.LENGTH_SHORT).show()
            return
        }
        // Moving the outside copy into the private space drops the outside lock. That is a
        // protection change, so a locked app asks for the same credential as unlocking it.
        if (entry.lockedBy(lockedApps)) {
            if (!deviceSecure()) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_no_device_lock),
                    Toast.LENGTH_LONG,
                ).show()
                return
            }
            requestUnlockRemoval(entry.label) { beginProtection(entry) }
            return
        }
        beginProtection(entry)
    }

    fun unlockProtectionSpace(entry: AppInfo) {
        onTogglePrivateSpace()
        // The system's authentication is in front of the unlock and answers on its own time,
        // so the next step is waited for rather than read straight after the request. The
        // cap is only there so a cancelled prompt stops the loop.
        scope.launch {
            repeat(40) {
                delay(300)
                val space = withContext(Dispatchers.IO) { app.appRepository.privateSpace() }
                if (space is PrivateSpace.Unlocked) {
                    applyProtectStep(entry, nextProtectStep(entry, ProtectStep.UNLOCK))
                    return@launch
                }
                if (space is PrivateSpace.Absent) return@launch
            }
        }
    }

    fun actOnProtection(entry: AppInfo) {
        when (protectStep) {
            ProtectStep.CREATE -> {
                if (!app.appRepository.openPrivateSpaceSettings(context)) {
                    Toast.makeText(context, R.string.app_lock_space_failed, Toast.LENGTH_SHORT).show()
                }
            }
            ProtectStep.UNLOCK -> unlockProtectionSpace(entry)
            ProtectStep.INSTALL_STORE -> {
                if (!app.appRepository.openPrivateSpaceStore(context, entry.packageName)) {
                    Toast.makeText(context, R.string.app_lock_space_failed, Toast.LENGTH_SHORT).show()
                }
            }
            ProtectStep.INSTALL_AUTO -> {
                scope.launch {
                    val label = protectLabel(entry)
                    val profile = app.appRepository.privateSpaceUser()
                    if (profile == null) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.app_lock_space_install_failed, label),
                            Toast.LENGTH_LONG,
                        ).show()
                        return@launch
                    }
                    Toast.makeText(
                        context,
                        resources.getString(R.string.app_lock_space_installing, label),
                        Toast.LENGTH_SHORT,
                    ).show()
                    if (app.appRepository.installInProfile(entry.packageName, profile)) {
                        advanceProtection(entry, ProtectStep.INSTALL_AUTO)
                    } else {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.app_lock_space_install_failed, label),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
            // The shell does the removal without a second system screen when it can. Without
            // one, the system uninstaller asks its own confirmation and the flow finishes when
            // the launcher resumes; either way the private copy stays.
            ProtectStep.REMOVE_MAIN -> {
                scope.launch {
                    if (app.appRepository.removeFromMainProfile(entry.packageName)) {
                        applyProtectStep(entry, ProtectStep.DONE)
                    } else {
                        uninstallGuard.request(context, entry)
                    }
                }
            }
            ProtectStep.NONE, ProtectStep.DONE -> Unit
        }
    }

    /**
     * Applies the system layers first, and only records the lock if suspension took.
     *
     * Hiding alone is not a boundary: Settings can unhide it. A lock that says it is on but
     * was never suspended is worse than an explicit failure, so a failed suspension aborts
     * before anything is written.
     */
    fun applyLock(entry: AppInfo, capabilities: LockCapabilities) {
        scope.launch {
            val mainApp = entry.kind == EntryKind.APP && entry.userSerial == 0L &&
                !entry.privateProfile
            val previousFreeze = if (mainApp) {
                withContext(Dispatchers.IO) { app.prefs.freezeMethodsNow()[entry.freezeKey] }
            } else {
                null
            }
            suspend fun restorePreviousFreeze() {
                val method = previousFreeze ?: return
                withContext(Dispatchers.IO) {
                    app.freezeManager.addToPlan(entry, method)
                    app.freezeManager.freeze(entry)
                }
            }
            if (mainApp) {
                // The lock and the freeze list cannot both own suspend/hide, and a DISABLE
                // left by the freeze list would survive revealForLock. Detach it first; if
                // that fails, no lock record is written, so the app is never left locked in
                // a state the launcher cannot open.
                val released = withContext(Dispatchers.IO) {
                    app.freezeManager.releaseForLock(entry.packageName)
                }
                if (released != FreezeOutcome.DONE) {
                    Toast.makeText(
                        context,
                        resources.getString(
                            if (released == FreezeOutcome.NO_ACCESS) {
                                R.string.freeze_needs_access
                            } else {
                                R.string.freeze_unfreeze_failed
                            },
                            entry.label,
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                    return@launch
                }
                if (capabilities.canSuspend) {
                    val suspended = withContext(Dispatchers.IO) {
                        app.appRepository.setAppSuspended(entry.packageName) &&
                            app.appRepository.isAppSuspended(entry.packageName)
                    }
                    if (!suspended) {
                        // releaseForLock already removed the old record; put the freeze
                        // back instead of leaving the app neither locked nor frozen.
                        restorePreviousFreeze()
                        Toast.makeText(
                            context,
                            resources.getString(R.string.app_lock_system_failed, entry.label),
                            Toast.LENGTH_LONG,
                        ).show()
                        return@launch
                    }
                }
                if (capabilities.canHide) {
                    val hidden = withContext(Dispatchers.IO) {
                        app.appRepository.setAppHidden(entry.packageName) &&
                            app.appRepository.isAppHidden(entry.packageName)
                    }
                    if (!hidden) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.app_lock_hide_failed, entry.label),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
            app.prefs.setAppLocked(entry.key, true)
            val guardOk = app.appRepository.onLockedAppsChanged()
            if (capabilities.canGuard && mainApp && !guardOk) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_guard_failed),
                    Toast.LENGTH_LONG,
                ).show()
            }
            onAppsChanged()
            // The lock record is now the only way back into an app that is hidden and
            // suspended; write it out before the user can leave this screen.
            val backedUp = withContext(Dispatchers.IO) {
                runCatching { app.freezeManager.writeBackup() }.getOrDefault(false)
            }
            if (!backedUp) {
                Toast.makeText(
                    context,
                    R.string.app_lock_backup_failed,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    fun removeLock(entry: AppInfo) {
        scope.launch {
            var finished = false
            val notice = launch {
                delay(1_200)
                if (!finished) {
                    Toast.makeText(context, R.string.app_lock_unlocking, Toast.LENGTH_SHORT).show()
                }
            }
            val revealed = try {
                withContext(Dispatchers.IO) {
                    app.appRepository.revealForLock(entry.packageName, entry.userSerial)
                }
            } finally {
                finished = true
                notice.cancel()
            }
            if (!revealed) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_reveal_failed, entry.label),
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }
            // A frozen app can come back under a different launcher activity, so the stored
            // key may not be the component this row names now. Every lock for the package in
            // this profile goes, or the menu still reads as locked after unlocking.
            val stored = app.prefs.lockedAppsNow()
            // A shortcut into a locked app is covered by the app's lock. Removing the lock
            // from that row must remove the app lock too, not just a key the row never wrote.
            val keys = if (entry.kind == EntryKind.APP || entry.kind == EntryKind.SHORTCUT) {
                stored.filter {
                    !EntryKeys.isShortcut(it) &&
                        it.substringBefore('/') == entry.packageName &&
                        EntryKeys.userSerial(it) == entry.userSerial
                }.toSet() + entry.key
            } else {
                setOf(entry.key)
            }
            keys.forEach { app.prefs.setAppLocked(it, false) }
            app.appRepository.onLockedAppsChanged()
            onAppsChanged()
            withContext(Dispatchers.IO) { runCatching { app.freezeManager.writeBackup() } }
        }
    }

    fun toggleLock(entry: AppInfo) {
        // Until the store answers, the row cannot tell a lock from its absence. Doing nothing
        // for that first frame is the only answer that cannot remove a lock without asking.
        if (!lockLoaded) return
        if (entry.lockedBy(lockedApps)) {
            // A device that lost its screen lock has no credential left to ask for. Refusing
            // removal would trap the app behind a gate nobody can pass, so removing the lock
            // is the one action that stays available.
            if (!deviceSecure()) {
                removeLock(entry)
                return
            }
            requestUnlockRemoval(entry.label) { removeLock(entry) }
        } else {
            if (!deviceSecure()) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_no_device_lock),
                    Toast.LENGTH_LONG,
                ).show()
                return
            }
            scope.launch {
                // Asked here rather than from the click: this is the moment a root prompt or
                // a Shizuku grant should be picked up, not a cached answer from last week.
                val capabilities = withContext(Dispatchers.IO) {
                    app.appRepository.lockCapabilities(force = true)
                }
                if (capabilities.isFull) {
                    applyLock(entry, capabilities)
                } else {
                    pendingLockCapabilities = capabilities
                    pendingLock = entry
                }
            }
        }
    }

    /** Opens an app the lock has just been lifted for, waking it first if it is also asleep. */
    fun openUnlocked(entry: AppInfo) {
        AppLock.markOpen(entry.key)
        // A locked app that is also paused cannot start until it is un-paused, so the two are
        // lifted together: unlocking it and then doing nothing would read as broken.
        if (entry.suspended) (context.applicationContext as? DelugeApp)?.offMain {
            app.appRepository.unsuspend(entry)
        }
        // A hidden app cannot be started until the platform sees it again. It is put back
        // out of sight by the launcher on resume, not here: the app has to stay startable
        // for as long as it is on screen.
        scope.launch {
            val revealed = withContext(Dispatchers.IO) {
                app.appRepository.revealForLock(entry.packageName, entry.userSerial)
            }
            if (!revealed) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.app_lock_reveal_failed, entry.label),
                    Toast.LENGTH_LONG,
                ).show()
                return@launch
            }
            if (!actuallyLaunch(entry)) {
                // Nothing came forward, so the app must not stay revealed for the rest of
                // the timeout: put the lock's own layers back before the tap is forgotten.
                withContext(Dispatchers.IO) { app.appRepository.rehideLockedApps() }
            }
        }
    }

    fun launchEntry(entry: AppInfo): Boolean {
        // A shortcut row points into its publisher's app, so the two are gated alike.
        val enterable = entry.kind == EntryKind.APP || entry.kind == EntryKind.SHORTCUT
        // Null until the store answers: while loading, a tap is asked for credentials rather
        // than waved through, so the first frame cannot be timed to skip the lock. The gate
        // remembers an app opened a moment ago, so a second tap does not ask again.
        if (enterable && (!lockLoaded || entry.lockedBy(lockedApps)) &&
            (!lockLoaded || !AppLock.isOpen(entry.key, lockTimeout))
        ) {
            requestUnlock(entry.label) { openUnlocked(entry) }
            return true
        }
        // A locked app the timeout still lets through is still hidden: it needs the same
        // reveal as one that just asked for credentials.
        if (enterable && entry.lockedBy(lockedApps)) {
            openUnlocked(entry)
            return true
        }
        return actuallyLaunch(entry)
    }

    /**
     * A deep pull down: the launcher's panel when it is set up, the system shade otherwise.
     *
     * The panel needs no accessibility grant of its own, so on a phone where the shade pull
     * was never made to work it is also the only one of the two that answers.
     */
    fun expandShadeOrPanel() {
        val action = settings.swipeDownAction
        // The notifications keep their own two ways in; everything else runs through one
        // lookup, so a pull set to an app opens it the way any row would (#225).
        if (action == EntryKeys.NOTIFICATIONS) {
            if (notificationPanelEnabled) onNavigate("notifications") else expandShade()
        } else if (action != null) {
            when (runBuiltInGestureAction(context, action)) {
                GestureActionResult.HANDLED -> Unit
                GestureActionResult.NOT_BUILT_IN -> appsByKey[action]?.let { launchEntry(it) }
            }
        }
        // A pull told to do nothing says nothing: the gesture is the answer, not a toast.
    }

    LaunchedEffect(settings.azStripSide) { scrub.syncRestingSide(settings.azStripSide) }

    // BACK on the home screen must do nothing whatsoever.
    //
    // Without this it reaches the activity and finishes it, which is the default. A home
    // activity that finishes leaves the system to show whatever home-ish task is underneath
    // — and when the default launcher was switched *to* Deluge, the previous launcher's
    // task is still sitting there, so it comes back to the front. That looks like Deluge
    // handing control over, but it is simply this one exiting. A reboot clears the old task,
    // which is why it seemed to come and go, and why killing that launcher's process drops
    // to the system one instead.
    //
    // Registered before the handlers below so it stays the lowest priority: the dispatcher
    // runs the most recently added enabled callback first, so the overlay, edit mode and the
    // band editor all still get their turn at BACK before this swallows it.
    BackHandler(enabled = true) {}

    LaunchedEffect(appListVisible) { onAppListVisibleChange(appListVisible) }
    // Leaving the home destination entirely takes the overlay with it.
    DisposableEffect(Unit) { onDispose { onAppListVisibleChange(false) } }

    BackHandler(enabled = appListVisible) { closeAppList() }

    // Every stepper commits as it is tapped, so there is nothing to save on the way out —
    // but leaving edit mode had to be done through the Done button, and BACK simply escaped
    // to the system and left the home screen stuck in it.
    BackHandler(enabled = homeEditMode) { homeEditMode = false }

    /** The freeze list's bulk verbs, shared by the corner slot and the home long-press menu. */
    fun runFreezeAll() {
        // The same dialog the freeze screen shows. A menu or a gesture is still a deliberate
        // freeze, and skipping the load-bearing packages behind its back was a difference
        // nobody could see in the toast.
        // Every key the run will touch, not only the ones with a home screen icon: a package
        // such as System UI has no launcher entry, and a plan can still carry it.
        BrickWarningHolder.current.guardPackages(
            freezeMethods.keys,
            labelOf = { packageName ->
                appsByKey.values.firstOrNull { it.freezeKey == packageName }?.label ?: packageName
            },
        ) {
            freezeAllNow(app, context, scope, freezeMethods.keys)
        }
    }

    fun runUnfreezeAll() {
        scope.launch {
            FreezeToast.progress(context, R.string.unfreeze_working)
            val result = app.freezeManager.unfreezeAll()
            if (result.noAccess) {
                FreezeToast.result(context, resources.getString(R.string.freeze_needs_access), long = true)
            } else if (result.failed > 0) {
                FreezeToast.result(
                    context,
                    resources.getString(R.string.unfreeze_many_partial, result.done, result.failed),
                    long = true,
                )
            } else if (result.keptPermanent > 0) {
                FreezeToast.result(
                    context,
                    resources.getString(R.string.freeze_unfrozen_pinned, result.done, result.keptPermanent),
                )
            } else {
                FreezeToast.result(context, resources.getString(R.string.freeze_all_done))
            }
        }
    }

    /**
     * Runs [action], using the picked target of the slot that asked.
     *
     * All four slots — the corner button's tap, its slide up, the swipe under the favorites on
     * either side — offer the same list and run it here, so a behaviour only exists once.
     * [pickedKey] is the app or shortcut chosen for the slot, used only by
     * [CornerAction.OPEN_APP] and [CornerAction.OPEN_SHORTCUT].
     */
    fun performSlotAction(action: CornerAction, pickedKey: String? = null) {
        when (action) {
            CornerAction.OPEN_APP, CornerAction.OPEN_SHORTCUT -> {
                // The search entry is kept as a pseudo key from before there were actions.
                val key = pickedKey ?: return
                if (key == EntryKeys.SEARCH) openCornerSearch()
                else appsByKey[key]?.let { launchEntry(it) }
            }
            CornerAction.APP_LIST -> openCornerList()
            CornerAction.SEARCH -> openCornerSearch()
            // Nothing to pick first: the phone's own assistant is the target.
            CornerAction.ASSISTANT -> if (!SystemUi.startVoiceAssistant(context)) {
                Toast.makeText(context, R.string.corner_assistant_missing, Toast.LENGTH_SHORT).show()
            }
            CornerAction.CAMERA -> openCameraGated()
            CornerAction.FLASHLIGHT -> setTorchWanted(!torchOn)
            CornerAction.SHADE -> expandShade()
            CornerAction.NOTIFICATIONS -> onNavigate("notifications")
            CornerAction.LOCK -> lockOrExplain()
            // The list's own two verbs, run off the main thread by the manager: this is
            // several shell commands per app, and the button must not wait for them.
            CornerAction.FREEZE_ALL -> if (freezeUsable) {
                runFreezeAll()
            } else {
                Toast.makeText(context, R.string.freeze_needs_access, Toast.LENGTH_SHORT).show()
            }
            CornerAction.UNFREEZE_ALL -> if (freezeUsable) {
                runUnfreezeAll()
            } else {
                Toast.makeText(context, R.string.freeze_needs_access, Toast.LENGTH_SHORT).show()
            }
            CornerAction.DO_NOTHING -> Unit
        }
    }

    /** Everything the corner button's tap can do funnels through here. */
    fun performCornerAction(action: CornerAction) {
        // The button's own pick, which is the search entry when the corner was set to search.
        performSlotAction(
            action,
            if (cornerButtonIsSearch) EntryKeys.SEARCH else cornerButtonApp?.key,
        )
    }

    /** Everything the corner button's slide up can do funnels through here. */
    fun performCornerSwipeAction(action: CornerAction) {
        performSlotAction(action, cornerSwipeKey)
    }

    fun commitBand() {
        liveBand?.let { edited ->
            if (viewportHeightPx > 0) {
                onSetScrubBand(edited.topPx / viewportHeightPx, edited.heightPx / viewportHeightPx)
            }
        }
        liveBand = null
        bandEditMode = false
    }

    // A half-dragged range is abandoned, not stored: Done is the only thing that saves,
    // and a BACK that kept a range nobody asked to keep would be indistinguishable from
    // a bug.
    BackHandler(enabled = bandEditMode) { liveBand = null; bandEditMode = false }

    // Set for the length of a private space unlock that was asked to keep the list open.
    var keepListThroughPause by remember { mutableStateOf(false) }

    /**
     * An app opened from the list, however the finger asked for it.
     *
     * Tapping a row and letting go on one after sliding off the letters are the same request,
     * so they finish the same way: the list gets out of the way once the app is up, and a
     * private space the user asked to stay in is left open.
     */
    fun launchFromList(appInfo: AppInfo) {
        // A launch that never got off the ground leaves nothing to wait for, and the
        // private-space row has nothing coming to the foreground either — it changes what
        // this very list holds, so it wants the list out of the way. Unless asked to stay,
        // in which case the list is where the space's apps are about to appear.
        val stay = appInfo.kind == EntryKind.PRIVATE_SPACE && settings.stayAfterPrivateUnlock
        if (stay) {
            keepListThroughPause = true
            // A phone with no screen lock unlocks without showing anything, so no pause comes
            // to use this up. Left standing it would let the next real departure keep the list
            // open, so it lapses if the lock screen has not appeared by now.
            scope.launch {
                delay(PRIVATE_UNLOCK_PROMPT_MS)
                keepListThroughPause = false
            }
        }
        val acted = launchEntry(appInfo)
        when {
            stay -> Unit
            acted && appInfo.kind == EntryKind.APP -> closeAfterLaunch()
            else -> closeAppList()
        }
    }

    // Leaving the launcher (screen off, another app) should always drop us back to the home
    // screen rather than reopening onto the overlay.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                // The one pause we caused ourselves is let through: unlocking the private
                // space puts the system's own lock screen in front, and that is not leaving
                // the launcher. Spent as soon as we are back, so it can never excuse the next
                // real departure.
                // Used up by the pause it was set for, so it excuses that one and never a
                // later departure.
                Lifecycle.Event.ON_PAUSE ->
                    if (keepListThroughPause) keepListThroughPause = false else closeAppList(snap = true)
                Lifecycle.Event.ON_RESUME -> {
                    keepListThroughPause = false
                    // The notification-listener grant may have changed while system
                    // Settings was in front; a BACK from there resumes with no HOME
                    // intent, so the tick alone would keep yesterday's answer.
                    resumeTick++
                    // Every step of the lock-time protection flow but the last is a system
                    // screen, so coming back is exactly the moment to see whether it changed
                    // what the next step is.
                    protectTarget?.let { advanceProtection(it) }
                    // An update can leave the accessibility grant on but its binding
                    // dead; heal that silently, or nudge once if the grant is gone.
                    SystemUi.refreshAccessibilityBinding(context)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(homeIntentTick) {
        if (homeIntentTick > 0) closeAppList(snap = true)
    }

    // The gap left for the back gesture, per side. Followed from the system when automatic,
    // since it reports how far its gesture reaches on each edge and reports nothing with
    // button navigation; the set number otherwise.
    val gestureInsets = WindowInsets.systemGestures
    val layoutDirection = LocalLayoutDirection.current
    val densityNow = LocalDensity.current
    val insetLeftDp = if (settings.edgeZoneInsetAuto) {
        with(densityNow) { gestureInsets.getLeft(this, layoutDirection).toDp().value.roundToInt() }
    } else {
        settings.edgeZoneInsetDp
    }
    val insetRightDp = if (settings.edgeZoneInsetAuto) {
        with(densityNow) { gestureInsets.getRight(this, layoutDirection).toDp().value.roundToInt() }
    } else {
        settings.edgeZoneInsetDp
    }

    // How much of each side the edge zone actually takes. Controls inside an open folder are
    // kept clear of it, or the zone opens the app list instead of the control they aimed at.
    // Written as an exhaustive when rather than "anything but RIGHT": with an Off side there
    // is now a third state that takes nothing on either side, and a negated comparison would
    // have handed it a full-width zone to keep clear of.
    val zoneReachDp = maxOf(
        settings.edgeZoneWidthDp.toFloat(),
        if (settings.showAlphabet) STRIP_LETTER_REACH_DP else 0f,
    )
    val (zoneWidthStartDp, zoneWidthEndDp) = edgeZoneWidths(
        settings.edgeSide,
        zoneReachDp.roundToInt(),
        insetLeftDp,
        insetRightDp,
    )

    LaunchedEffect(settings.edgeSide, zoneReachDp, insetLeftDp, insetRightDp, view, band) {
        view.post {
            val density = view.resources.displayMetrics.density
            val insetLeftPx = (insetLeftDp * density).toInt()
            val insetRightPx = (insetRightDp * density).toInt()
            // The same width the zone itself takes: the setting is the whole reach, so the
            // exclusion covers only what is left of it past the system's own edge.
            val leftWidthPx =
                (edgeZoneWidth(zoneReachDp.dp, insetLeftDp.dp).value * density).toInt()
            val rightWidthPx =
                (edgeZoneWidth(zoneReachDp.dp, insetRightDp.dp).value * density).toInt()
            val h = view.height
            val w = view.width
            if (h > 0 && w > 0) {
                // Android's back-gesture claims the outer edges, and only honors 200dp of
                // exclusion per side — so spend it on the scrub band rather than spreading it
                // uselessly over the whole screen height.
                val capPx = (GESTURE_EXCLUSION_CAP_DP * density).toInt()
                val top = band.topPx.toInt().coerceIn(0, h)
                val bottom = band.bottomPx.toInt().coerceIn(top, h)
                // The band is usually taller than the cap, and whatever is left over stays
                // the system's: a touch there waits on the back-gesture detector before it
                // reaches us, which is the delay at the very edge. Centering what we are
                // given splits the unprotected remainder between the two ends rather than
                // leaving all of it below the halfway mark.
                val height = bottom - top
                val exTop = if (height > capPx) top + (height - capPx) / 2 else top
                val exBottom = if (height > capPx) exTop + capPx else bottom
                // Starting where the strip now starts. Excluding from the very edge while the
                // strip itself has been held inward is what made the setting do nothing: the
                // touch area moved, and the system was still being told to keep its back
                // gesture out of the pixels the setting had just handed back to it.
                val rects = buildList {
                    if (settings.edgeSide == EdgeSide.LEFT || settings.edgeSide == EdgeSide.BOTH) {
                        add(Rect(insetLeftPx, exTop, insetLeftPx + leftWidthPx, exBottom))
                    }
                    if (settings.edgeSide == EdgeSide.RIGHT || settings.edgeSide == EdgeSide.BOTH) {
                        add(Rect(w - rightWidthPx - insetRightPx, exTop, w - insetRightPx, exBottom))
                    }
                }
                ViewCompat.setSystemGestureExclusionRects(view, rects)
            }
        }
    }
    DisposableEffect(view) {
        // Settings and the other screens must get the system back-gesture back.
        onDispose { ViewCompat.setSystemGestureExclusionRects(view, emptyList()) }
    }

    // Worked out once, because two things need it: the strip itself, and the home content
    // that has to keep clear of a strip which is always there. A widget runs the full width,
    // so without this the strip simply sits on top of one.
    val stripAlwaysVisible = stripIsVisible(
        settings.azStripVisibility,
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE,
    )
    // Null while the strip is hidden, so the home content only moves when it has to.
    val visibleStripSide =
        if (stripAlwaysVisible && !homeEditMode) settings.azStripSide else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                viewportHeightPx = it.height
                viewportWidthPx = it.width
            },
    ) {
        // Hidden entirely while the list is up, so only the wallpaper sits behind it — and
        // kept composed the same way, so coming back is instant.
        // Opening answers a finger on the edge and must not lag behind it, so it snaps. Coming
        // back gets a short decelerating fade: the wallpaper is already there, so this is only
        // the icons settling in, and cutting them in on a single frame is what read as a jolt.
        val homeAlpha by animateFloatAsState(
            targetValue = if (appListVisible) 0f else 1f,
            animationSpec = if (appListVisible || snapHome) {
                snap()
            } else {
                tween(HOME_FADE_MS, easing = LinearOutSlowInEasing)
            },
            label = "homeAlpha",
        )

        // One dim for the wallpaper, belonging to neither screen and drawn under both.
        //
        // Each screen used to carry its own, which meant a handover rather than a change: on
        // the way back the list's faded out with the list while the home screen's was still
        // faded in, so a home dim of 80% and a list dim of 25% went 25 to nothing to 80. One
        // layer moving between the two values has nothing to hand over.
        val wallpaperDim by animateFloatAsState(
            targetValue = when {
                // The range is set against the wallpaper itself.
                bandEditMode -> 0f
                appListVisible -> settings.dimWallpaperAlpha
                else -> homeDim
            },
            animationSpec = if (appListVisible || snapHome) {
                snap()
            } else {
                tween(HOME_FADE_MS, easing = LinearOutSlowInEasing)
            },
            label = "wallpaperDim",
        )
        if (wallpaperDim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(settings.dimColor).copy(alpha = wallpaperDim)),
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer { alpha = homeAlpha }
                .then(
                    // Hidden, but still laid out: an AppWidgetHostView that is never placed
                    // loses its layout and comes back with its text collapsed.
                    if (appListVisible) {
                        Modifier.pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                // Setting the range takes the home screen out of the picture entirely, edit
                // layout's own controls with it. The band is judged against the wallpaper it
                // will sit on, not against the chrome it happens to overlap.
                .graphicsLayer { alpha = homeContentAlpha },
        ) {
            HomeScreen(
                homeIntentTick = homeIntentTick,
                reduceMotion = settings.reduceMotion,
                closeFolderOnLaunch = settings.closeFolderOnLaunch,
                showFavoriteIcons = settings.showFavoriteIcons,
                // Only while it would still be telling someone something they do not know.
                showEmptyHint = !settings.favoritesEverSet &&
                    settings.favoritesSource == FavoritesSource.MANUAL,
                avoidStatusBar = !settings.hideStatusBar,
                markWorkApps = settings.markWorkApps,
                textShadow = settings.textShadow,
                textShadowStrength = settings.textShadowStrength,
                compactTapArea = settings.compactTapArea,
                cornerButtonApp = cornerButtonApp,
                cornerButtonIsSearch = cornerButtonIsSearch,
                cornerPos = cornerPos,
                onSetCornerPos = { x, y ->
                    scope.launch { app.prefs.setCornerPos(portrait, x, y) }
                },
                cornerTapAction = cornerTapAction,
                cornerSwipeAction = cornerSwipeAction,
                onCornerAction = { performCornerAction(it) },
                onCornerSwipeAction = { performCornerSwipeAction(it) },
                onCornerBoundsChanged = { bounds ->
                    cornerBounds = boundsMoved(cornerBounds, bounds)
                },
                onCornerOwnershipChanged = { owned ->
                    // Only on transitions: the home drag's own start also reports false,
                    // and that must be a no-op rather than a second verdict.
                    if (owned) {
                        listOpenBeforeCorner = appListVisible
                        cornerOwnsGesture = true
                    } else if (cornerOwnsGesture) {
                        cornerOwnsGesture = false
                        // Whatever the leaked travel opened while the button owned the
                        // finger goes back: the gesture asked for the corner's action,
                        // not the list.
                        if (!listOpenBeforeCorner && appListVisible) closeAppList()
                        listOpenBeforeCorner = false
                    }
                },
                cornerSwipeBound = cornerSwipeBound,
                freezeEnabled = freezeUsable,
                freezeActions = if (freezeUsable) freezeActions else null,
                onFreezeAll = { runFreezeAll() },
                onUnfreezeAll = { runUnfreezeAll() },
                onOpenFreezeList = { onNavigate("settings/freeze") },
                favoritesReorderable = settings.favoritesSource == FavoritesSource.MANUAL,
                onKeepFavorite = if (settings.favoritesSource == FavoritesSource.FREQUENT) {
                    { appInfo: AppInfo -> scope.launch { app.prefs.setFrequentPinned(appInfo.key, true) } }
                } else {
                    null
                },
                keptFavorites = frequentPinned,
                shortcutSwipe = settings.shortcutSwipe,
                favorites = favorites,
                hiddenApps = hiddenApps,
                overlayOpen = appListVisible,
                nameOverrides = nameOverrides,
                // Before the lock list has answered, a preview is a one-tap way to the app
                // behind its content intent. Nothing is drawn until the list is known.
                notificationPreviews = if (previewWanted && lockLoaded) previews else emptyMap(),
                notificationTextSp = notificationTextSp,
                notificationColor = notificationColor,
                iconSizeDp = settings.iconSizeDp,
                labelSizeSp = settings.labelSizeSp,
                itemSpacingDp = settings.itemSpacingDp,
                sidePaddingDp = settings.sidePaddingDp,
                widgetSidePaddingDp = settings.widgetSidePaddingDp,
                widgetOffsetXDp = settings.widgetOffsetXDp,
                edgeZoneStartDp = zoneWidthStartDp,
                edgeZoneEndDp = zoneWidthEndDp,
                visibleStripSide = visibleStripSide,
                onSetSidePadding = { scope.launch { app.prefs.setSidePaddingDp(it) } },
                onSetWidgetSidePadding = { scope.launch { app.prefs.setWidgetSidePaddingDp(it) } },
                onSetWidgetOffsetX = { scope.launch { app.prefs.setWidgetOffsetXDp(it) } },
                paddings = homePaddings,
                widgetIds = widgetIds,
                homeTwoColumnPortrait = settings.homeTwoColumnPortrait,
                homeTwoColumnLandscape = settings.homeTwoColumnLandscape,
                disguiseNames = disguiseNames,
                folderDisguise = folderDisguise,
                widgetPosition = widgetPosition,
                widgetHeightDp = widgetHeightDp,
                widgetsStacked = settings.widgetsStacked,
                widgetTick = widgetTick,
                hapticFeedback = settings.hapticFeedback,
                nowPlayingEnabled = settings.nowPlayingEnabled,
                nowPlayingHeightDp = settings.nowPlayingHeightDp,
                onResizeNowPlaying = { scope.launch { app.prefs.setNowPlayingHeightDp(it) } },
                widgetActions = widgetActions,
                onLaunch = { launchEntry(it) },
                onOpenNowPlaying = { openNowPlaying() },
                // Remove means the same thing to whoever taps it either way: take this off my
                // home screen. Which list it writes to depends on which list is being shown —
                // against the computed favorites it used to edit the manual list nobody could
                // see, so the row stayed put and the menu item did nothing at all.
                onRemoveFavorite = {
                    scope.launch {
                        if (settings.favoritesSource == FavoritesSource.FREQUENT) {
                            if (it.key in frequentPinned) {
                                app.prefs.setFrequentPinned(it.key, pinned = false)
                            } else {
                                app.prefs.setFrequentExcluded(it.key, excluded = true)
                            }
                        } else {
                            app.prefs.removeFavorite(it.key)
                        }
                    }
                },
                onHideFavorite = { appInfo ->
                    scope.launch { app.prefs.setHidden(appInfo.key, true) }
                },
                onOpenFolderApp = { launchEntry(it) },
                onRenameFolder = { folder, name ->
                    // A blank name is legal: the home row then draws no label, and every other
                    // surface falls back to a generic one.
                    scope.launch { app.prefs.upsertFolder(folder.copy(name = name.trim())) }
                },
                onDeleteFolder = { folder ->
                    scope.launch {
                        // Releasing the host ids matters: left allocated, their providers keep
                        // broadcasting updates to widgets nobody can see.
                        folder.widgets.forEach { w ->
                            if (w.id > 0) runCatching { app.widgetHost.deleteAppWidgetId(w.id) }
                        }
                        app.prefs.deleteFolder(folder.id)
                    }
                },
                onRemoveFolderFromHome = if (settings.appListFolders) {
                    { folder -> scope.launch { app.prefs.removeFavorite(folderToken(folder.id)) } }
                } else {
                    null
                },
                onChangeFolderIcon = { folder -> onNavigate(iconPickerRoute(folderToken(folder.id))) },
                onResetFolderIcon = { folder -> scope.launch { app.prefs.setFolderIcon(folder.id, null) } },
                onManageFolder = { folder ->
                    onNavigate("folder/" + android.net.Uri.encode(folder.id))
                },
                onFreezeFolder = if (freezeUsable) {
                    folderFreezeAction(app, context, scope, LocalBrickWarning.current)
                } else {
                    null
                },
                onUnfreezeFolder = if (freezeUsable) {
                    { members ->
                        scope.launch {
                            val result = app.freezeManager.unfreezeMany(members)
                            val text = when {
                                result.noAccess ->
                                    resources.getString(R.string.freeze_needs_access)
                                // Every member is permanent: the run did nothing on purpose,
                                // and a tap that produces no toast reads as a broken button.
                                result.keptPermanent > 0 && result.failed == 0 ->
                                    resources.getString(
                                        R.string.freeze_unfrozen_pinned,
                                        result.done,
                                        result.keptPermanent,
                                    )
                                result.done == 0 && result.failed == 0 -> null
                                else -> buildString {
                                    append(
                                        resources.getString(
                                            R.string.freeze_folder_released,
                                            result.done,
                                        )
                                    )
                                    if (result.failed > 0) {
                                        append(" ")
                                        append(
                                            resources.getString(
                                                R.string.freeze_folder_failed,
                                                result.failed,
                                            )
                                        )
                                    }
                                }
                            }
                            if (text != null) {
                                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    null
                },
                onRemoveFromFolder = { folder, appInfo ->
                    scope.launch { app.prefs.removeAppFromFolder(folder.id, appInfo.key) }
                },
                appsByKey = appsByKey,
                onMoveToFolder = { folderPickerFor = it },
                onReorderHome = { newFavKeys, layout, newWidgetPos ->
                    scope.launch {
                        // The home screen draws only the favorites that resolve to a row, and
                        // this hands back the order of what it drew. Written as it stands, that
                        // would replace the stored list and delete every favorite that drew
                        // nothing — which is exactly what a locked private space's favorites
                        // do. Whatever drew no row goes back where it was.
                        val drawn = newFavKeys.toSet()
                        app.prefs.setFavorites(restoreConcealed(favoriteKeys, newFavKeys) { it !in drawn })
                        app.prefs.setHomeLayout(layout, newWidgetPos)
                    }
                },
                homeLayoutRaw = homeLayoutRaw,
                loneWidgetHeights = loneWidgetHeights,
                onSetLoneWidgetHeight = { id, h -> scope.launch { app.prefs.setLoneWidgetHeight(id, h) } },
                onSetWidgetLone = { id, lone -> scope.launch { app.prefs.setWidgetLone(id, lone) } },
                onBlocksChanged = { blocks ->
                    if (appListVisible || homeEditMode) return@HomeScreen
                    widgetBlocks = blocks
                },
                onCommitPadding = { slot: PaddingSlot, value: Int ->
                    scope.launch { app.prefs.setHomePadding(slot, value) }
                },
                onFavoritesBoundsChanged = { top, bottom ->
                    // Measured in window space, so a home screen still travelling under the
                    // open overlay would drag the alphabet along with it. Whatever the band
                    // was when the list opened is what it stays.
                    //
                    // Edit mode is ignored for the same reason and a better one: it lays the
                    // favorites out differently, and the strip should match where they
                    // actually sit rather than where they sit while being rearranged.
                    if (appListVisible || homeEditMode) return@HomeScreen
                    // Not the favorites' own span when that is too short to divide between
                    // the letters — see ScrubberGeometry.bandForFavorites.
                    favBounds = top to bottom
                },
                onFavoritesCleared = {
                    // Same freeze as above while the overlay or the editor owns the screen;
                    // otherwise the strip falls back to the full height until favorites return.
                    if (appListVisible || homeEditMode) return@HomeScreen
                    favBounds = null
                },
                nowPlayingHasContent = nowPlayingHasContent,
                contentColor = settings.contentColor,
                showFavoriteLabels = settings.showFavoriteLabels,
                frozenLook = settings.frozenLook,
                pinchToResize = settings.pinchToResize,
                onSetIconSize = { scope.launch { app.prefs.setIconSizeDp(it) } },
                lockedApps = lockedApps,
                onToggleLock = { entry -> toggleLock(entry) },
                onAddToPrivateSpace = if (privateSpaceAddAvailable) {
                    { entry -> startProtection(entry) }
                } else {
                    null
                },
                alignment = settings.alignment,
                iconSide = settings.iconSide,
                editMode = homeEditMode,
                onEditModeChange = { homeEditMode = it },
                onEditScrubBand = { liveBand = band; bandEditMode = true },
                centerFavorites = settings.centerFavorites,
                swipeUpOpensAppList = settings.swipeUpOpensAppList,
                onSwipeUpDrag = { total, delta ->
                    // The corner button owns the finger from its hold on: its own upward
                    // travel would otherwise open the list under its action too.
                    if (cornerOwnsGesture) return@HomeScreen
                    appListVisible = true
                    scope.launch { openAnim.snapTo(total.coerceAtMost(openDistancePx)) }
                    // Once it is all the way in the finger is usually still moving, so the
                    // rest of the drag goes to the list rather than stopping dead against it.
                    if (total > openDistancePx) {
                        swipeScrolledList = true
                        appListState.dispatchRawDelta(delta)
                    }
                },
                onSwipeUpEnd = { velocity ->
                    if (cornerOwnsGesture) return@HomeScreen
                    // A push that is not the list runs its choice and stops: none of the
                    // list-opening work below belongs to it. The list is only ever opened by
                    // this when the setting says so, so an unset action ends the gesture here.
                    if (runSwipeUpChoice(context, settings.swipeUpAction, appsByKey, ::launchEntry)) {
                        return@HomeScreen
                    }
                    if (!settings.swipeUpOpensAppList) return@HomeScreen
                    // Read now: the coroutine below runs after the animation, by which time
                    // this flag is long reset — checking it there would always see false and
                    // focus search even when the finger had been scrolling the list.
                    val scrolled = swipeScrolledList
                    swipeScrolledList = false
                    scope.launch {
                        val settled = openAnim.value > openDistancePx * 0.4f || velocity < -1200f
                        if (settled) {
                            // Asked for once the list is nearly there, not on the way: a
                            // keyboard arriving mid-animation fights the list for the same
                            // space. Nearly rather than fully, because the spring's last few
                            // pixels take most of a second, and that was the keyboard's delay.
                            val wantsSearch = settings.swipeUpOpensSearch && !scrolled
                            var asked = false
                            openAnim.animateTo(
                                targetValue = openDistancePx,
                                animationSpec = if (settings.reduceMotion) {
                                    snap()
                                } else {
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    )
                                },
                            ) {
                                if (wantsSearch && !asked && value >= openDistancePx * 0.9f) {
                                    asked = true
                                    searchFocusTick++
                                }
                            }
                            if (wantsSearch && !asked) searchFocusTick++
                        } else {
                            openAnim.animateTo(
                                0f,
                                if (settings.reduceMotion) {
                                    snap()
                                } else {
                                    tween(160, easing = FastOutLinearInEasing)
                                },
                            )
                            closeAppList()
                        }
                    }
                    // The scrolling half of this gesture was fed the drag raw, which carries
                    // no momentum of its own — so a flick that starts after the list is
                    // already moving has to have its velocity handed over explicitly, or the
                    // list stops the instant the finger leaves.
                    if (scrolled && velocity < 0f) {
                        scope.launch {
                            appListState.scroll {
                                var travelled = 0f
                                AnimationState(initialValue = 0f, initialVelocity = -velocity)
                                    .animateDecay(flingDecay) {
                                        scrollBy(value - travelled)
                                        travelled = value
                                    }
                            }
                        }
                    }
                    swipeScrolledList = false
                },
                // Any deliberate choice counts: a side set to the camera opens the camera
                // even with no app chosen for it. Opening an app is the default, so only
                // a bound key enables it on its own.
                quickLaunchEnabled = settings.quickLaunchLeft != null ||
                    settings.quickLaunchRight != null ||
                    settings.quickLaunchLeftAction != CornerAction.OPEN_APP ||
                    settings.quickLaunchRightAction != CornerAction.OPEN_APP,
                onQuickLaunch = { slot ->
                    // Same list the corner button runs: open an app, open a shortcut, the
                    // list, search, the camera, the flashlight, the shade, the lock, nothing.
                    val action = when (slot) {
                        QuickLaunchSlot.LEFT -> settings.quickLaunchLeftAction
                        QuickLaunchSlot.RIGHT -> settings.quickLaunchRightAction
                    }
                    val picked = when (slot) {
                        QuickLaunchSlot.LEFT -> settings.quickLaunchLeft
                        QuickLaunchSlot.RIGHT -> settings.quickLaunchRight
                    }
                    performSlotAction(action, picked?.key)
                },
                onPeekStatusBar = onPeekStatusBar,
                onExpandShade = { expandShadeOrPanel() },
                // Same lock as the edge strip's double tap, on bare wallpaper instead.
                onDoubleTapBackground = if (settings.doubleTapToLock) ({ lockOrExplain() }) else null,
                onManageFavorites = { onNavigate("favorites") },
                onChangeWallpaper = {
                    // The system's own picker, not one drawn here: choosing and cropping are
                    // its job, and some phones have no handler at all — which is told, not
                    // silently swallowed.
                    val started = runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_SET_WALLPAPER)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        true
                    }.getOrDefault(false)
                    if (!started) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.wallpaper_no_picker),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onSetName = { appInfo, name -> scope.launch { app.prefs.setNameOverride(appInfo.key, name) } },
                onChangeIcon = { appInfo -> onNavigate(iconPickerRoute(appInfo.key)) },
                onAppInfo = { app.appRepository.openAppInfo(it) },
                onUninstall = { uninstallGuard.request(context, it) },
                onUnpinShortcut = { app.appRepository.unpin(it) },
                onOpenSettings = { onNavigate("settings") },
            )
        }

        // Kept composed and measured even while hidden, just never placed. Not placing it
        // means it neither draws nor receives touches.
        val overlayAlpha = if (appListVisible) 1f else 0f
        Box(
            modifier = Modifier
                .graphicsLayer { alpha = overlayAlpha }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    if (appListVisible) {
                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                    } else {
                        layout(0, 0) {}
                    }
                },
        ) {
            HomeAppListOverlay(
                app = app,
                scope = scope,
                context = context,
                settings = settings,
                model = listModel,
                searchModel = searchModel,
                nameOverrides = nameOverrides,
                pinyinSort = pinyinSort,
                japaneseSort = japaneseSort,
                scrub = scrub,
                band = band,
                viewportHeightPx = viewportHeightPx,
                appListVisible = appListVisible,
                favoriteKeys = favoriteKeys,
                frequentPinned = frequentPinned,
                appsByKey = appsByKey,
                hiddenApps = hiddenApps,
                lockedApps = lockedApps,
                appTags = appTags,
                allTags = allTags,
                reservedTags = reservedTags,
                freezeActions = freezeActions,
                freezeUsable = freezeUsable,
                privateSpaceAddAvailable = privateSpaceAddAvailable,
                autoKeyboard = autoKeyboard,
                searchFocusTick = searchFocusTick,
                disguiseNames = disguiseNames,
                webSearchAvailable = webSearchAvailable,
                lastLetterToLine = lastLetterToLine,
                forceSearch = forceSearch,
                appListQuery = appListQuery,
                appListState = appListState,
                enterPullPx = openDistancePx - openAnim.value,
                uninstallGuard = uninstallGuard,
                onNavigate = onNavigate,
                onLaunchApp = { launchFromList(it) },
                onToggleLockEntry = { toggleLock(it) },
                onStartProtection = { startProtection(it) },
                onCloseAppList = { closeAppList() },
                onPickFolderTarget = { folderPickerFor = it },
                onSearchRequest = {
                    forceSearch = true
                    appListQuery = ""
                    searchFocusTick++
                },
                onSearchBounds = { appListSearchBounds = it },
                onQueryChange = { appListQuery = it },
            )
        }

        // The band editor draws no letters of its own: the strip is what shows the range
        // being dragged, so it is given whether or not the always-on setting asked for it.
        // Edit layout is the other way round — its own controls sit where the strip does, and
        // the two were drawn on top of each other.
        // Sideways the strip is worth the room it takes; upright the same setting can be too
        // much, so a phone in a car mount can have it there without carrying it everywhere.
        // One computation for the idle strip, the band editor and the touch zones alike:
        // every reader of the strip's letters must count the same cells.
        val stripLettersNow = listModel.stripLetters(settings.showSettingsRow)
        IdleStrips(
            appListVisible = appListVisible,
            bandEditMode = bandEditMode,
            homeEditMode = homeEditMode,
            stripAlwaysVisible = stripAlwaysVisible,
            stripSide = settings.azStripSide,
            letters = stripLettersNow,
            band = band,
            style = settings.scrubStyle,
            ripple = settings.rippleParams,
            contentColor = settings.contentColor,
            cornerBounds = cornerBounds,
            cornerButtonOnScreen = cornerButtonOnScreen,
            viewportWidthPx = viewportWidthPx,
            viewportHeightPx = viewportHeightPx,
            stripMarginPx = stripMarginPx,
        )

        // Only ever on a home screen that is being looked at, and never over the app list:
        // this is the one card that asks for something the user has to leave the screen to
        // do, so it waits until they are actually here.
        if (showDefaultPrompt && !appListVisible && !homeEditMode && !bandEditMode) {
            DefaultLauncherPrompt(
                onSetDefault = onOpenHomeSettings,
                onDismiss = onDismissDefaultPrompt,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(topBarInsets.only(WindowInsetsSides.Top))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        if (showWelcome) {
            WelcomeDialog(onDismiss = onWelcomeDismissed)
        }

        protectTarget?.let { target ->
            PrivateSpaceProtectDialog(
                step = protectStep,
                appLabel = protectLabel(target),
                onAction = { actOnProtection(target) },
                onDismiss = { stopProtection() },
            )
        }

        pendingLock?.let { target ->
            LockCapabilityDialog(
                appLabel = nameOverrides[target.key] ?: target.label,
                capabilities = pendingLockCapabilities,
                onDismiss = {
                    pendingLock = null
                    pendingLockCapabilities = LockCapabilities()
                },
                onConfirm = {
                    pendingLock = null
                    applyLock(target, pendingLockCapabilities)
                },
            )
        }

        folderPickerFor?.let { target ->
            FolderPickerDialog(
                appLabel = nameOverrides[target.key] ?: target.label,
                folders = folders,
                // The rows this launcher can actually draw, which is what the home screen's
                // own badge counts. A folder's stored keys include whatever a locked private
                // space is hiding.
                memberCount = { folder -> folder.apps.count { it in appsByKey } },
                onPickFolder = { folder ->
                    scope.launch { app.prefs.addAppToFolder(folder.id, target.key) }
                    folderPickerFor = null
                },
                onCreateFolder = { name ->
                    scope.launch {
                        val folder = Folder(
                            id = System.currentTimeMillis().toString(36),
                            name = name,
                            apps = listOf(target.key),
                        )
                        app.prefs.upsertFolder(folder)
                        // Drop the app's own row and give the folder one in its place.
                        app.prefs.removeFavorite(target.key)
                        app.prefs.addFavorite(folderToken(folder.id))
                    }
                    folderPickerFor = null
                },
                onDismiss = { folderPickerFor = null },
            )
        }

        if (bandEditMode) {
            BandEditOverlay(
                band = liveBand ?: band,
                side = scrub.side,
                viewportHeightPx = viewportHeightPx,
                letters = stripLettersNow,
                onBandChange = { liveBand = it },
                // Stays open rather than exiting: dropping the stored range hands the
                // strip back to the favorites, and the point of a reset is watching it land
                // there. Done then leaves without storing anything, since there is nothing
                // being edited any more.
                onReset = { liveBand = null; onClearScrubBand() },
                onDone = { commitBand() },
            )
        }

        // Edge zones sit on top of everything, so one unbroken touch opens the list and then
        // scrubs it as the finger moves. Kept out of this body, which already sits at the JVM's
        // 64 KB method limit.
        if (!homeEditMode && !bandEditMode && appListQuery.isEmpty()) {
            HomeEdgeZones(
                app = app,
                settings = settings,
                letters = stripLettersNow,
                band = band,
                appListVisible = appListVisible,
                cornerBounds = cornerBounds,
                appListSearchBounds = appListSearchBounds,
                insetLeftDp = insetLeftDp,
                insetRightDp = insetRightDp,
                scrub = scrub,
                onReleaseToLaunch = { key -> appsByKey[key]?.let { launchFromList(it) } },
                onDismiss = { closeAppList() },
                onOpen = {
                    appListVisible = true
                    // Opened by touching the edge, so there is nothing to animate in.
                    scope.launch { openAnim.snapTo(openDistancePx) }
                },
                onLock = { lockOrExplain() },
            )
        }
    }
}

/**
 * The invisible edge zones: one unbroken touch opens the app list and then scrubs it.
 *
 * Lifted out of [HomeRoute] for the same reason as [buildFreezeActions]: that composable is
 * already at the JVM's 64 KB method limit, and one more inline call site pushed it over.
 */
@Composable
private fun BoxScope.HomeEdgeZones(
    app: DelugeApp,
    settings: HomeSettings,
    letters: List<String>,
    band: ScrubBand,
    appListVisible: Boolean,
    cornerBounds: androidx.compose.ui.geometry.Rect?,
    appListSearchBounds: androidx.compose.ui.geometry.Rect?,
    insetLeftDp: Int,
    insetRightDp: Int,
    scrub: ScrubState,
    /** Opens the app a finger was let go on after sliding off the letters (#175). */
    onReleaseToLaunch: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onLock: () -> Unit,
) {
    val sides = remember(settings.edgeSide) {
        when (settings.edgeSide) {
            EdgeSide.LEFT -> listOf(EdgeSide.LEFT)
            EdgeSide.RIGHT -> listOf(EdgeSide.RIGHT)
            EdgeSide.BOTH -> listOf(EdgeSide.LEFT, EdgeSide.RIGHT)
            // Off: no zone on either side. The home A-Z strip below is unaffected
            // and keeps showing — the setting is about the touch area, not the art.
            EdgeSide.NONE -> emptyList()
        }
    }
    // The same bottom slice HomeScreen reserves for quick-launch and swipe-up, so a
    // diagonal swipe starting in it is never claimed by the edge zone first.
    val quickLaunchEnabled = settings.quickLaunchLeft != null || settings.quickLaunchRight != null
    val bottomKeepOutDp = with(LocalDensity.current) {
        if (quickLaunchEnabled) (LocalView.current.height * QUICK_LAUNCH_BOTTOM_FRACTION).toDp() else 0.dp
    }
    val zoneReachDp = maxOf(
        settings.edgeZoneWidthDp.toFloat(),
        if (settings.showAlphabet) STRIP_LETTER_REACH_DP else 0f,
    )
    sides.forEach { side ->
        EdgeTouchZone(
            side = side,
            widthDp = zoneReachDp.dp,
            insetDp = (if (side == EdgeSide.LEFT) insetLeftDp else insetRightDp).dp,
            letters = letters,
            // The true band, never the idle strip's shortened one: the app list's
            // strip — the one on screen while a finger is on this zone — draws the
            // letters over exactly this, so the letter under the fingertip is the
            // one that lights.
            band = band,
            bandOnly = settings.edgeZoneBandOnly,
            bottomKeepOut = bottomKeepOutDp,
            widgets = app.hostedWidgets,
            holdScroll = settings.holdScroll,
            followPastEnds = settings.stripFollowsPastEnds,
            releaseToLaunch = settings.releaseToLaunch,
            onReleaseToLaunch = onReleaseToLaunch,
            hapticFeedback = settings.hapticFeedback,
            state = scrub,
            listOpen = appListVisible,
            // The corner button's rect in root pixels: a press starting inside it
            // belongs to the button, so the zone lets it through untouched. With the
            // list open, the button is the list's own search button instead.
            exclusion = if (appListVisible) appListSearchBounds else cornerBounds,
            onDismiss = onDismiss,
            onOpen = onOpen,
            onDoubleTap = if (settings.doubleTapToLock) ({ onLock() }) else null,
            // Aligned to the top when it is confined, because the offset that puts it
            // against the band is measured from there. Centred, it would be placed by
            // half the leftover height and then pushed down again by the whole of the
            // band's top.
            modifier = Modifier.align(
                when {
                    settings.edgeZoneBandOnly && side == EdgeSide.LEFT -> AbsoluteTopLeft
                    settings.edgeZoneBandOnly -> AbsoluteTopRight
                    side == EdgeSide.LEFT -> AbsoluteCenterLeft
                    else -> AbsoluteCenterRight
                }
            ),
        )
    }
}


private fun iconPickerRoute(key: String) = "iconpicker/" + Uri.encode(key)

/**
 * The always-on strip on the home screen: one letter column, or two when the owner asked for
 * both sides. Kept out of HomeRoute's own body — that function is already close to the JVM's
 * 64 KB method limit, and the strip's argument list is not worth the room.
 */
@Composable
private fun HomeAppListOverlay(
    app: DelugeApp,
    scope: CoroutineScope,
    context: Context,
    settings: HomeSettings,
    model: AppListModel,
    searchModel: AppListModel,
    nameOverrides: Map<String, String>,
    pinyinSort: Boolean,
    japaneseSort: Boolean,
    scrub: ScrubState,
    band: ScrubBand,
    viewportHeightPx: Int,
    appListVisible: Boolean,
    favoriteKeys: List<String>,
    frequentPinned: Set<String>,
    appsByKey: Map<String, AppInfo>,
    hiddenApps: Set<String>,
    lockedApps: Set<String>,
    appTags: Map<String, Set<String>>,
    allTags: List<String>,
    reservedTags: Set<String>,
    freezeActions: FreezeActions,
    freezeUsable: Boolean,
    privateSpaceAddAvailable: Boolean,
    autoKeyboard: Boolean,
    searchFocusTick: Int,
    disguiseNames: Map<String, String>,
    webSearchAvailable: Boolean,
    lastLetterToLine: Boolean,
    forceSearch: Boolean,
    appListQuery: String,
    appListState: LazyListState,
    enterPullPx: Float,
    uninstallGuard: UninstallGuard,
    onNavigate: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onToggleLockEntry: (AppInfo) -> Unit,
    onStartProtection: (AppInfo) -> Unit,
    onCloseAppList: () -> Unit,
    onPickFolderTarget: (AppInfo) -> Unit,
    onSearchRequest: () -> Unit,
    onSearchBounds: (androidx.compose.ui.geometry.Rect?) -> Unit,
    onQueryChange: (String) -> Unit,
) {
    AppListScreen(
        model = model,
        nameOverrides = nameOverrides,
        englishName = { app.appRepository.englishLabel(it) },
        pinyinSort = pinyinSort,
        japaneseSort = japaneseSort,
        isRenamed = { it.key in nameOverrides },
        scrub = scrub,
        iconSizeDp = settings.iconSizeDp,
        labelSizeSp = settings.labelSizeSp,
        band = band,
        viewportHeightPx = viewportHeightPx,
        visible = appListVisible,
        favoriteKeys = remember(favoriteKeys, frequentPinned, settings.favoritesSource) {
            if (settings.favoritesSource == FavoritesSource.FREQUENT) frequentPinned else favoriteKeys.toSet()
        },
        onOpenFolder = { folder -> onNavigate("folder/" + android.net.Uri.encode(folder.id)) },
        foldersOnHome = remember(favoriteKeys) {
            favoriteKeys.mapNotNull { folderIdFromToken(it) }.toSet()
        },
        onAddFolderToHome = { folder ->
            scope.launch { app.prefs.addFavorite(folderToken(folder.id)) }
        },
        onRemoveFolderFromHome = { folder ->
            scope.launch { app.prefs.removeFavorite(folderToken(folder.id)) }
        },
        onDeleteFolder = { folder ->
            scope.launch {
                folder.widgets.forEach { w ->
                    if (w.id > 0) runCatching { app.widgetHost.deleteAppWidgetId(w.id) }
                }
                app.prefs.removeFavorite(folderToken(folder.id))
                app.prefs.deleteFolder(folder.id)
            }
        },
        appsByKey = appsByKey,
        onLaunch = onLaunchApp,
        onSetFavorite = { appInfo, add ->
            scope.launch {
                if (settings.favoritesSource == FavoritesSource.FREQUENT) {
                    app.prefs.setFrequentPinned(appInfo.key, add)
                } else if (add) {
                    app.prefs.addFavorite(appInfo.key)
                } else {
                    app.prefs.removeFavorite(appInfo.key)
                }
            }
        },
        onSetName = { appInfo, name -> scope.launch { app.prefs.setNameOverride(appInfo.key, name) } },
        onChangeIcon = { appInfo ->
            onCloseAppList()
            onNavigate(iconPickerRoute(appInfo.key))
        },
        onAppInfo = { app.appRepository.openAppInfo(it) },
        onUninstall = { onCloseAppList(); uninstallGuard.request(context, it) },
        onUnpinShortcut = { appInfo -> onCloseAppList(); app.appRepository.unpin(appInfo) },
        onHideApp = { appInfo, hide -> scope.launch { app.prefs.setHidden(appInfo.key, hide) } },
        hiddenApps = hiddenApps,
        onMoveToFolder = { appInfo -> onCloseAppList(); onPickFolderTarget(appInfo) },
        onOpenSettings = { onCloseAppList(); onNavigate("settings") },
        onDismiss = { onCloseAppList() },
        contentColor = settings.contentColor,
        showAlphabet = settings.showAlphabet,
        azStripSide = settings.azStripSide,
        scrubStyle = settings.scrubStyle,
        scrubBubbleShape = settings.scrubBubbleShape,
        rippleParams = settings.rippleParams,
        statusBarHidden = settings.hideStatusBarAppList,
        searchModel = searchModel,
        frozenLook = settings.frozenLook,
        reduceMotion = settings.reduceMotion,
        lockedApps = lockedApps,
        onToggleLock = onToggleLockEntry,
        onAddToPrivateSpace = if (privateSpaceAddAvailable) {
            onStartProtection
        } else {
            null
        },
        freezeActions = if (freezeUsable) freezeActions else null,
        appTags = appTags,
        allTags = allTags,
        reservedTags = reservedTags,
        onAddTags = { apps, tags ->
            scope.launch {
                val clean = tags.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                val current = app.prefs.appTags.first()
                val next = HashMap(current)
                apps.forEach { a ->
                    if (clean.isEmpty()) next.remove(a.key) else next[a.key] = clean
                }
                app.prefs.setAllAppTags(next)
            }
        },
        shortcutSwipe = settings.shortcutSwipe,
        favoritesEditable = true,
        showSettingsRow = settings.showSettingsRow,
        autoKeyboard = autoKeyboard,
        searchFocusTick = searchFocusTick,
        holdScrollSpeed = settings.holdScrollSpeed,
        dimOthers = settings.dimOthersScrubbing,
        markWorkApps = settings.markWorkApps,
        disguiseNames = disguiseNames,
        listTwoColumnPortrait = settings.listTwoColumnPortrait,
        listTwoColumnLandscape = settings.listTwoColumnLandscape,
        textShadow = settings.textShadow,
        textShadowStrength = settings.textShadowStrength,
        webSearchFallback = settings.webSearchFallback && webSearchAvailable,
        onWebSearch = { term ->
            val intent = Intent(Intent.ACTION_WEB_SEARCH)
                .putExtra(SearchManager.QUERY, term)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
            onCloseAppList()
        },
        lastLetterToLine = lastLetterToLine,
        searchEnabled = settings.appListSearch || forceSearch,
        searchAtBottom = settings.appListSearchBottom,
        onSearchRequest = onSearchRequest,
        onCornerButtonPositioned = onSearchBounds,
        sectionTopPercent = settings.sectionTopPercent,
        listState = appListState,
        enterPullPx = enterPullPx,
        query = appListQuery,
        onQueryChange = onQueryChange,
        alignment = settings.appListAlignment,
        iconSide = settings.iconSide,
    )
}


@Composable
private fun BoxScope.IdleStrips(
    appListVisible: Boolean,
    bandEditMode: Boolean,
    homeEditMode: Boolean,
    stripAlwaysVisible: Boolean,
    stripSide: AzStripSide,
    letters: List<String>,
    band: ScrubBand,
    style: ScrubStyle,
    ripple: RippleParams,
    contentColor: Color,
    cornerBounds: androidx.compose.ui.geometry.Rect?,
    cornerButtonOnScreen: Boolean,
    viewportWidthPx: Int,
    viewportHeightPx: Int,
    stripMarginPx: Float,
) {
    // Decided here rather than in HomeRoute, whose own method body is at the JVM size limit.
    val show = when {
        appListVisible -> false
        bandEditMode -> true
        homeEditMode -> false
        else -> stripAlwaysVisible
    }
    if (!show) return
    // One span per side: a corner button only has to be kept clear of the strip that shares
    // its half of the screen, so both answers are worked out once here.
    fun covered(onLeft: Boolean) = ScrubberGeometry.coveredSpan(
        band = band,
        buttonTopPx = cornerBounds?.top ?: 0f,
        buttonBottomPx = cornerBounds?.bottom ?: 0f,
        buttonCenterX = cornerBounds?.center?.x ?: 0f,
        buttonOnScreen = cornerButtonOnScreen && cornerBounds != null,
        viewportWidthPx = viewportWidthPx,
        viewportHeightPx = viewportHeightPx,
        stripOnLeft = onLeft,
        marginPx = stripMarginPx,
    )
    val coveredLeftPx = remember(band, cornerBounds, cornerButtonOnScreen, viewportWidthPx, viewportHeightPx) {
        covered(true)
    }
    val coveredRightPx = remember(band, cornerBounds, cornerButtonOnScreen, viewportWidthPx, viewportHeightPx) {
        covered(false)
    }
    val sides = when (stripSide) {
        AzStripSide.LEFT -> listOf(EdgeSide.LEFT)
        AzStripSide.RIGHT -> listOf(EdgeSide.RIGHT)
        AzStripSide.BOTH -> listOf(EdgeSide.LEFT, EdgeSide.RIGHT)
    }
    sides.forEach { side ->
        EdgeScrubber(
            letters = letters,
            scrubY = { null },
            pullPx = { 0f },
            band = band,
            coveredPx = if (side == EdgeSide.LEFT) coveredLeftPx else coveredRightPx,
            side = side,
            style = style,
            ripple = ripple,
            color = contentColor,
            modifier = Modifier.align(
                if (side == EdgeSide.LEFT) AbsoluteCenterLeft else AbsoluteCenterRight
            ),
        )
    }
}

/**
 * Where folders listed among the apps go (#178), and whether their apps leave the alphabet
 * (#176). Grouped because HomeSettings is at the size a data class constructor still resolves.
 */
@Immutable
data class FolderListOptions(
    /** Whether all the folders sit together under a heading of their own above the letters. */
    val atTop: Boolean = false,
    /** Whether an app inside a listed folder is left out from under its own letter. */
    val hideApps: Boolean = false,
)

/** Display and behavior settings the home destination reads, grouped so they travel as one. */
@Immutable
data class HomeSettings(
    val iconSizeDp: Int,
    val labelSizeSp: Int,
    val itemSpacingDp: Int,
    val sidePaddingDp: Int,
    val nowPlayingHeightDp: Int,
    val nowPlayingEnabled: Boolean,
    val edgeSide: EdgeSide,
    val scrubStyle: ScrubStyle,
    val scrubBubbleShape: ScrubBubbleShape,
    val rippleParams: RippleParams,
    val widgetsStacked: Boolean,
    val azStripVisibility: AzStripVisibility,
    val azStripSide: AzStripSide,
    val shortcutSwipe: ShortcutSwipe,
    val showAlphabet: Boolean,
    val alignment: HomeAlignment,
    val appListAlignment: HomeAlignment,
    val iconSide: IconSide,
    val widgetSidePaddingDp: Int,
    val widgetOffsetXDp: Int,
    val edgeZoneWidthDp: Int,
    val swipeUpOpensAppList: Boolean,
    /** What swiping up does besides the list (#194), and what swiping down does at all (#225). */
    val swipeUpAction: String? = null,
    val swipeDownAction: String? = EntryKeys.NOTIFICATIONS,
    val appListSearch: Boolean,
    val appListSearchBottom: Boolean,
    val sectionTopPercent: Int,
    val closeFolderOnLaunch: Boolean,
    val showListHeaders: Boolean,
    val showSettingsRow: Boolean,
    /** Whether folders stand in the A-Z list by their own names. */
    val appListFolders: Boolean,
    /** Where those folders sit, and whether their apps stay under their own letters. */
    val folderList: FolderListOptions = FolderListOptions(),
    /** Whether letting go on an app after sliding off the letters opens it. */
    val releaseToLaunch: Boolean = false,
    val showFavoriteIcons: Boolean,
    val favoritesEverSet: Boolean,
    val edgeZoneBandOnly: Boolean,
    val holdScroll: Boolean,
    val stripFollowsPastEnds: Boolean,
    val holdScrollSpeed: Int,
    val dimOthersScrubbing: Boolean,
    val markWorkApps: Boolean,
    val textShadow: Boolean,
    val textShadowStrength: Int,
    val compactTapArea: Boolean,
    val privateSpaceSection: Boolean,
    val recentSection: Boolean,
    val recentSectionCount: Int,
    val edgeZoneInsetDp: Int,
    val edgeZoneInsetAuto: Boolean,
    val stayAfterPrivateUnlock: Boolean,
    val webSearchFallback: Boolean,
    val swipeUpOpensSearch: Boolean,
    val favoritesSource: FavoritesSource,
    val appListSearchHidden: Boolean,
    val hideStatusBarAppList: Boolean,
    /** Whether the status bar is hidden on the home screen, so the content can clear it. */
    val hideStatusBar: Boolean,
    val sortByUsage: Boolean,
    val quickLaunchLeft: AppInfo?,
    val quickLaunchRight: AppInfo?,
    /** What a swipe under the favorites does, per side. Same list the button offers. */
    val quickLaunchLeftAction: CornerAction,
    val quickLaunchRightAction: CornerAction,
    /** Place the favorites by measurement, until the user sets a padding of their own. */
    val centerFavorites: Boolean,
    val dimWallpaperAlpha: Float,
    val dimHomeAlpha: Float,
    val dimColor: Int,
    val hapticFeedback: HapticFeedback,
    val showFavoriteLabels: Boolean,
    val doubleTapToLock: Boolean,
    val contentColor: Color,
    /** Whether a paused (suspended) app is shown greyed out. */
    val frozenLook: FrozenLook,
    /** Whether a two-finger pinch on the home screen resizes the icons. */
    val pinchToResize: Boolean,
    /** Whether the launcher's own transitions are skipped. */
    val reduceMotion: Boolean,
    /** Two favorites per home row, upright and sideways separately. */
    val homeTwoColumnPortrait: Boolean,
    val homeTwoColumnLandscape: Boolean,
    /** Two apps per list row, upright and sideways separately. */
    val listTwoColumnPortrait: Boolean,
    val listTwoColumnLandscape: Boolean,
)

/** How long a private space unlock has to put the system's lock screen up before giving up. */
private const val PRIVATE_UNLOCK_PROMPT_MS = 1500L


/** Freezes the whole list and reports the run; the caller has already asked if it had to. */
private fun freezeAllNow(
    app: DelugeApp,
    context: Context,
    scope: CoroutineScope,
    confirmed: Set<String>,
) {
    scope.launch {
        FreezeToast.progress(context, R.string.freeze_working)
        val result = app.freezeManager.freezeAll(confirmed = confirmed)
        if (result.noAccess) {
            FreezeToast.result(context, context.getString(R.string.freeze_needs_access), long = true)
        } else if (result.failed > 0) {
            FreezeToast.result(
                context,
                context.getString(R.string.freeze_many_partial, result.done, result.failed),
                long = true,
            )
        } else {
            FreezeToast.result(context, context.getString(R.string.freeze_many_done, result.done))
        }
    }
}

/**
 * The folder's freeze button, warning first when a member is one the phone cannot lose.
 *
 * Built here rather than inline: HomeRoute is at the JVM's method size limit, and a lambda
 * written in its body costs it bytes while a call to this does not.
 */
private fun folderFreezeAction(
    app: DelugeApp,
    context: Context,
    scope: CoroutineScope,
    brickWarning: BrickWarning,
): (List<AppInfo>) -> Unit = { members ->
    // The warning names what this run will actually freeze. A folder can hold Settings without
    // it being on the list; the run leaves it alone, so warning about it describes a freeze that
    // never happens. The plan is read here, where the button is pressed, rather than where the
    // menu was drawn: a backup imported between the two would otherwise be warned about by a
    // list the run no longer uses.
    scope.launch {
        val plan = app.prefs.freezeMethodsNow()
        brickWarning.guard(FreezeSelection.listedMembers(members, plan)) {
            freezeFolderNow(app, context, scope, members)
        }
    }
}

/** Freezes a folder's members and says what actually happened, one toast for the run. */
private fun freezeFolderNow(
    app: DelugeApp,
    context: Context,
    scope: CoroutineScope,
    members: List<AppInfo>,
) {
    scope.launch {
        val result = app.freezeManager.freezeMany(members)
        // Built as parts rather than one string with clauses appended: a
        // folder can now report a count of zero frozen, and "0 apps
        // frozen 3 apps left alone" is a sentence nobody wants to read.
        // Whatever actually happened is what gets said.
        val parts = buildList {
            if (result.done > 0) {
                add(
                    context.getString(
                        R.string.freeze_folder_done,
                        result.done,
                    )
                )
            }
            if (result.failed > 0) {
                add(
                    context.getString(
                        R.string.freeze_folder_failed,
                        result.failed,
                    )
                )
            }
            // Apps the list does not carry are left alone on purpose; not
            // saying so reads as a folder that silently froze nothing.
            if (result.skipped > 0) {
                add(
                    context.getString(
                        R.string.freeze_folder_skipped,
                        result.skipped,
                    )
                )
            }
        }
        val text = if (result.noAccess) {
            context.getString(R.string.freeze_needs_access)
        } else {
            parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
        }
        if (text != null) {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }
}





/** The favorites' band, worked out each time the inputs change rather than stored. */
private fun favBandFor(
    bounds: Pair<Float, Float>?,
    viewportPx: Int,
    minHeightPx: Float,
    widgetBlocks: List<Pair<Float, Float>> = emptyList(),
    clearOfWidgets: Boolean = false,
): ScrubBand? = bounds?.let { (top, bottom) ->
    val window = if (clearOfWidgets && widgetBlocks.isNotEmpty()) {
        val inside = widgetBlocks.filter { it.second > top && it.first < bottom }.sortedBy { it.first }
        var cursor = top
        var bestStart = top
        var bestEnd = bottom
        var best = 0f
        for (block in inside + listOf(bottom to bottom)) {
            val gapEnd = block.first.coerceAtMost(bottom)
            if (gapEnd - cursor > best) {
                best = gapEnd - cursor
                bestStart = cursor
                bestEnd = gapEnd
            }
            if (block.second > cursor) cursor = block.second
        }
        bestStart to bestEnd
    } else {
        0f to viewportPx.toFloat()
    }
    ScrubberGeometry.bandForFavorites(
        topPx = top,
        bottomPx = bottom,
        viewportPx = viewportPx.toFloat(),
        minHeightPx = minHeightPx,
        ceilingPx = window.first,
        floorPx = window.second,
    )
}

/**
 * The freeze-list answers a row menu offers.
 *
 * Lifted out of [HomeRoute] because that composable is already at the JVM's method size
 * limit: the menu lambdas alone were enough to push the class file over it.
 */
private fun buildFreezeActions(
    app: DelugeApp,
    context: Context,
    scope: CoroutineScope,
    freezeMethods: Map<String, FreezeMethod>,
    installedFreezeKeys: Set<String>,
    freezeStatus: FreezeStatus,
): FreezeActions {
    fun fail(res: Int, label: String) {
        Toast.makeText(context, context.getString(res, label), Toast.LENGTH_SHORT).show()
    }
    fun outcome(result: FreezeOutcome, label: String, failed: Int) {
        when (result) {
            FreezeOutcome.DONE -> Unit
            FreezeOutcome.NO_ACCESS -> Toast.makeText(
                context, context.getString(R.string.freeze_needs_access), Toast.LENGTH_LONG,
            ).show()
            FreezeOutcome.SYSTEM_APPS_OFF -> Toast.makeText(
                context, context.getString(R.string.freeze_system_off_blocked), Toast.LENGTH_LONG,
            ).show()
            FreezeOutcome.PROTECTED -> Toast.makeText(
                context, context.getString(R.string.freeze_protected, label), Toast.LENGTH_LONG,
            ).show()
            else -> fail(failed, label)
        }
    }
    return FreezeActions(
        add = { target, method ->
            scope.launch {
                val message = when (app.freezeManager.addToPlan(target, method)) {
                    FreezeOutcome.SYSTEM_APPS_OFF ->
                        context.getString(R.string.freeze_system_off_blocked)
                    FreezeOutcome.PROTECTED ->
                        context.getString(R.string.freeze_protected, target.label)
                    else -> null
                }
                if (message != null) {
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        },
        freezeNow = { target ->
            scope.launch {
                outcome(
                    app.freezeManager.freeze(target),
                    target.label,
                    R.string.freeze_failed,
                )
            }
        },
        unfreeze = { target ->
            scope.launch {
                outcome(
                    app.freezeManager.unfreeze(target),
                    target.label,
                    R.string.freeze_unfreeze_failed,
                )
            }
        },
        remove = { target ->
            scope.launch {
                outcome(
                    app.freezeManager.removeFromPlan(target),
                    target.label,
                    R.string.freeze_unfreeze_failed,
                )
            }
        },
        methodCounts = freezeMethods
            .filterKeys { it in installedFreezeKeys }
            .values
            .groupingBy { it }
            .eachCount(),
        supports = { method, serial -> freezeStatus.offered(method, serial) },
    )
}

/**
 * The model the app list draws from, and the one a search needs when apps are left out of it.
 *
 * A composable of its own because HomeRoute is at the edge of what one method may hold, and
 * grouping, sorting and flattening every installed app is the biggest thing in it.
 */
@Composable
private fun rememberAppListModels(
    app: DelugeApp,
    appsByKey: Map<String, AppInfo>,
    hiddenApps: Set<String>,
    nameOverrides: Map<String, String>,
    disguiseNames: Map<String, String>,
    launchCounts: Map<String, Int>,
    sortByUsage: Boolean,
    showHeaders: Boolean,
    tagSections: List<Pair<String, List<AppInfo>>>,
    folders: List<Folder>,
    showFolders: Boolean,
    foldersSectionLabel: String?,
    hideFolderApps: Boolean,
    includeHiddenInSearch: Boolean,
    privateSectionLabel: String?,
    recentSectionArg: Pair<String, Int>?,
    unnamedFolderLabel: String,
    pinyinSort: Boolean,
    japaneseSort: Boolean,
): Pair<AppListModel, AppListModel?> {
    // Empty unless the sort is on, so an ordinary launch doesn't rebuild the whole list.
    val counts = if (sortByUsage) launchCounts else emptyMap()
    val name: (AppInfo) -> String = { disguiseNames[it.key] ?: nameOverrides[it.key] ?: it.label }
    val separateSearch = includeHiddenInSearch || hideFolderApps

    val listModel by produceState(
        initialValue = AppListModel(emptyList(), emptyList()),
        appsByKey,
        hiddenApps,
        nameOverrides,
        counts,
        showHeaders,
        japaneseSort,
        tagSections,
        folders,
        showFolders,
        foldersSectionLabel,
        hideFolderApps,
    ) {
        val apps = appsByKey.values.toList()
        value = withContext(Dispatchers.Default) {
            buildAppListModel(
                apps,
                hiddenApps,
                name,
                counts,
                englishName = { app.appRepository.englishLabel(it) },
                pinyin = pinyinSort,
                japanese = japaneseSort,
                showHeaders = showHeaders,
                renamed = { it.key in nameOverrides },
                privateSectionLabel = privateSectionLabel,
                recentSection = recentSectionArg,
                tagSections = tagSections,
                folders = folders,
                showFolders = showFolders,
                unnamedFolder = unnamedFolderLabel,
                foldersSection = foldersSectionLabel,
                hideFolderApps = hideFolderApps,
            )
        }
    }

    val searchModel by produceState<AppListModel?>(
        initialValue = null,
        appsByKey,
        nameOverrides,
        includeHiddenInSearch,
        hideFolderApps,
        counts,
        showHeaders,
        japaneseSort,
    ) {
        val apps = appsByKey.values.toList()
        value = if (!separateSearch) {
            null
        } else {
            withContext(Dispatchers.Default) {
                buildAppListModel(
                    apps,
                    if (includeHiddenInSearch) emptySet() else hiddenApps,
                    name,
                    counts,
                    englishName = { app.appRepository.englishLabel(it) },
                    pinyin = pinyinSort,
                    japanese = japaneseSort,
                    showHeaders = showHeaders,
                    renamed = { it.key in nameOverrides },
                    privateSectionLabel = privateSectionLabel,
                    recentSection = recentSectionArg,
                )
            }
        }
    }
    return listModel to searchModel
}

/** Whether [runBuiltInGestureAction] did the job, or the caller has to. */
private enum class GestureActionResult { HANDLED, NOT_BUILT_IN }

/**
 * The swipe actions that need nothing from the home screen: the recents screen and the voice
 * assistant.
 *
 * A top-level function because HomeRoute's body is at the JVM's 64 KB per-method limit and
 * anything inline there fails the class file with "Method too large". The app case is left to
 * the caller, which is the only part that needs this screen's own state.
 */
private fun runBuiltInGestureAction(context: Context, action: String): GestureActionResult =
    when (action) {
        EntryKeys.RECENTS -> {
            if (!DelugeAccessibilityService.openRecents()) {
                Toast.makeText(
                    context,
                    context.getString(R.string.swipe_recents_needs_accessibility),
                    Toast.LENGTH_LONG,
                ).show()
            }
            GestureActionResult.HANDLED
        }
        EntryKeys.ASSISTANT -> {
            if (!SystemUi.startVoiceAssistant(context)) {
                Toast.makeText(
                    context,
                    context.getString(R.string.corner_assistant_missing),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            GestureActionResult.HANDLED
        }
        // Both are the gesture's own paths, not actions: reaching here with one means the
        // setting changed under the gesture.
        EntryKeys.APP_LIST, EntryKeys.NOTHING -> GestureActionResult.HANDLED
        else -> GestureActionResult.NOT_BUILT_IN
    }

/**
 * The new corner bounds, or the old ones when the change is only rounding dust.
 *
 * Every layout hands over a fresh [Rect], so an exact comparison would bounce the strip's
 * band — and through it the callback that reports it — on sub-pixel differences. A 0.5px
 * dead zone, the same one the favorites row uses. Null clears the button.
 *
 * Top-level because HomeRoute's body is at the JVM's 64 KB per-method limit.
 */
private fun boundsMoved(
    current: androidx.compose.ui.geometry.Rect?,
    bounds: androidx.compose.ui.geometry.Rect?,
): androidx.compose.ui.geometry.Rect? {
    if (bounds == null) return null
    if (current == null) return bounds
    val moved = kotlin.math.abs(current.left - bounds.left) > 0.5f ||
        kotlin.math.abs(current.top - bounds.top) > 0.5f ||
        kotlin.math.abs(current.right - bounds.right) > 0.5f ||
        kotlin.math.abs(current.bottom - bounds.bottom) > 0.5f
    return if (moved) bounds else current
}

/**
 * Runs a push up that is not the app list (#194); true when it did, false for the list.
 *
 * Everything it needs is handed in, so it holds no reference to the composable's scope — and
 * it is top-level for the same reason [boundsMoved] is: HomeRoute's own body is at the JVM's
 * 64 KB per-method limit, so a lambda per choice would not compile there.
 */
private fun runSwipeUpChoice(
    context: Context,
    action: String?,
    appsByKey: Map<String, AppInfo>,
    launch: (AppInfo) -> Unit,
): Boolean {
    // Null and the app list are the screen's own work; "nothing" is answered without a word.
    if (action == null || action == EntryKeys.APP_LIST) return false
    if (action == EntryKeys.NOTHING) return true
    when (runBuiltInGestureAction(context, action)) {
        GestureActionResult.HANDLED -> Unit
        GestureActionResult.NOT_BUILT_IN -> appsByKey[action]?.let(launch)
    }
    return true
}
