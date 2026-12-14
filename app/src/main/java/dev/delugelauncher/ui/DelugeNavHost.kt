// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui

import androidx.annotation.StringRes
import android.app.Activity
import android.app.Activity.RESULT_OK
import android.Manifest
import android.app.role.RoleManager
import android.app.KeyguardManager
import android.os.Build
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserHandle
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.delugelauncher.TypedKey
import dev.delugelauncher.BuildConfig
import dev.delugelauncher.DelugeApp
import android.widget.Toast
import dev.delugelauncher.data.FreezeProtection
import dev.delugelauncher.data.frequentHomeKeys
import dev.delugelauncher.data.IconShape
import dev.delugelauncher.data.TwoColumnLabels
import dev.delugelauncher.data.IconPackRepository
import dev.delugelauncher.data.ImportLimits
import dev.delugelauncher.data.NetworkStatus
import dev.delugelauncher.ui.common.BrickWarningDialog
import dev.delugelauncher.ui.common.BrickWarningHolder
import dev.delugelauncher.ui.common.NoBrickWarning
import dev.delugelauncher.ui.common.BrickWarningState
import dev.delugelauncher.ui.common.LocalBrickWarning
import dev.delugelauncher.ui.common.LocalNetworkActions
import dev.delugelauncher.ui.common.systemAnimationsOff
import dev.delugelauncher.ui.common.rememberNetworkActions
import dev.delugelauncher.ui.network.NetworkAppsScreen
import dev.delugelauncher.data.AppFont
import dev.delugelauncher.data.ColorSchemeChoice
import dev.delugelauncher.data.CornerAction
import dev.delugelauncher.data.SlotKind
import dev.delugelauncher.data.SlotTarget
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.EntryKind
import dev.delugelauncher.data.FocusSession
import dev.delugelauncher.data.PrivateSpace
import dev.delugelauncher.data.AzStripSide
import dev.delugelauncher.data.AzStripVisibility
import dev.delugelauncher.data.EdgeSide
import dev.delugelauncher.data.FrozenLook
import dev.delugelauncher.data.RippleParams
import dev.delugelauncher.data.ScrubBubbleShape
import dev.delugelauncher.data.ScrubStyle
import dev.delugelauncher.data.EntryKeys
import dev.delugelauncher.data.FreezeChannel
import dev.delugelauncher.data.FreezeMethod
import dev.delugelauncher.data.FreezeOutcome
import dev.delugelauncher.data.BackupCrypto
import dev.delugelauncher.data.FreezeSort
import dev.delugelauncher.data.Hibernation
import dev.delugelauncher.data.FreezeSourceFilter
import dev.delugelauncher.data.FreezeTargetKey
import dev.delugelauncher.data.FreezeStateFilter
import dev.delugelauncher.data.needsTimes
import dev.delugelauncher.data.FavoritesSource
import dev.delugelauncher.ui.applist.autoTagWords
import dev.delugelauncher.data.AppLock
import dev.delugelauncher.ui.common.LocalScreenshotNames
import dev.delugelauncher.ui.common.ScreenshotDisguise
import dev.delugelauncher.data.ShortcutSwipe
import dev.delugelauncher.data.UpdateChecker
import dev.delugelauncher.data.UpdateConsent
import dev.delugelauncher.data.UpdateResult
import dev.delugelauncher.data.HomeAlignment
import dev.delugelauncher.data.IconSide
import dev.delugelauncher.data.HomePaddings
import dev.delugelauncher.data.QuickLaunchSlot
import dev.delugelauncher.data.TextColorMode
import dev.delugelauncher.data.HapticFeedback
import androidx.compose.ui.res.stringResource
import dev.delugelauncher.R
import dev.delugelauncher.data.folderIdFromToken
import dev.delugelauncher.data.stripsOtherProfiles
import dev.delugelauncher.data.isPackageLocked
import dev.delugelauncher.media.NotificationGateway
import dev.delugelauncher.media.NotificationPanelBus
import dev.delugelauncher.ui.notifications.NotificationPanelScreen
import dev.delugelauncher.media.isListenerEnabled
import dev.delugelauncher.service.FreezeAutoService
import dev.delugelauncher.service.SystemUi
import dev.delugelauncher.ui.common.IconPickerScreen
import dev.delugelauncher.ui.common.ICON_PACK_OVERRIDE_PREFIX
import dev.delugelauncher.ui.common.rememberAppLockRequest
import dev.delugelauncher.ui.common.IconStyle
import dev.delugelauncher.ui.common.LocalIconConfig
import dev.delugelauncher.ui.common.clearIconCache
import dev.delugelauncher.ui.common.clearIconCacheForPackage
import dev.delugelauncher.ui.common.FreezeToast
import dev.delugelauncher.ui.common.clearIconDiskCache
import dev.delugelauncher.ui.common.encodePackOverride
import dev.delugelauncher.ui.common.warmIconCache
import dev.delugelauncher.data.DailyOpens
import dev.delugelauncher.data.folderToken
import dev.delugelauncher.data.hiddenTokens
import dev.delugelauncher.ui.home.FavoriteEntry
import dev.delugelauncher.ui.home.readWifiSsid
import dev.delugelauncher.ui.home.rememberRuleContext
import dev.delugelauncher.ui.settings.FavoriteRulesScreen
import dev.delugelauncher.ui.home.HomeRoute
import dev.delugelauncher.ui.home.HomeSettings
import dev.delugelauncher.ui.home.FolderListOptions
import dev.delugelauncher.ui.settings.AppPickerScreen
import dev.delugelauncher.ui.settings.FolderAppsScreen
import dev.delugelauncher.ui.freeze.FreezeAppsScreen
import dev.delugelauncher.ui.freeze.FreezeMethodsScreen
import dev.delugelauncher.ui.settings.AccessScreen
import dev.delugelauncher.ui.focus.LocalFocusStarter
import dev.delugelauncher.ui.settings.SleepRulesScreen
import dev.delugelauncher.ui.settings.HiddenAppsScreen
import dev.delugelauncher.ui.settings.ChangelogScreen
import dev.delugelauncher.ui.settings.LanguageScreen
import dev.delugelauncher.ui.theme.DEFAULT_SHADOW_STRENGTH
import dev.delugelauncher.ui.settings.ManageFavoritesScreen
import dev.delugelauncher.ui.settings.SettingsScreen
import dev.delugelauncher.ui.settings.SettingsScreenModel
import dev.delugelauncher.ui.settings.AzStripSettings
import dev.delugelauncher.ui.settings.SettingsActionsA
import dev.delugelauncher.ui.settings.SwipeGestureRows
import dev.delugelauncher.ui.settings.SettingsActionsB
import dev.delugelauncher.ui.theme.rememberContentColor
import dev.delugelauncher.widget.ClockWidgetProvider
import dev.delugelauncher.widget.WidgetPickerActivity
import dev.delugelauncher.widget.WidgetSlotActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Collects the stored settings once and hosts the navigation graph.
 *
 * Everything the destinations need is read here rather than in each screen, so the DataStore
 * is collected once per key instead of once per consumer.
 */
/** How many of the most-used apps the "frequently used" tag covers. */
private const val FREQUENT_TAG_COUNT = 5

/** The largest freeze list file an import will read; the manager refuses anything longer. */
private const val MAX_PLAN_BYTES = 1 shl 20

/**
 * How long between silent looks at the release page.
 *
 * One hour: the check runs on launch (the user asked for that), but a launcher is composed again
 * on every HOME press, and an unauthenticated GitHub API allows 60 requests an hour per address.
 * The row in About is always there to ask again on the spot.
 */
private const val UPDATE_CHECK_INTERVAL_MS = 60L * 60L * 1000L

/**
 * How long after a *failed* look before another.
 *
 * Fifteen minutes: long enough that an offline phone is not asking on every HOME press, short
 * enough that whatever was wrong has a chance to have been fixed — being blocked by the phone
 * itself, plugged back into the network — before anyone opens settings to wonder about it.
 */
private const val UPDATE_RETRY_INTERVAL_MS = 15L * 60L * 1000L

/**
 * How long before the same "update available" dialog may interrupt again.
 *
 * A launcher is opened dozens of times a day; telling its user the same news on every HOME press
 * is what makes people turn the check off. The row in About keeps saying it in between.
 */
private const val UPDATE_PROMPT_INTERVAL_MS = 24L * 60L * 60L * 1000L

/**
 * How long a burst of package callbacks is given to finish before the one pass it earns runs.
 *
 * A freeze run reports one package at a time, spread over the length of the run; enumerating
 * per callback rebuilt the list dozens of times and left it unable to scroll. Short enough
 * that an install or an uninstall still lands before the row is looked at.
 */
private const val REFRESH_SETTLE_MS = 250L

@Composable
private fun StatusBarIconTint(contentColor: Color, onHome: Boolean) {
    val systemDark = isSystemInDarkTheme()
    val view = LocalView.current
    SideEffect {
        var ctx: Context? = view.context
        while (ctx is ContextWrapper && ctx !is Activity) ctx = ctx.baseContext
        val window = (ctx as? Activity)?.window ?: return@SideEffect
        val darkIcons = if (onHome) contentColor.luminance() < 0.5f else !systemDark
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
    }
}

@Composable
fun DelugeNavHost(
    app: DelugeApp,
    homeIntentTick: Int,
    typedToSearch: List<TypedKey>,
    onTypedToSearchHandled: (List<TypedKey>) -> Unit,
    font: AppFont,
    hideStatusBar: Boolean,
    hideStatusBarAppList: Boolean,
    iconPackPackage: String?,
    iconOverrides: Map<String, String>,
    onPeekStatusBar: () -> Unit,
    /** Reported up so the status bar can stay put while the overlay is showing. */
    onAppListVisibleChange: (Boolean) -> Unit,
) {
    val navController = rememberSaveable(saver = RouterSaver) { Router("home") }
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    // Bumped on every package event, so the widget pages re-read their provider: a frozen
    // provider reads null and shows the dead page, and only a fresh read brings it back when
    // it unfreezes. The ids do not change either way, so nothing else would recompose them.
    // Declared up here because refresh() below is a local fun that must see it.
    var widgetTick by remember { mutableIntStateOf(0) }

    // Enumerating every installed app costs a PackageManager round trip per app; doing it in
    // the first composition is what stalled the cold start. Load it off the main thread and
    // let the home screen render against an empty list for the first frame.
    // Seeded from the last list this process handed out, when there is one: a
    // recreated screen then draws at once instead of standing an empty home
    // in front of the user while the fresh enumeration below runs behind it.
    // Null on a true cold start, where there is nothing to seed from yet.
    var appsAndSpace by remember {
        val cached = app.appRepository.cachedApps()
        mutableStateOf(
            if (cached != null) AppsAndSpace(cached.first, cached.second)
            else AppsAndSpace(PrivateSpace.Absent, emptyList()),
        )
    }
    val allApps = appsAndSpace.apps
    // An update can rename an app's activity, changing its key. Carry what was stored under
    // the old one across, or the app drops out of favorites and loses its name (#198).
    LaunchedEffect(allApps) {
        val keys = allApps.filter { it.kind == EntryKind.APP }.map { it.key }
        if (keys.isNotEmpty()) app.prefs.followMovedActivities(keys)
    }
    // Kept beside the list because the settings screens need it for keys whose rows are
    // deliberately absent: a favorite inside a locked private space has nothing to look up.
    val privateSpace = appsAndSpace.privateSpace
    // Reloads are started from half a dozen independent places and overlap; this is what keeps
    // the most recently read answer the one on screen. See [ReloadOrder].
    val reloadOrder = remember { ReloadOrder() }

    // The version check: one read of the release page, now and then, plus whatever the last
    // one left in the store. Held in memory as well so the settings row can show what a tap
    // just found without the store having to be asked for it.
    var updateChecking by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    val updateKnownVersion by app.prefs.updateKnownVersion.collectAsState(initial = 0)
    val updatePromptedVersion by app.prefs.updatePromptedVersion.collectAsState(initial = 0)
    val lastUpdatePrompt by app.prefs.lastUpdatePrompt.collectAsState(initial = 0L)
    // Null until the store has answered, so an existing user never sees the question flash.
    val updateConsent by app.prefs.updateConsent.collectAsState(initial = null)
    // Nothing is sent until the first-launch question is answered with "allow".
    val updateAutoCheck by app.prefs.updateAutoCheck.collectAsState(initial = false)

    fun openReleasePage() {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.RELEASES_URL))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun checkForUpdates() {
        if (updateChecking) return
        scope.launch {
            updateChecking = true
            val result = UpdateChecker.check(
                context = context,
                currentVersion = BuildConfig.VERSION_CODE,
                userAgent = "DelugeLauncher/${BuildConfig.VERSION_NAME}",
            )
            updateChecking = false
            updateResult = result
            app.prefs.recordUpdateCheck(
                knownVersion = when (result) {
                    is UpdateResult.Available -> result.version
                    is UpdateResult.UpToDate -> result.version
                    is UpdateResult.Failed -> 0
                },
                nowMillis = System.currentTimeMillis(),
                failed = result is UpdateResult.Failed,
            )
        }
    }

    /**
     * [known] is the state to enumerate against when the caller already has one it trusts more
     * than a fresh read would be — a lock it has just been granted, which the system has not
     * finished applying and would still describe as an open space.
     *
     * [pass] is the number this reload took from [reloadOrder] before it read anything.
     */
    suspend fun reloadApps(known: PrivateSpace?, pass: Long) {
        val (state, apps) = withContext(Dispatchers.Default) {
            // Resolved once and handed on, so the list and what the settings screens conceal
            // can never disagree about whether the space was open when it was read.
            val state = known ?: app.appRepository.privateSpace()
            // First-install times are read only while some screen can show them: the pass
            // that gathers them is the slowest call in here. Asked of the store rather
            // than taken from the caller's flows, which are collected further down and
            // may still be at their initial value on the first reload of a cold start.
            // The freeze screen's install/update orders need them too.
            val withTimes = app.prefs.recentSection.first() || app.prefs.freezeSort.first().needsTimes()
            // What the user chose, and which of those are frozen right now. Only the second
            // is what rows should draw as frozen; the first is what a trigger works from.
            val plan = app.prefs.freezeMethodsNow()
            val applied = app.prefs.freezeAppliedNow()
            val frozen = plan.filterKeys { it in applied }
            state to app.appRepository.queryAllApps(
                state,
                withInstallTimes = withTimes,
                frozen = frozen,
                planned = plan.keys,
                freezeRows = app.prefs.freezeRowsNow(),
                locked = app.prefs.lockedAppsNow(),
            )
        }
        // Overtaken while it ran: this list was enumerated against a state that is no longer
        // the newest thing known about the device, and publishing it would put a locked
        // space's apps back under an open padlock. Nothing is lost by dropping it — the pass
        // that overtook this one publishes a list of its own.
        if (reloadOrder.mayPublish(pass)) {
            appsAndSpace = AppsAndSpace(state, apps)
            app.appRepository.notePublished(state, apps)
        }
    }

    // A shortcut pinned through the confirm screen, or unpinned from a menu, changes what
    // there is to list without any package changing — so nothing here would otherwise notice.
    val shortcutChanges by app.appRepository.shortcutChanges.collectAsState()
    // Freezing changes which rows exist and how they draw, without any package broadcast
    // necessarily arriving (a disable or a hide is not one).
    val freezeChanges by app.freezeManager.changes.collectAsState()
    LaunchedEffect(shortcutChanges, freezeChanges) {
        reloadApps(known = null, pass = reloadOrder.begin())
    }

    /**
     * Takes a state that has just been resolved and acts on what it conceals at once, on the
     * list already in hand, before the reload that will take a moment.
     *
     * The reload is a full enumeration: every profile, every activity, an icon cache thrown
     * away and rebuilt. That is long enough to read the names off a home screen, and a lock
     * that only takes effect at the end of it has left them there for exactly that long.
     *
     * Publishes nothing once [pass] has been superseded, for the same reason the reload does
     * not: this state was read before a newer one, and the direction a stale state goes wrong
     * in is the one that un-conceals.
     */
    fun adoptPrivateSpace(state: PrivateSpace, pass: Long) {
        if (!reloadOrder.mayPublish(pass)) return
        val kept = appsAndSpace.apps.filterNot { it.kind == EntryKind.PRIVATE_SPACE || state.conceals(it.key) } +
            app.appRepository.privateSpaceRow(state)
        appsAndSpace = AppsAndSpace(state, kept)
        app.appRepository.notePublished(state, kept)
    }
    // No separate LaunchedEffect(Unit) reload: the shortcutChanges effect above
    // fires on first composition as well, so another one here would enumerate
    // every installed app twice on each cold start for the same answer.

    // Before anything the user does can write to the store, so "the store is empty" still
    // means "this is a first run" when it is read.
    LaunchedEffect(Unit) { app.prefs.ensureInstallMarker() }

    // A silent look at the release page now and then. A launcher is opened many times a day,
    // so the interval is what keeps this from being a request per launch; the row in About is
    // how to ask again sooner. A check that failed is worth repeating sooner than one that
    // answered — a phone that was offline, or whose system was refusing this app a moment ago,
    // must not be left saying so until tomorrow. After the install marker and asking for it
    // again: the check writes to the store, and that marker reads "the store is empty" to tell
    // a first run from an upgrade — a write of ours landing first would make a new install
    // look like an old one.
    LaunchedEffect(Unit) {
        app.prefs.ensureInstallMarker()
        // Nothing is asked unprompted: the first-launch question decides (see Prefs.updateConsent).
        if (app.prefs.updateConsent.first() != UpdateConsent.ALLOWED) return@LaunchedEffect
        val failed = app.prefs.lastUpdateCheckFailed.first()
        val since = System.currentTimeMillis() - app.prefs.lastUpdateCheck.first()
        if (since < if (failed) UPDATE_RETRY_INTERVAL_MS else UPDATE_CHECK_INTERVAL_MS) {
            return@LaunchedEffect
        }
        checkForUpdates()
    }

    // Package callbacks arrive one per package: freezing a list of forty apps sends forty of
    // them inside a second. Each used to start a full enumeration of its own, which kept the
    // list rebuilding for as long as the run lasted. Requests are pooled and one pass runs
    // once the burst goes quiet.
    val refreshRequests = remember { Channel<RefreshRequest>(Channel.UNLIMITED) }
    LaunchedEffect(refreshRequests) {
        for (first in refreshRequests) {
            val batch = RefreshBatch()
            fun take(request: RefreshRequest) = batch.add(request.packageName, request.clearIcons)
            take(first)
            // What is already queued, then a settle for the rest of the burst.
            while (true) take(refreshRequests.tryReceive().getOrNull() ?: break)
            delay(REFRESH_SETTLE_MS)
            while (true) take(refreshRequests.tryReceive().getOrNull() ?: break)
            // Before the reload, so the widget pages re-read their provider even when the
            // enumeration below finds the same apps: freeze and unfreeze change no id.
            widgetTick++
            // Taken before the read, so anything already enumerating is superseded by the
            // moment this pass looked rather than by the moment it finished.
            val pass = reloadOrder.begin()
            // The private space first and on its own: whatever it conceals leaves the list
            // that is on screen now, rather than when the enumeration below comes back.
            val state = withContext(Dispatchers.Default) { app.appRepository.privateSpace() }
            adoptPrivateSpace(state, pass)
            // An app that ships a new icon in an update changes none of the cache key's
            // components, so nothing else would invalidate the stale bitmap. Scoped to the
            // packages that changed: one update must not empty the cache for the other three
            // hundred apps. Pausing an app changes no icon at all, so those passes skip the
            // invalidation entirely rather than paying the whole cold path for it.
            if (batch.clearsIcons) {
                if (batch.full) clearIconDiskCache(context)
                else batch.names.forEach { clearIconCacheForPackage(context, it) }
            }
            reloadApps(state, pass)
        }
    }

    DisposableEffect(Unit) {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
        fun request(packageName: String? = null, clearIcons: Boolean = true) {
            refreshRequests.trySend(RefreshRequest(packageName, clearIcons))
        }

        // LauncherApps reports package changes across every profile. The PACKAGE_* broadcasts
        // only ever describe the profile we run in, so an app installed into a work profile or
        // a private space would never reach the list.
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String?, user: UserHandle?) =
                request(packageName)
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) =
                request(packageName)
            override fun onPackageChanged(packageName: String?, user: UserHandle?) =
                request(packageName)
            override fun onPackagesAvailable(names: Array<out String>?, user: UserHandle?, replacing: Boolean) = request()
            override fun onPackagesUnavailable(names: Array<out String>?, user: UserHandle?, replacing: Boolean) = request()
            // Pausing or resuming an app changes no package, so no package callback fires for
            // it. Without these a paused app only went grey the next time something else
            // happened to reload. No icon invalidation: the picture did not change.
            override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) =
                request(clearIcons = false)
            override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) =
                request(clearIcons = false)
            // A shortcut can be added, renamed, re-iconed or switched off while we are
            // showing it, none of which is a package change. The enumeration itself comes
            // from the shortcutChanges flow below, which fires for the same event — so this
            // only drops the one package's icons instead of enumerating a second time.
            override fun onShortcutsChanged(
                packageName: String,
                shortcuts: MutableList<ShortcutInfo>,
                user: UserHandle,
            ) = clearIconCacheForPackage(context, packageName)
        }
        runCatching { launcherApps.registerCallback(callback) }

        // Locking or unlocking a private space changes no package, so no package callback
        // ever fires for it — it arrives as one of these instead. Android 15 sends PROFILE_-
        // UNAVAILABLE then PROFILE_INACCESSIBLE on locking and the matching pair on
        // unlocking, including when the screen going off re-locks the space on its own.
        // Written as strings because the Intent constants are newer than this app's minimum.
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction("android.intent.action.PROFILE_AVAILABLE")
            addAction("android.intent.action.PROFILE_UNAVAILABLE")
            addAction("android.intent.action.PROFILE_ACCESSIBLE")
            addAction("android.intent.action.PROFILE_INACCESSIBLE")
            addAction("android.intent.action.PROFILE_ADDED")
            addAction("android.intent.action.PROFILE_REMOVED")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = request()
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        onDispose {
            runCatching { launcherApps.unregisterCallback(callback) }
            context.unregisterReceiver(receiver)
        }
    }

    // A broadcast is the only other thing that ever says the space has locked, and it is one
    // thing: it is only heard while this is composed, the system re-locks the space by itself
    // whenever the screen goes off, and a lock that was missed stays missed until something
    // else happens to reload. Coming back to the launcher is the moment that matters, so the
    // state is read again there — a handful of binder calls, with the enumeration behind it
    // only when the answer actually changed.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event != Lifecycle.Event.ON_START) return@LifecycleEventObserver
            scope.launch {
                val probe = withContext(Dispatchers.Default) { app.appRepository.privateSpace() }
                if (probe == appsAndSpace.privateSpace) {
                    // Android's "hide when locked" is set in Settings while the space stays
                    // locked, so the state reads the same and only the padlock row differs.
                    val row = withContext(Dispatchers.Default) { app.appRepository.privateSpaceRow(probe) }
                    val shown = appsAndSpace.apps.filter { it.kind == EntryKind.PRIVATE_SPACE }
                    if (row.map { it.componentName } == shown.map { it.componentName }) return@launch
                    val pass = reloadOrder.begin()
                    val state = withContext(Dispatchers.Default) { app.appRepository.privateSpace() }
                    adoptPrivateSpace(state, pass)
                    return@launch
                }
                // Only once there is something to do: a number taken to decide nothing changed
                // would supersede a reload already running and leave the list as it was. But
                // the read above was made before the number, so something newer may have
                // published in between — a lock, say — and acting on it now would outrank that.
                // So the number is taken first and the space is read again under it.
                val pass = reloadOrder.begin()
                val state = withContext(Dispatchers.Default) { app.appRepository.privateSpace() }
                adoptPrivateSpace(state, pass)
                clearIconDiskCache(context)
                reloadApps(state, pass)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hiddenApps by app.prefs.hiddenApps.collectAsState(initial = emptySet())
    val freezeEnabled by app.prefs.freezeEnabled.collectAsState(initial = true)
    // Both the settings row and the freeze page's own row turn the feature on and off, so
    // they share one action: same unfreeze, same list reset, same toast.
    val setFreezeEnabled: (Boolean) -> Unit = { enabled ->
        scope.launch {
            val result = app.freezeManager.setEnabled(enabled)
            val message = when {
                result.noAccess -> resources.getString(R.string.freeze_needs_access)
                result.failed > 0 ->
                    resources.getString(R.string.freeze_disable_failed, result.failed)
                !enabled -> resources.getString(R.string.freeze_disabled_done, result.done)
                else -> null
            }
            if (message != null) withContext(Dispatchers.Main) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
    val externalControlEnabled by app.prefs.externalControlEnabled.collectAsState(initial = false)
    val externalControlToken by app.prefs.externalControlToken.collectAsState(initial = null)
    val freezeMethods by app.prefs.freezeMethods.collectAsState(initial = emptyMap())
    val freezeApplied by app.prefs.freezeApplied.collectAsState(initial = emptySet())
    val freezePinned by app.prefs.freezePinned.collectAsState(initial = emptySet())
    val freezePermanent by app.prefs.freezePermanent.collectAsState(initial = emptySet())
    val freezeDefaultMethod by app.prefs.freezeDefaultMethod.collectAsState(
        initial = null,
    )
    val freezeChannels by app.prefs.freezeChannels.collectAsState(
        initial = emptyMap<FreezeMethod, FreezeChannel>(),
    )
    val freezeAutoEnabled by app.prefs.freezeAutoEnabled.collectAsState(initial = false)
    val freezeAutoDelay by app.prefs.freezeAutoDelaySeconds.collectAsState(initial = 60)
    val freezeUnfreezeOnUnlock by app.prefs.freezeUnfreezeOnUnlock.collectAsState(initial = true)
    val freezeSystemApps by app.prefs.freezeSystemApps.collectAsState(initial = false)
    val freezeSkipCharging by app.prefs.freezeAutoSkipCharging.collectAsState(initial = true)
    val freezeSkipForeground by app.prefs.freezeAutoSkipForeground.collectAsState(initial = true)
    val freezeSkipNotifications by app.prefs.freezeAutoSkipNotifications.collectAsState(initial = true)
    val freezeProtect by app.prefs.freezeProtect.collectAsState(initial = true)
    val freezeSourceFilter by app.prefs.freezeSourceFilter.collectAsState(initial = FreezeSourceFilter.USER)
    val freezeStateFilter by app.prefs.freezeStateFilter.collectAsState(initial = FreezeStateFilter.ALL)
    val freezeSort by app.prefs.freezeSort.collectAsState(initial = FreezeSort.NAME_ASC)
    val freezeQuery by app.prefs.freezeQuery.collectAsState(initial = "")
    val freezeStatus by app.freezeManager.status.collectAsState()
    val networkMode by app.prefs.networkMode.collectAsState(initial = dev.delugelauncher.data.NetworkMode.OFF)
    val networkBlocked by app.prefs.networkBlocked.collectAsState(initial = emptySet())
    val networkApplied by app.prefs.networkApplied.collectAsState(initial = emptySet())
    val networkSupported by produceState(initialValue = app.networkManager.supportedCached()) {
        value = app.networkManager.supported()
    }
    val networkPending by app.prefs.networkPending.collectAsState(initial = emptySet())
    val networkUnknown by app.prefs.networkUnknown.collectAsState(initial = emptySet())
    val networkBlockNewApps by app.prefs.networkBlockNewApps.collectAsState(initial = false)
    val networkUnrestricted by app.prefs.networkUnrestricted.collectAsState(initial = emptySet())
    val favoriteKeys by app.prefs.favorites.collectAsState(initial = emptyList())
    val frequentExcluded by app.prefs.frequentExcluded.collectAsState(initial = emptySet())
    val frequentPinned by app.prefs.frequentPinned.collectAsState(initial = emptySet())
    val favoritesEverSet by app.prefs.favoritesEverSet.collectAsState(initial = true)
    val edgeZoneBandOnly by app.prefs.edgeZoneBandOnly.collectAsState(initial = false)
    val holdScroll by app.prefs.holdScroll.collectAsState(initial = false)
    val stripFollowsPastEnds by app.prefs.stripFollowsPastEnds.collectAsState(initial = false)
    val dimOthersScrubbing by app.prefs.dimOthersScrubbing.collectAsState(initial = true)
    val markWorkApps by app.prefs.markWorkApps.collectAsState(initial = true)
    val textShadow by app.prefs.textShadow.collectAsState(initial = false)
    val textShadowStrength by app.prefs.textShadowStrength.collectAsState(initial = DEFAULT_SHADOW_STRENGTH)
    val compactTapArea by app.prefs.compactTapArea.collectAsState(initial = false)
    val stayAfterPrivateUnlock by app.prefs.stayAfterPrivateUnlock.collectAsState(initial = false)
    val privateSpaceSection by app.prefs.privateSpaceSection.collectAsState(initial = false)
    val recentSection by app.prefs.recentSection.collectAsState(initial = false)
    val recentSectionCount by app.prefs.recentSectionCount.collectAsState(initial = 5)
    val edgeZoneInsetDp by app.prefs.edgeZoneInsetDp.collectAsState(initial = 0)
    val edgeZoneInsetAuto by app.prefs.edgeZoneInsetAuto.collectAsState(initial = true)
    val webSearchFallback by app.prefs.webSearchFallback.collectAsState(initial = false)
    val swipeUpOpensSearch by app.prefs.swipeUpOpensSearch.collectAsState(initial = false)
    val holdScrollSpeed by app.prefs.holdScrollSpeed.collectAsState(initial = 4)
    // Noted the first time there is one, and never unset. Whether the hint is still wanted is a
    // question about whether someone has done this before, not about the list being empty now.
    LaunchedEffect(favoriteKeys.isNotEmpty()) {
        if (favoriteKeys.isNotEmpty()) app.prefs.markFavoritesEverSet()
    }
    val nameOverrides by app.prefs.nameOverrides.collectAsState(initial = emptyMap())
    val iconSizeDp by app.prefs.iconSizeDp.collectAsState(initial = 56)
    val labelSizeSp by app.prefs.labelSizeSp.collectAsState(initial = 16)
    val itemSpacingDp by app.prefs.itemSpacingDp.collectAsState(initial = 10)
    val sidePaddingDp by app.prefs.sidePaddingDp.collectAsState(initial = 20)
    val nowPlayingHeightDp by app.prefs.nowPlayingHeightDp.collectAsState(initial = 64)
    val homePaddings by app.prefs.homePaddings.collectAsState(initial = HomePaddings.Default)
    val edgeSide by app.prefs.edgeSide.collectAsState(initial = EdgeSide.BOTH)
    val scrubStyle by app.prefs.scrubStyle.collectAsState(initial = ScrubStyle.BELL)
    val scrubBubbleShape by app.prefs.scrubBubbleShape.collectAsState(initial = ScrubBubbleShape.ROUNDED)
    val scrubReach by app.prefs.scrubReach.collectAsState(initial = 1f)
    val rippleParams by app.prefs.rippleParams.collectAsState(initial = RippleParams())
    val azStripVisibility by app.prefs.azStripVisibility.collectAsState(initial = AzStripVisibility.NEVER)
    val azStripSide by app.prefs.azStripSide.collectAsState(initial = AzStripSide.RIGHT)
    val azClearOfWidgets by app.prefs.azClearOfWidgets.collectAsState(initial = true)
    val showAlphabet by app.prefs.showAlphabet.collectAsState(initial = true)
    val alignRight by app.prefs.alignRight.collectAsState(initial = false)
    val dimWallpaperAlpha by app.prefs.dimWallpaperAlpha.collectAsState(initial = 0.35f)
    val wallpaperBlurDp by app.prefs.wallpaperBlurDp.collectAsState(initial = 0)
    val hapticFeedback by app.prefs.hapticFeedback.collectAsState(initial = HapticFeedback.MEDIUM)
    val dimHomeAlpha by app.prefs.dimHomeAlpha.collectAsState(initial = 0f)
    val showFavoriteLabels by app.prefs.showFavoriteLabels.collectAsState(initial = true)
    val textColorMode by app.prefs.textColorMode.collectAsState(initial = TextColorMode.AUTO)
    val doubleTapToLock by app.prefs.doubleTapToLock.collectAsState(initial = false)
    val appLockTimeout by app.prefs.appLockTimeout.collectAsState(initial = 0)
    val appLockScreenOff by app.prefs.appLockScreenOff.collectAsState(initial = true)
    val widgetId by app.prefs.widgetId.collectAsState(initial = -1)
    val widgetPosition by app.prefs.widgetPosition.collectAsState(initial = 0)
    val widgetHeightDp by app.prefs.widgetHeightDp.collectAsState(initial = 180)
    val widgetsStacked by app.prefs.widgetsStacked.collectAsState(initial = false)
    val hasCustomWidgetHeight by app.prefs.hasCustomWidgetHeight.collectAsState(initial = true)
    val defaultPromptDismissed by app.prefs.defaultPromptDismissed.collectAsState(initial = false)
    val nowPlayingEnabled by app.prefs.nowPlayingEnabled.collectAsState(initial = false)
    val folders by app.prefs.folders.collectAsState(initial = emptyList())
    val widgetIds by app.prefs.widgetIds.collectAsState(initial = emptyList())
    val widgetProviders by app.prefs.widgetProviders.collectAsState(initial = emptyMap())
    // A widget whose provider is gone — its app uninstalled, or an id restored from another
    // device — is dropped once, rather than left as a page that says it is unavailable. But a
    // frozen or suspended app reads null too, and that is temporary: only an id whose package
    // is actually gone goes, while one whose package is still installed stays for the unfreeze.
    // Ids from before the provider mapping existed name no package and keep the old answer.
    LaunchedEffect(widgetIds, widgetProviders, freezeApplied) {
        if (widgetIds.isEmpty()) return@LaunchedEffect
        // The provider map arrives on its own flow: cleaning while it is still empty would
        // mistake "mapping not here yet" for "package uninstalled" and delete live widgets.
        if (widgetIds.any { !widgetProviders.containsKey(it) }) return@LaunchedEffect
        val manager = AppWidgetManager.getInstance(context)
        val pm = context.packageManager
        val frozenPackages = freezeApplied.mapTo(mutableSetOf()) { FreezeTargetKey.packageName(it) }
        fun packageGone(packageName: String): Boolean {
            if (packageName in frozenPackages) return false
            return try {
                pm.getPackageInfo(packageName, 0)
                false
            } catch (e: PackageManager.NameNotFoundException) {
                true
            } catch (e: Exception) {
                false
            }
        }
        app.prefs.keepWidgetIds(
            keep = { id ->
                if (runCatching { manager.getAppWidgetInfo(id) }.getOrNull() != null) return@keepWidgetIds true
                val pkg = widgetProviders[id] ?: return@keepWidgetIds false
                !packageGone(pkg)
            },
            onRemoved = { ids -> ids.forEach { id -> runCatching { app.widgetHost.deleteAppWidgetId(id) } } },
        )
    }
    /**
     * What the widgets ask for themselves, when nobody has said otherwise by hand.
     *
     * Every page shares one height so swiping never moves the favorites underneath, so
     * this is the tallest minimum among the installed widgets rather than one height
     * each. A provider that names no minimum does not vote. Nothing here is stored:
     * the stored number, once set by the stepper, wins over this for good, until the
     * widget menu hands the decision back.
     */
    var autoWidgetHeightResolved by remember(widgetIds) { mutableStateOf<Int?>(null) }
    // Binder per widget id: measured off the composition thread, applied when it lands.
    LaunchedEffect(widgetIds) {
        autoWidgetHeightResolved = withContext(Dispatchers.Default) {
            val manager = AppWidgetManager.getInstance(context)
            widgetIds.mapNotNull { id ->
                runCatching { manager.getAppWidgetInfo(id)?.minHeight?.takeIf { it > 0 } }.getOrNull()
            }.maxOrNull()?.coerceIn(80, 900)
        }
    }
    val effectiveWidgetHeightDp =
        if (hasCustomWidgetHeight) widgetHeightDp else (autoWidgetHeightResolved ?: widgetHeightDp)
    val widgetSidePaddingDp by app.prefs.widgetSidePaddingDp.collectAsState(initial = sidePaddingDp)
    val widgetOffsetXDp by app.prefs.widgetOffsetXDp.collectAsState(initial = 0)
    val swipeUpAction by app.prefs.swipeUpAction.collectAsState(initial = null)
    val swipeDownAction by app.prefs.swipeDownAction.collectAsState(initial = null)
    val appListSearchEnabled by app.prefs.appListSearchEnabled.collectAsState(initial = false)
    val appListSearchBottom by app.prefs.appListSearchBottom.collectAsState(initial = false)
    val sectionTopPercent by app.prefs.sectionTopPercent.collectAsState(initial = 26)
    val closeFolderOnLaunch by app.prefs.closeFolderOnLaunch.collectAsState(initial = false)
    val oneFolderOpen by app.prefs.oneFolderOpen.collectAsState(initial = false)
    val hideNavBar by app.prefs.hideNavBar.collectAsState(initial = false)
    val showListHeaders by app.prefs.showListHeaders.collectAsState(initial = true)
    val showSettingsRow by app.prefs.showSettingsRow.collectAsState(initial = true)
    val appListFolders by app.prefs.appListFolders.collectAsState(initial = false)
    val appListFoldersAtTop by app.prefs.appListFoldersAtTop.collectAsState(initial = false)
    val appListHideFolderApps by app.prefs.appListHideFolderApps.collectAsState(initial = false)
    val releaseToLaunch by app.prefs.releaseToLaunch.collectAsState(initial = false)
    val favoriteRules by app.prefs.favoriteRules.collectAsState(initial = emptyList())
    val dailyOpens by app.prefs.dailyOpens.collectAsState(initial = DailyOpens("", emptyMap()))
    val cornerButtonKey by app.prefs.cornerButtonKey.collectAsState(initial = null)
    val cornerTapAction by app.prefs.cornerTapAction.collectAsState(initial = CornerAction.OPEN_APP)
    val cornerSwipeAction by app.prefs.cornerSwipeAction.collectAsState(initial = CornerAction.APP_LIST)
    val cornerSwipeKey by app.prefs.cornerSwipeKey.collectAsState(initial = null)
    val autoKeyboard by app.prefs.autoKeyboard.collectAsState(initial = false)
    val lastLetterToLine by app.prefs.lastLetterToLine.collectAsState(initial = false)
    val showFavoriteIcons by app.prefs.showFavoriteIcons.collectAsState(initial = true)
    val favoritesSource by app.prefs.favoritesSource.collectAsState(initial = FavoritesSource.MANUAL)
    val frequentCount by app.prefs.frequentCount.collectAsState(initial = 6)
    val appListSearchHidden by app.prefs.appListSearchHidden.collectAsState(initial = false)
    val sortByUsage by app.prefs.sortByUsage.collectAsState(initial = false)
    val launchCounts by app.prefs.launchCounts.collectAsState(initial = emptyMap())
    val edgeZoneWidthDp by app.prefs.edgeZoneWidthDp.collectAsState(initial = 40)
    val quickLaunchLeftKey by app.prefs.quickLaunchLeft.collectAsState(initial = null)
    val quickLaunchRightKey by app.prefs.quickLaunchRight.collectAsState(initial = null)
    val quickLaunchLeftAction by app.prefs.quickLaunchLeftAction
        .collectAsState(initial = CornerAction.OPEN_APP)
    val quickLaunchRightAction by app.prefs.quickLaunchRightAction
        .collectAsState(initial = CornerAction.OPEN_APP)
    val showAppIcons by app.prefs.showAppIcons.collectAsState(initial = true)
    val notificationBadges by app.prefs.notificationBadges.collectAsState(initial = false)
    val notificationPreview by app.prefs.notificationPreview.collectAsState(initial = false)
    val notificationTextSp by app.prefs.notificationTextSp.collectAsState(initial = 12)
    val notificationColor by app.prefs.notificationColor.collectAsState(initial = 0)
    val notificationPanel by app.prefs.notificationPanel.collectAsState(initial = false)
    val panelEntries by NotificationPanelBus.entries.collectAsState()
    // Null until the store answers. The notification panel must not read an empty set as
    // "nothing is locked": that was a one-frame window in which every lock was open.
    val lockedAppsOrNull by app.prefs.lockedApps.collectAsState(initial = null)
    val lockedApps = lockedAppsOrNull ?: emptySet()
    val lockLoaded = lockedAppsOrNull != null
    val frozenLook by app.prefs.frozenLook.collectAsState(initial = FrozenLook.DIMMED)
    val alwaysDark by app.prefs.alwaysDark.collectAsState(initial = false)
    val autoDark by app.prefs.autoDark.collectAsState(initial = false)
    val nightStartHour by app.prefs.nightStartHour.collectAsState(initial = 19)
    val nightEndHour by app.prefs.nightEndHour.collectAsState(initial = 7)
    val pinchToResize by app.prefs.pinchToResize.collectAsState(initial = true)
    val reduceMotionPref by app.prefs.reduceMotion.collectAsState(initial = false)
    val reduceMotion = reduceMotionPref || systemAnimationsOff()
    val homeTwoColumnPortrait by app.prefs.homeTwoColumnPortrait.collectAsState(initial = false)
    val homeTwoColumnLandscape by app.prefs.homeTwoColumnLandscape.collectAsState(initial = true)
    val listTwoColumnPortrait by app.prefs.listTwoColumnPortrait.collectAsState(initial = false)
    val listTwoColumnLandscape by app.prefs.listTwoColumnLandscape.collectAsState(initial = true)
    val twoColumnLabels by app.prefs.twoColumnLabels.collectAsState(initial = TwoColumnLabels.AUTO)
    val screenshotMode by app.prefs.screenshotMode.collectAsState(initial = false)
    val devScalePercent by app.prefs.devScalePercent.collectAsState(initial = 100)
    // Built fresh each time the mode turns on and dropped when it turns off: nothing stored,
    // so switching off restores every name and icon by itself. Keyed on the mode alone, so
    // an unrelated reload while the mode is off costs nothing at all.
    val disguise = if (!screenshotMode) {
        null
    } else {
        remember(allApps) { ScreenshotDisguise.build(allApps) }
    }
    val fontFile by app.prefs.fontFile.collectAsState(initial = null)
    val colorSchemeChoice by app.prefs.colorSchemeChoice.collectAsState(
        initial = ColorSchemeChoice.DELUGE_BLUE
    )
    val textColorCustom by app.prefs.textColorCustom.collectAsState(initial = 0xFFFFFFFF.toInt())
    val dimColor by app.prefs.dimColor.collectAsState(initial = 0xFF000000.toInt())
    val rotatesByDefault = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val allowRotationPref by app.prefs.allowRotation.collectAsState(initial = null)
    val shortcutSwipe by app.prefs.shortcutSwipe.collectAsState(initial = ShortcutSwipe.RIGHT)
    val allowRotation = allowRotationPref ?: rotatesByDefault
    val iconShape by app.prefs.iconShape.collectAsState(initial = IconShape.SYSTEM)
    val themedIcons by app.prefs.themedIcons.collectAsState(initial = false)
    val alignment by app.prefs.alignment.collectAsState(initial = HomeAlignment.LEFT)
    val appListAlignment by app.prefs.appListAlignment.collectAsState(initial = HomeAlignment.LEFT)
    val iconSide by app.prefs.iconSide.collectAsState(initial = IconSide.LEFT)
    val statusBarPeekSeconds by app.prefs.statusBarPeekSeconds.collectAsState(initial = 5)
    val scrubBand by app.prefs.scrubBand.collectAsState(initial = null)
    val layoutDefaultsVersion by app.prefs.layoutDefaultsVersion.collectAsState(initial = null)
    val clockDefaultSeeded by app.prefs.clockDefaultSeeded.collectAsState(initial = false)

    // Binding a widget is refused until this launcher holds the home role, and the first run
    // usually happens before the user grants it. Watching the role on resume is what lets the
    // clock be bound once it is granted, without waiting for another launch.
    var homeRoleHeld by remember { mutableStateOf(isDefaultHome(context)) }
    val homeRoleLifecycle = LocalLifecycleOwner.current
    DisposableEffect(homeRoleLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) homeRoleHeld = isDefaultHome(context)
        }
        homeRoleLifecycle.lifecycle.addObserver(observer)
        onDispose { homeRoleLifecycle.lifecycle.removeObserver(observer) }
    }

    // A brand new launcher gets its own clock, so the home screen is not simply empty on first
    // sight. Only ever on an install that has never been set up: the marker is written once,
    // along with `clock_default_seeded`, so nobody's arrangement is added to and a widget they
    // removed does not come back.
    LaunchedEffect(layoutDefaultsVersion, widgetIds, homeRoleHeld, clockDefaultSeeded) {
        if (clockDefaultSeeded) return@LaunchedEffect
        if (layoutDefaultsVersion == null) return@LaunchedEffect
        if (layoutDefaultsVersion != 1 || widgetIds.isNotEmpty()) {
            app.prefs.setClockDefaultSeeded(true)
            return@LaunchedEffect
        }
        if (!homeRoleHeld) return@LaunchedEffect
        val manager = AppWidgetManager.getInstance(context)
        val id = app.widgetHost.allocateAppWidgetId()
        val bound = runCatching {
            manager.bindAppWidgetIdIfAllowed(id, ClockWidgetProvider.componentName(context))
        }.getOrDefault(false)
        if (!bound) {
            // The role can still be in the middle of changing hands; the id is given back and
            // the next resume tries again.
            runCatching { app.widgetHost.deleteAppWidgetId(id) }
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) { ClockWidgetProvider.render(context, manager, id) }
        app.prefs.addWidgetId(id)
        // The provider is known here, at bind time — see widgetProviders on why it is written.
        app.prefs.setWidgetProvider(id, ClockWidgetProvider.componentName(context).packageName)
        app.prefs.setClockDefaultSeeded(true)
    }
    val welcomeSeen by app.prefs.welcomeSeen.collectAsState(initial = true)
    val hasCustomLayout by app.prefs.hasCustomLayout.collectAsState(initial = true)
    val hasCustomFavoritesTop by app.prefs.hasCustomFavoritesTop.collectAsState(initial = true)
    var settingsTick by remember { mutableIntStateOf(0) }
    // Bumped on every package event, so the widget pages re-read their provider: a frozen
    // provider reads null and shows the dead page, and only a fresh read brings it back when
    // it unfreezes. The ids do not change either way, so nothing else would recompose them.
    val contentColor = rememberContentColor(textColorMode, textColorCustom)
    StatusBarIconTint(contentColor, navController.currentDestination?.route == "home")

    val appsByKey = remember(allApps) { allApps.associateBy { it.key } }
    val appTags by app.prefs.appTags.collectAsState(initial = emptyMap())
    val autoFrequentWords by app.prefs.autoFrequentWords.collectAsState(initial = emptySet())
    val autoFrequentTag by app.prefs.autoFrequentTag.collectAsState(initial = false)
    // The name of the auto tag in this language. Stored as-is: tags are user data, and one
    // named in this language stays put when the language changes.
    val frequentTag = stringResource(R.string.tag_frequent)

    /** The keys that should carry the "frequently used" tag right now: five most-used non-favorites. */
    fun topFrequentKeys(): Set<String> = appsByKey.values
        .filter { it.kind == EntryKind.APP && it.key !in favoriteKeys && (launchCounts[it.key] ?: 0) > 0 }
        .sortedByDescending { launchCounts[it.key] ?: 0 }
        .take(FREQUENT_TAG_COUNT)
        .map { it.key }
        .toSet()

    // Follows the counts: whoever enters the top five gains the tag, whoever leaves loses it.
    // Keyed on what decides membership, not on the tags themselves, so writing them does not
    // loop. Strips every language's word first, or a language switch leaves two tags behind.
    LaunchedEffect(autoFrequentTag, launchCounts, favoriteKeys, frequentTag) {
        if (!autoFrequentTag) return@LaunchedEffect
        app.prefs.recordAutoFrequentWord(frequentTag)
        val top = topFrequentKeys()
        // One edit for the whole pass: per-app writes fanned out a DataStore write per app.
        val current = appTags
        val reserved = autoTagWords(context) + autoFrequentWords
        var changed = false
        val next = HashMap<String, Set<String>>(current)
        appsByKey.values.forEach { a ->
            if (a.kind != EntryKind.APP) return@forEach
            val have = current[a.key] ?: emptySet()
            val wantBase = have - reserved
            val want = if (a.key in top) wantBase + frequentTag else wantBase
            if (want != have) {
                changed = true
                if (want.isEmpty()) next.remove(a.key) else next[a.key] = want
            }
        }
        if (changed) app.prefs.setAllAppTags(next)
    }
    // The number the hidden-apps screen itself arrives at, rather than the size of the stored
    // set: that screen lists rows, and a hidden app inside a locked private space has no row.
    // Counting the stored set in the subtitle says out loud how many apps are in there.
    val hiddenShownCount = remember(allApps, hiddenApps) { allApps.count { it.key in hiddenApps } }
    val frozenShownCount = remember(allApps, freezeApplied) {
        // What is frozen right now, not the size of the list: a whole list can be waiting to
        // be triggered, and saying "twelve frozen" then would be a lie. Counted by package:
        // one frozen app can have a row of its own and a pinned shortcut beside it.
        allApps.asSequence()
            .map { it.packageName }
            .filter { it in freezeApplied }
            .distinct()
            .count()
    }
    val foldersById = remember(folders) { folders.associateBy { it.id } }

    // A favorites row is an app or a folder; both come out of the same ordered token list.
    //
    // Or out of what has actually been opened, when the section is set to keep itself. The rows
    // are the same rows either way — it is the list that is computed, not what is drawn from it
    // — so nothing downstream knows or cares which of the two it was handed.
    //
    // Folders are not in the computed list: a folder is something someone made, and there is no
    // count of openings that would put one together.
    val favoriteEntries = remember(
        favoritesSource,
        favoriteKeys,
        appsByKey,
        foldersById,
        hiddenApps,
        privateSpace,
        if (favoritesSource == FavoritesSource.FREQUENT) launchCounts else emptyMap(),
        frequentCount,
        frequentExcluded,
        frequentPinned,
    ) {
        if (favoritesSource == FavoritesSource.FREQUENT) {
            val eligible = appsByKey.values.filter {
                it.key !in hiddenApps && !privateSpace.conceals(it.key)
            }
            val pinnedInOrder = frequentPinned.mapNotNull { appsByKey[it] }
                .filter { it.key !in hiddenApps && !privateSpace.conceals(it.key) }
                .sortedWith(
                    compareBy<AppInfo> { it.label.lowercase(java.util.Locale.ROOT) }
                        .thenBy { it.key }
                )
                .map { it.key }
            frequentHomeKeys(
                pinnedInOrder,
                launchCounts,
                frequentExcluded,
                frequentPinned,
                eligible.mapTo(mutableSetOf()) { it.key },
                appsByKey.mapValues { it.value.label },
                frequentCount,
            ).mapNotNull { appsByKey[it] }
                .map { FavoriteEntry.App(it) }
        } else {
            favoriteKeys.mapNotNull { token ->
                if (token in hiddenApps) return@mapNotNull null
                val folderId = folderIdFromToken(token)
                if (folderId != null) {
                    foldersById[folderId]?.let { FavoriteEntry.FolderRef(it) }
                } else {
                    appsByKey[token]?.let { FavoriteEntry.App(it) }
                }
            }
        }
    }

    // Situational rules: which favorites the phone's own state takes off the home screen.
    // The monitor is only started while some rule is on, so an ordinary install never asks the
    // network or the audio stack anything.
    val rulesActive = favoriteRules.any { it.enabled && it.tokens.isNotEmpty() }
    val ruleContext = if (rulesActive) rememberRuleContext(dailyOpens) else null
    val hiddenFavoriteTokens = remember(favoriteRules, ruleContext) {
        if (ruleContext == null) emptySet() else favoriteRules.hiddenTokens(ruleContext)
    }
    val shownFavoriteEntries = remember(favoriteEntries, hiddenFavoriteTokens) {
        if (hiddenFavoriteTokens.isEmpty()) {
            favoriteEntries
        } else {
            favoriteEntries.filterNot { entry ->
                val token = when (entry) {
                    is FavoriteEntry.App -> entry.app.key
                    is FavoriteEntry.FolderRef -> folderToken(entry.folder.id)
                }
                token in hiddenFavoriteTokens
            }
        }
    }

    // Rasterise icons in the background so opening the A-Z list doesn't have to. Favorites and
    // folder members go first: they are what the home screen needs before anything else.
    val listIconPx = with(LocalDensity.current) { iconSizeDp.dp.roundToPx() }
    val priorityKeys = remember(favoriteKeys, folders) {
        favoriteKeys.toSet() + folders.flatMap { it.apps }
    }
    // Same style the rows will ask for, or the warm pass fills the cache under keys nothing
    // then looks up, and every icon is rasterised twice.
    val iconCfg = LocalIconConfig.current
    val scheme = MaterialTheme.colorScheme
    val iconStyle = remember(iconCfg, scheme) {
        IconStyle(
            shape = iconCfg.shape,
            themed = iconCfg.themed,
            background = scheme.primaryContainer.toArgb(),
            foreground = scheme.onPrimaryContainer.toArgb(),
        )
    }
    LaunchedEffect(allApps, iconPackPackage, iconOverrides, listIconPx, priorityKeys, iconStyle) {
        warmIconCache(context, allApps, iconPackPackage, iconOverrides, listIconPx, iconStyle, priorityKeys)
    }

    // Written through the document picker rather than to a path of our own: the file is the
    // user's to keep, and this way it lands wherever they keep things without the app asking
    // for storage it otherwise never needs.
    // A settings export names the apps the owner arranged, and the ones hidden or locked. It
    // leaves the phone as plain text unless a password is given here.
    var exportAsk by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportEncrypt by remember { mutableStateOf(true) }
    var importAsk by remember { mutableStateOf(false) }
    var importCipher by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var importWrong by remember { mutableStateOf(false) }

    fun finishImport(text: String) {
        scope.launch {
            var dropped = 0
            val ok = app.prefs.importJson(text) { dropped = it }
            // A shortcut lives on the launcher's behalf rather than in the file, so a
            // restored favorite naming one comes back as a row that resolves to nothing
            // until the system is asked for it again. Done here, right after the file is
            // in place, and before the reload the shortcut change triggers.
            if (ok) {
                val restored = withContext(Dispatchers.IO) {
                    runCatching { app.prefs.favorites.first() }.getOrDefault(emptyList())
                }
                withContext(Dispatchers.Default) { app.appRepository.repinShortcuts(restored) }
            }
            Toast.makeText(
                context,
                when {
                    !ok -> resources.getString(R.string.settings_backup_failed)
                    // Saying "done" over a file whose entries were dropped leaves the user
                    // wondering why half their settings look wrong.
                    dropped > 0 -> resources.getString(R.string.settings_import_partial, dropped)
                    else -> resources.getString(R.string.settings_import_done)
                },
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            // Every state but Absent strips, including the ones with no serial to strip by:
            // an unreadable space is the case most in need of it, and it is the case a strip
            // keyed on the serial does nothing in.
            val stripOtherProfiles = privateSpace.stripsOtherProfiles
            val omittedPrivateSpace = withContext(Dispatchers.IO) {
                runCatching {
                    val result = app.prefs.exportJson(stripOtherProfiles)
                    val payload = if (exportEncrypt && exportPassword.isNotBlank()) {
                        BackupCrypto.encrypt(result.json, exportPassword.toCharArray())
                    } else {
                        result.json
                    }
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
                        ?: return@runCatching null
                    result.omittedPrivateSpace
                }.getOrNull()
            }
            Toast.makeText(
                context,
                when (omittedPrivateSpace) {
                    null -> R.string.settings_backup_failed
                    true -> R.string.settings_export_done_private_omitted
                    false -> R.string.settings_export_done
                },
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    // Capped read: the size limit has to bite before the whole file is in
                    // the heap, not after it (ImportLimits.read returns null past the cap).
                    // `use` closes the descriptor whether the read finishes, bails at the cap
                    // or throws — ImportLimits.read only counts bytes and never closes.
                    context.contentResolver.openInputStream(uri)
                        ?.use { ImportLimits.read(it) }
                }.getOrNull()
            }
            if (text == null) {
                Toast.makeText(context, R.string.settings_backup_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            if (BackupCrypto.isEncrypted(text)) {
                importWrong = false
                importPassword = ""
                importCipher = text
                importAsk = true
            } else {
                finishImport(text)
            }
        }
    }

    if (exportAsk) {
        AlertDialog(
            onDismissRequest = { exportAsk = false },
            title = { Text(stringResource(R.string.settings_export_encrypt_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.settings_export_encrypt_body))
                    OutlinedTextField(
                        value = exportPassword,
                        onValueChange = { exportPassword = it.take(64) },
                        label = { Text(stringResource(R.string.settings_export_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (exportPassword.isBlank()) {
                        Text(
                            stringResource(R.string.settings_export_password_hint),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = exportPassword.isNotBlank(),
                    onClick = {
                        exportEncrypt = true
                        exportAsk = false
                        exportLauncher.launch("deluge-launcher-settings.json")
                    },
                ) { Text(stringResource(R.string.settings_export_encrypt_action)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    exportEncrypt = false
                    exportPassword = ""
                    exportAsk = false
                    exportLauncher.launch("deluge-launcher-settings.json")
                }) { Text(stringResource(R.string.settings_export_plain)) }
            },
        )
    }

    if (importAsk) {
        AlertDialog(
            onDismissRequest = { importAsk = false },
            title = { Text(stringResource(R.string.settings_import_password_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.settings_import_password_body))
                    OutlinedTextField(
                        value = importPassword,
                        onValueChange = { importPassword = it.take(64); importWrong = false },
                        label = { Text(stringResource(R.string.settings_export_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    if (importWrong) {
                        Text(
                            stringResource(R.string.settings_import_password_wrong),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = importPassword.isNotBlank(),
                    onClick = {
                        // PBKDF2 at 600k rounds takes a noticeable moment by design; run it
                        // off the frame thread instead of freezing the dialog.
                        val entered = importPassword.toCharArray()
                        scope.launch {
                            val plain = withContext(Dispatchers.IO) {
                                BackupCrypto.decrypt(importCipher, entered)
                            }
                            entered.fill('\u0000')
                            if (plain == null) {
                                importWrong = true
                            } else {
                                importAsk = false
                                importPassword = ""
                                finishImport(plain)
                            }
                        }
                    },
                ) { Text(stringResource(R.string.settings_import_action)) }
            },
            dismissButton = {
                TextButton(onClick = { importAsk = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // The watcher is a foreground service, so its notification is the only evidence it is
    // running. Ask when the feature is switched on, and carry on either way: freezing itself
    // never needs the permission.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // The service started before the answer, so its first notification was dropped.
        if (granted) scope.launch {
            if (app.prefs.freezeAutoEnabledNow()) {
                FreezeAutoService.sync(context, enabled = true)
            }
        }
    }

    val settings = HomeSettings(
        iconSizeDp = iconSizeDp,
        labelSizeSp = labelSizeSp,
        itemSpacingDp = itemSpacingDp,
        sidePaddingDp = sidePaddingDp,
        nowPlayingHeightDp = nowPlayingHeightDp,
        nowPlayingEnabled = nowPlayingEnabled,
        edgeSide = edgeSide,
        scrubStyle = scrubStyle,
        scrubBubbleShape = scrubBubbleShape,
        rippleParams = rippleParams,
        widgetsStacked = widgetsStacked,
        azStripVisibility = azStripVisibility,
        azStripSide = azStripSide,
        shortcutSwipe = shortcutSwipe,
        showAlphabet = showAlphabet,
        alignment = alignment,
        appListAlignment = appListAlignment,
        iconSide = iconSide,
        widgetSidePaddingDp = widgetSidePaddingDp,
        widgetOffsetXDp = widgetOffsetXDp,
        edgeZoneWidthDp = edgeZoneWidthDp,
        swipeUpOpensAppList = swipeUpAction == EntryKeys.APP_LIST,
        swipeUpAction = swipeUpAction,
        swipeDownAction = swipeDownAction,
        appListSearch = appListSearchEnabled,
        appListSearchBottom = appListSearchBottom,
        sectionTopPercent = sectionTopPercent,
        closeFolderOnLaunch = closeFolderOnLaunch,
        showListHeaders = showListHeaders,
        showSettingsRow = showSettingsRow,
        appListFolders = appListFolders,
        folderList = FolderListOptions(appListFoldersAtTop, appListHideFolderApps),
        releaseToLaunch = releaseToLaunch,
        showFavoriteIcons = showFavoriteIcons,
        favoritesEverSet = favoritesEverSet,
        edgeZoneBandOnly = edgeZoneBandOnly,
        holdScroll = holdScroll,
        stripFollowsPastEnds = stripFollowsPastEnds,
        dimOthersScrubbing = dimOthersScrubbing,
        markWorkApps = markWorkApps,
        textShadow = textShadow,
        textShadowStrength = textShadowStrength,
        compactTapArea = compactTapArea,
        stayAfterPrivateUnlock = stayAfterPrivateUnlock,
        privateSpaceSection = privateSpaceSection,
        recentSection = recentSection,
        recentSectionCount = recentSectionCount,
        edgeZoneInsetDp = edgeZoneInsetDp,
        edgeZoneInsetAuto = edgeZoneInsetAuto,
        webSearchFallback = webSearchFallback,
        swipeUpOpensSearch = swipeUpOpensSearch,
        holdScrollSpeed = holdScrollSpeed,
        favoritesSource = favoritesSource,
        appListSearchHidden = appListSearchHidden,
        // Screenshot disguise always hides the status bar, whatever the setting says.
        hideStatusBarAppList = hideStatusBarAppList || screenshotMode,
        hideStatusBar = hideStatusBar || screenshotMode,
        sortByUsage = sortByUsage,
        quickLaunchLeft = quickLaunchLeftKey?.let { appsByKey[it] },
        quickLaunchRight = quickLaunchRightKey?.let { appsByKey[it] },
        quickLaunchLeftAction = quickLaunchLeftAction,
        quickLaunchRightAction = quickLaunchRightAction,
        // Both flows start null/true so nothing is centered or offered before the stored
        // answer arrives; a legacy install is stamped 0 and never enters either path.
        centerFavorites = layoutDefaultsVersion == 1 && !hasCustomFavoritesTop,
        dimWallpaperAlpha = dimWallpaperAlpha,
        dimHomeAlpha = dimHomeAlpha,
        dimColor = dimColor,
        hapticFeedback = hapticFeedback,
        showFavoriteLabels = showFavoriteLabels,
        doubleTapToLock = doubleTapToLock,
        contentColor = contentColor,
        frozenLook = frozenLook,
        pinchToResize = pinchToResize,
        reduceMotion = reduceMotion,
        homeTwoColumnPortrait = homeTwoColumnPortrait,
        homeTwoColumnLandscape = homeTwoColumnLandscape,
        listTwoColumnPortrait = listTwoColumnPortrait,
        listTwoColumnLandscape = listTwoColumnLandscape,
    )

    var pendingIconTarget by remember { mutableStateOf<String?>(null) }

    val pickImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = pendingIconTarget
        if (uri != null && target != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val folderId = folderIdFromToken(target)
            val previous = if (folderId != null) {
                folders.firstOrNull { it.id == folderId }?.icon
            } else {
                iconOverrides[target]
            }
            val stillUsed = previous != null && (
                iconOverrides.any { (other, icon) -> icon == previous && (folderId != null || other != target) } ||
                    folders.any { other -> other.icon == previous && other.id != folderId }
                )
            if (previous != null && !stillUsed && !previous.startsWith(ICON_PACK_OVERRIDE_PREFIX) && previous != uri.toString()) {
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(previous),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
            scope.launch {
                if (folderId != null) {
                    app.prefs.setFolderIcon(folderId, uri.toString())
                } else {
                    app.prefs.setIconOverride(target, uri.toString())
                }
            }
        }
        pendingIconTarget = null
    }

    // The folder a widget being picked is for. Held here rather than passed through the
    // picker, which only knows about widget ids.
    var folderWidgetTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val widgetPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
            val folderId = folderWidgetTarget
            folderWidgetTarget = null
            if (id != -1 && folderId != null) {
                scope.launch { app.prefs.addFolderWidget(folderId, id) }
            } else if (id != -1) {
                // Appended rather than replacing: picking a widget now adds a page.
                scope.launch {
                    app.prefs.addWidgetId(id)
                    // The provider is known here, at bind time — see widgetProviders.
                    AppWidgetManager.getInstance(context).getAppWidgetInfo(id)
                        ?.let { app.prefs.setWidgetProvider(id, it.provider.packageName) }
                }
            }
        } else {
            folderWidgetTarget = null
        }
    }

    val widgetActions = remember {
        WidgetSlotActions(
            onAddWidget = { widgetPickerLauncher.launch(Intent(context, WidgetPickerActivity::class.java)) },
            onRemoveWidget = { id ->
                scope.launch {
                    // Releasing the host id matters: left allocated, its provider keeps
                    // broadcasting updates to a widget nobody can see.
                    if (id > 0) app.widgetHost.deleteAppWidgetId(id)
                    app.prefs.removeWidgetId(id)
                }
            },
            onWidgetSettings = { id ->
                val configure = AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.configure
                if (configure != null) {
                    val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    }
                    runCatching { context.startActivity(intent) }
                }
            },
            onAppInfo = { id ->
                AppWidgetManager.getInstance(context).getAppWidgetInfo(id)
                    ?.let { app.appRepository.openAppInfo(it.provider.packageName) }
            },
            onResize = { newHeight -> scope.launch { app.prefs.setWidgetHeightDp(newHeight) } },
            onSetAutoHeight = { on -> scope.launch { app.prefs.setWidgetHeightAuto(on) } },
            // Null while the height is automatic, so the menu offers no reset for it.
            onResetHeight = if (hasCustomWidgetHeight) {
                { scope.launch { app.prefs.clearWidgetHeightDp() } }
            } else {
                null
            },
            onOpenSettings = { navController.navigate("settings") },
            onAddWidgetToFolder = { folderId ->
                folderWidgetTarget = folderId
                widgetPickerLauncher.launch(Intent(context, WidgetPickerActivity::class.java))
            },
            onRemoveFolderWidget = { folderId, id ->
                scope.launch {
                    if (id > 0) runCatching { app.widgetHost.deleteAppWidgetId(id) }
                    app.prefs.removeFolderWidget(folderId, id)
                }
            },
            onResizeFolderWidget = { folderId, id, height ->
                scope.launch { app.prefs.setFolderWidgetHeight(folderId, id, height) }
            },
            onSetFolderNowPlaying = { folderId, on ->
                scope.launch { app.prefs.setFolderNowPlaying(folderId, on) }
            },
            onSwapWidgets = { a, b -> scope.launch { app.prefs.swapWidgetIds(a, b) } },
        )
    }

    // HOME has to unwind the whole stack. The equivalent effect inside the home destination
    // can't do this: that destination isn't composed while Settings is on screen.
    // Drained to the last screen rather than popped to a named one: the stack can hold
    // "home" twice (home -> settings -> home), and popping to the name keeps the middle.
    LaunchedEffect(homeIntentTick) {
        if (homeIntentTick > 0 && navController.currentDestination?.route != "home") {
            while (navController.popBackStack()) { /* unwind fully */ }
        }
    }

    // System BACK walks the stack, one screen at a time. Without this it reached the Activity
    // and finished it, dropping straight to the home screen from any settings screen — the
    // screens above home are the launcher's own, so back has to mean back.
    BackHandler(enabled = navController.stack.size > 1) { navController.popBackStack() }

    // Long-press one app to narrow the launcher to it. Validation happens here rather than in
    // the menu so both the home and the app list share one answer; a target that is frozen,
    // locked or hidden stays a normal app until the owner lifts that state.
    val startFocus: (AppInfo) -> Unit = { entry ->
        fun say(res: Int) = Toast.makeText(context, res, Toast.LENGTH_LONG).show()
        val secure = runCatching {
            context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        }.getOrDefault(false)
        when {
            entry.kind != EntryKind.APP || entry.userSerial != 0L -> Unit
            entry.packageName == context.packageName -> Unit
            entry.frozen != null || entry.freezeKey in freezeApplied -> say(R.string.focus_needs_thaw)
            entry.lockedBy(lockedApps) -> say(R.string.focus_needs_unlock)
            entry.suspended || entry.quietProfile || entry.key in hiddenApps -> say(R.string.focus_failed)
            !secure -> say(R.string.app_lock_no_device_lock)
            else -> scope.launch {
                app.prefs.setFocus(
                    FocusSession(
                        active = true,
                        targetKey = entry.key,
                        packageName = entry.packageName,
                        label = entry.label,
                    )
                )
                val opened = runCatching { app.appRepository.launch(entry) }.getOrDefault(false)
                if (!opened) {
                    app.prefs.setFocus(FocusSession())
                    say(R.string.focus_failed)
                }
            }
        }
    }

    // The packages whose freeze can leave nothing to tap on. Asked once here and handed
    // down, so a menu on any screen can ask before acting without carrying a dialog itself.
    val bricking = remember { FreezeProtection.loadBearing(context) }
    val brickWarning = remember(bricking) { BrickWarningState(bricking) }
    // Screens at the method-size limit reach it through the holder instead of the local. Set
    // for as long as this host is composed and dropped on the way out, so no pending dialog
    // outlives the screen that would draw it.
    DisposableEffect(brickWarning) {
        BrickWarningHolder.current = brickWarning
        onDispose {
            if (BrickWarningHolder.current === brickWarning) {
                BrickWarningHolder.current = NoBrickWarning
            }
        }
    }
    CompositionLocalProvider(
        LocalFocusStarter provides startFocus,
        LocalBrickWarning provides brickWarning,
    ) {
    RouterHost(router = navController) {
        composable("home") {
            // Fake names for the screenshot disguise, or nothing. Scoped to home and its
            // list: the management screens keep real names and icons.
            CompositionLocalProvider(LocalScreenshotNames provides disguise) {
            val networkActions = rememberNetworkActions(app) {
                navController.navigate("settings/network")
            }
            CompositionLocalProvider(LocalNetworkActions provides networkActions) {
            HomeRoute(
                cornerButtonApp = cornerButtonKey?.takeIf { it != EntryKeys.SEARCH }?.let { appsByKey[it] },
                cornerButtonIsSearch = cornerButtonKey == EntryKeys.SEARCH,
                autoKeyboard = autoKeyboard,
                lastLetterToLine = lastLetterToLine,
                notificationPanelEnabled = notificationPanel,
                app = app,
                homeIntentTick = homeIntentTick,
                typedToSearch = typedToSearch,
                onTypedToSearchHandled = onTypedToSearchHandled,
                settings = settings,
                homePaddings = homePaddings,
                favorites = shownFavoriteEntries,
                appsByKey = appsByKey,
                folders = folders,
                favoriteKeys = favoriteKeys,
                hiddenApps = hiddenApps,
                nameOverrides = nameOverrides,
                widgetIds = widgetIds,
                widgetPosition = widgetPosition,
                widgetHeightDp = effectiveWidgetHeightDp,
                widgetActions = widgetActions,
                widgetTick = widgetTick,
                launchCounts = launchCounts,
                frequentPinned = frequentPinned,
                // Both flows start at a value that shows nothing, so the dialog can't flash
                // before the stored answer arrives. A legacy install is stamped 0 and never
                // qualifies.
                showWelcome = layoutDefaultsVersion == 1 && !welcomeSeen,
                // Asked again every time HOME is pressed, since changing it is done outside
                // this app and the answer moves while the card is on screen. isRoleHeld is
                // a binder call, so it is keyed to the HOME tick rather than run per frame.
                showDefaultPrompt = !defaultPromptDismissed &&
                    !remember(homeIntentTick) { isDefaultHome(context) },
                onDismissDefaultPrompt = { scope.launch { app.prefs.dismissDefaultPrompt() } },
                onOpenHomeSettings = {
                    settingsTick++
                    val opened = runCatching {
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                        true
                    }.getOrDefault(false)
                    if (!opened) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                    }
                },
                onWelcomeDismissed = {
                    scope.launch {
                        app.prefs.applyNewInstallDefaults()
                        app.prefs.setWelcomeSeen(true)
                    }
                },
                scrubBandFractions = scrubBand,
                onSetScrubBand = { top, height -> scope.launch { app.prefs.setScrubBand(top, height) } },
                onClearScrubBand = { scope.launch { app.prefs.clearScrubBand() } },
                onPeekStatusBar = onPeekStatusBar,
                onAppListVisibleChange = onAppListVisibleChange,
                onTogglePrivateSpace = {
                    scope.launch {
                        val locked = app.appRepository.togglePrivateSpace()
                        // Taken after the system has answered, not before: on a phone with a
                        // screen lock the authentication in front of an unlock takes as long
                        // as the person does, and a pass held open across it would supersede
                        // every reload started while the dialog was up.
                        val pass = reloadOrder.begin()
                        // Granted means locked, and locked is concealed here and now: the
                        // broadcast that says so arrives well after the profile has stopped.
                        if (locked != null) adoptPrivateSpace(locked, pass)
                        clearIconDiskCache(context)
                        // Enumerated against the lock rather than against what the system says
                        // this instant, which for the next moment is still an open space.
                        reloadApps(locked, pass)
                    }
                },
                onAppsChanged = {
                    scope.launch { reloadApps(known = null, pass = reloadOrder.begin()) }
                },
                onNavigate = { route -> navController.navigate(route) },
                disguiseNames = disguise ?: emptyMap(),
            )
            }
        }

        composable("notifications") {
            // Granted in system Settings and returned from with BACK: re-read on resume, the
            // same reason the settings screen does.
            val panelLifecycle = LocalLifecycleOwner.current
            var panelResumeTick by remember { mutableStateOf(0) }
            DisposableEffect(panelLifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) panelResumeTick++
                }
                panelLifecycle.lifecycle.addObserver(observer)
                onDispose { panelLifecycle.lifecycle.removeObserver(observer) }
            }
            val listenerGranted = remember(homeIntentTick, panelResumeTick) {
                isListenerEnabled(context)
            }
            // One app per `package|u<serial>`, the same identity a notification carries.
            val appsByAppKey = remember(allApps) {
                allApps
                    .filter { it.kind == EntryKind.APP }
                    .associateBy { it.packageName + "|u" + it.userSerial }
            }
            val requestUnlock = rememberAppLockRequest()
            // A locked app's notifications are not shown at all: the text would be readable
            // here, and the card's content intent would open the app without asking. While
            // the lock list is still loading, nothing is shown rather than everything.
            val visiblePanelEntries = lockedAppsOrNull?.let { locked ->
                panelEntries.filter { entry ->
                    val appInfo = appsByAppKey[entry.appKey]
                    val isLocked = appInfo?.lockedBy(locked)
                        ?: isPackageLocked(locked, entry.packageName, entry.userSerial)
                    !isLocked
                }
            } ?: emptyList()
            NotificationPanelScreen(
                entries = visiblePanelEntries,
                appsByAppKey = appsByAppKey,
                accessGranted = listenerGranted,
                panelEnabled = notificationPanel,
                onOpenNotification = { entry, appInfo ->
                    val locked = appInfo?.lockedBy(lockedApps)
                        ?: isPackageLocked(lockedApps, entry.packageName, entry.userSerial)
                    val label = appInfo?.label ?: entry.packageName
                    fun open() {
                        scope.launch {
                            val revealed = if (locked || !lockLoaded) {
                                withContext(Dispatchers.IO) {
                                    app.appRepository.revealForLock(entry.packageName, entry.userSerial)
                                }
                            } else {
                                true
                            }
                            if (!revealed) {
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.app_lock_reveal_failed, label),
                                    Toast.LENGTH_LONG,
                                ).show()
                                return@launch
                            }
                            // The content intent lands on the screen the app chose. Only
                            // when it cannot be sent does the launcher's own row take over.
                            val opened = NotificationGateway.open(context, entry)
                            val launched = if (!opened && appInfo != null) {
                                app.appRepository.launch(appInfo)
                            } else {
                                opened
                            }
                            if (!launched && (locked || !lockLoaded)) {
                                // A failed open must not leave the app revealed.
                                withContext(Dispatchers.IO) {
                                    app.appRepository.rehideLockedApps()
                                }
                            }
                            if (opened && entry.dismissOnOpen) {
                                NotificationGateway.dismiss(entry.notificationKey)
                            }
                            if (!launched) {
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.notification_open_failed),
                                    Toast.LENGTH_LONG,
                                ).show()
                                return@launch
                            }
                            if (locked) app.appRepository.scheduleRevealCheck(entry.packageName)
                            navController.popBackStack()
                        }
                    }
                    if (!lockLoaded ||
                        (locked && (appInfo == null ||
                            !AppLock.isOpen(appInfo.key, appLockTimeout)))
                    ) {
                        requestUnlock(label) { open() }
                    } else {
                        open()
                    }
                },
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                onBack = { navController.popBackStack() },
            )
            }
        }

        composable("settings") {
            // Package-manager query, five of them: off the composition thread or the settings
            // screen drops frames on its way in.
            var iconPacks by remember { mutableStateOf(emptyList<IconPackRepository.IconPackInfo>()) }
            LaunchedEffect(Unit) {
                iconPacks = withContext(Dispatchers.Default) {
                    app.iconPackRepository.getInstalledIconPacks()
                }
            }
            // Same grant, same staleness as on home: re-check on resume, since the user
            // grants it in system Settings and comes back with BACK, not HOME.
            val settingsLifecycle = LocalLifecycleOwner.current
            var settingsResumeTick by remember { mutableStateOf(0) }
            DisposableEffect(settingsLifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        settingsResumeTick++
                        // Same heal-or-nudge as home: the grant screen is reached from
                        // here, and coming back is a resume, not a HOME intent.
                        SystemUi.refreshAccessibilityBinding(context)
                    }
                }
                settingsLifecycle.lifecycle.addObserver(observer)
                onDispose { settingsLifecycle.lifecycle.removeObserver(observer) }
            }
            val listenerEnabled = remember(homeIntentTick, settingsResumeTick) { isListenerEnabled(context) }
            // The Settings app rather than whatever happens to sort first: a stable,
            // recognizable icon to judge a size against on every device. Resolved off the
            // composition thread: resolveActivity is a binder call.
            var previewApp by remember { mutableStateOf<AppInfo?>(null) }
            LaunchedEffect(allApps) {
                previewApp = withContext(Dispatchers.Default) {
                    val settingsPkg = runCatching {
                        @Suppress("DEPRECATION")
                        context.packageManager.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)
                            ?.activityInfo?.packageName
                    }.getOrNull()
                    allApps.firstOrNull { it.packageName == settingsPkg }
                        ?: allApps.firstOrNull { it.packageName == "com.android.settings" }
                        ?: allApps.firstOrNull()
                }
            }
            // Asked again whenever the launcher is returned to, since changing it is the
            // whole point of the row and the answer changes outside this app. Resolved off
            // the composition thread: resolveActivity is a binder call.
            var isDefaultLauncher by remember { mutableStateOf(false) }
            LaunchedEffect(homeIntentTick, settingsTick) {
                isDefaultLauncher = withContext(Dispatchers.Default) {
                    runCatching {
                        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        context.packageManager
                            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                            ?.activityInfo?.packageName == context.packageName
                    }.getOrDefault(false)
                }
            }
            // Split out to stay under the JVM's 64 KB per-method limit; a local @Composable
            // function lets Kotlin pass captured variables itself.
            @Composable
            fun buildActionsA() = SettingsActionsA(
                    onSetNotificationPreview = { scope.launch { app.prefs.setNotificationPreview(it) } },
                    onSetNotificationTextSp = { scope.launch { app.prefs.setNotificationTextSp(it) } },
                    onSetNotificationPanel = { scope.launch { app.prefs.setNotificationPanel(it) } },
                    onSetShowFavoriteIcons = { scope.launch { app.prefs.setShowFavoriteIcons(it) } },
                    onSetTextShadowStrength = { scope.launch { app.prefs.setTextShadowStrength(it) } },
                    onSetStayAfterPrivateUnlock = { scope.launch { app.prefs.setStayAfterPrivateUnlock(it) } },
                    onSetCompactTapArea = { scope.launch { app.prefs.setCompactTapArea(it) } },
                    onSetPrivateSpaceSection = { scope.launch { app.prefs.setPrivateSpaceSection(it) } },
                    onSetRecentSection = { scope.launch { app.prefs.setRecentSection(it) } },
                    onSetRecentSectionCount = { scope.launch { app.prefs.setRecentSectionCount(it) } },
                    onSetTextShadow = { scope.launch { app.prefs.setTextShadow(it) } },
                    onSetEdgeZoneInsetAuto = { scope.launch { app.prefs.setEdgeZoneInsetAuto(it) } },
                    onSetEdgeZoneInsetDp = { scope.launch { app.prefs.setEdgeZoneInsetDp(it) } },
                    onSetMarkWorkApps = { scope.launch { app.prefs.setMarkWorkApps(it) } },
                    onSetDimOthersScrubbing = { scope.launch { app.prefs.setDimOthersScrubbing(it) } },
                    onSetWebSearchFallback = { scope.launch { app.prefs.setWebSearchFallback(it) } },
                    onSetSwipeUpOpensSearch = { scope.launch { app.prefs.setSwipeUpOpensSearch(it) } },
                    onSetHoldScroll = { scope.launch { app.prefs.setHoldScroll(it) } },
                    onSetStripFollowsPastEnds = { scope.launch { app.prefs.setStripFollowsPastEnds(it) } },
                    onSetHoldScrollSpeed = { scope.launch { app.prefs.setHoldScrollSpeed(it) } },
                    onSetEdgeZoneBandOnly = { scope.launch { app.prefs.setEdgeZoneBandOnly(it) } },
                    onSetShowSettingsRow = { scope.launch { app.prefs.setShowSettingsRow(it) } },
                    onSetAppListFolders = { scope.launch { app.prefs.setAppListFolders(it) } },
                    onSetAppListFoldersAtTop = { scope.launch { app.prefs.setAppListFoldersAtTop(it) } },
                    onSetAppListHideFolderApps = { scope.launch { app.prefs.setAppListHideFolderApps(it) } },
                    onSetReleaseToLaunch = { scope.launch { app.prefs.setReleaseToLaunch(it) } },
                    onSetShowListHeaders = { scope.launch { app.prefs.setShowListHeaders(it) } },
                    onSetNotificationBadges = { scope.launch { app.prefs.setNotificationBadges(it) } },
                    onSetFrozenLook = { scope.launch { app.prefs.setFrozenLook(it) } },
                    onSetAlwaysDark = { scope.launch { app.prefs.setAlwaysDark(it) } },
                    onSetAutoDark = { scope.launch { app.prefs.setAutoDark(it) } },
                    onSetCornerTapAction = { scope.launch { app.prefs.setCornerTapAction(it) } },
                    onSetCornerSwipeAction = { scope.launch { app.prefs.setCornerSwipeAction(it) } },
                    onSetNightStartHour = { scope.launch { app.prefs.setNightStartHour(it) } },
                    onSetNightEndHour = { scope.launch { app.prefs.setNightEndHour(it) } },
                    onSetPinchToResize = { scope.launch { app.prefs.setPinchToResize(it) } },
                    onSetReduceMotion = { scope.launch { app.prefs.setReduceMotion(it) } },
                    onSetSectionTopPercent = { scope.launch { app.prefs.setSectionTopPercent(it) } },
                    onSetCloseFolderOnLaunch = { scope.launch { app.prefs.setCloseFolderOnLaunch(it) } },
                    onSetOneFolderOpen = { scope.launch { app.prefs.setOneFolderOpen(it) } },
                    onSetHideNavBar = { scope.launch { app.prefs.setHideNavBar(it) } },
                    onSetFavoritesSource = { scope.launch { app.prefs.setFavoritesSource(it) } },
                    onSetFrequentCount = { scope.launch { app.prefs.setFrequentCount(it) } },
                    onSetScreenshotMode = { scope.launch { app.prefs.setScreenshotMode(it) } },
                    onSetDevScalePercent = { scope.launch { app.prefs.setDevScalePercent(it) } },
                    onSetIconPack = { scope.launch { app.prefs.setIconPackPackage(it) } },
                    onSetShowAppIcons = { scope.launch { app.prefs.setShowAppIcons(it) } },
                    onSetIconSize = { scope.launch { app.prefs.setIconSizeDp(it) } },
                    onSetLabelSize = { scope.launch { app.prefs.setLabelSizeSp(it) } },
                    onSetItemSpacing = { scope.launch { app.prefs.setItemSpacingDp(it) } },
                    onSetFont = { scope.launch { app.prefs.setFont(it) } },
                    onSetColorScheme = { scope.launch { app.prefs.setColorSchemeChoice(it) } },
                    onSetHideStatusBar = { scope.launch { app.prefs.setHideStatusBar(it) } },
                    onSetHideStatusBarAppList = { scope.launch { app.prefs.setHideStatusBarAppList(it) } },
                    onSetStatusBarPeekSeconds = { scope.launch { app.prefs.setStatusBarPeekSeconds(it) } },
                    onSetDimWallpaper = { scope.launch { app.prefs.setDimWallpaperAlpha(it) } },
                    onSetWallpaperBlur = { scope.launch { app.prefs.setWallpaperBlurDp(it) } },
            )

            // Split out to stay under the JVM's 64 KB per-method limit; a local @Composable
            // function lets Kotlin pass captured variables itself.
            @Composable
            fun buildActionsB() = SettingsActionsB(
                    onSetHapticFeedback = { scope.launch { app.prefs.setHapticFeedback(it) } },
                    onSetDimHome = { scope.launch { app.prefs.setDimHomeAlpha(it) } },
                    onSetShowFavoriteLabels = { scope.launch { app.prefs.setShowFavoriteLabels(it) } },
                    onSetTextColorMode = { scope.launch { app.prefs.setTextColorMode(it) } },
                    onSetTextColorCustom = { scope.launch { app.prefs.setTextColorCustom(it) } },
                    onSetDimColor = { scope.launch { app.prefs.setDimColor(it) } },
                    onSetAllowRotation = { scope.launch { app.prefs.setAllowRotation(it) } },
                    onSetShortcutSwipe = { scope.launch { app.prefs.setShortcutSwipe(it) } },
                            onExportSettings = { exportAsk = true },
                    onImportSettings = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onSetIconShape = { scope.launch { app.prefs.setIconShape(it); clearIconCache() } },
                    onSetThemedIcons = { scope.launch { app.prefs.setThemedIcons(it); clearIconCache() } },
                    // Copied in rather than referenced: a document URI is only as durable as the
                    // file behind it, and a font picked from Downloads would break the moment it
                    // was moved or cleaned up.
                    //
                    // A new name every time: the font on screen is mapped from its file, so
                    // writing the next one over it garbled the text until a restart (#110).
                    onPickFontFile = { uri ->
                        scope.launch {
                            val path = withContext(Dispatchers.IO) {
                                runCatching {
                                    val out = java.io.File(context.filesDir, "custom_font_${System.currentTimeMillis()}")
                                    context.contentResolver.openInputStream(uri)?.use { input ->
                                        out.outputStream().use { input.copyTo(it) }
                                    } ?: return@runCatching null
                                    // Proves it parses before anything starts drawing with it.
                                    runCatching { android.graphics.Typeface.createFromFile(out) }
                                        .onFailure { out.delete() }.getOrThrow()
                                    context.filesDir.listFiles()
                                        ?.filter { it.name.startsWith("custom_font") && it != out }
                                        ?.forEach { it.delete() }
                                    out.absolutePath
                                }.getOrNull()
                            }
                            if (path == null) {
                                Toast.makeText(context, R.string.font_custom_failed, Toast.LENGTH_SHORT).show()
                            } else {
                                app.prefs.setFontFile(path)
                                app.prefs.setFont(AppFont.CUSTOM)
                            }
                        }
                    },
                    onSetDoubleTapToLock = { scope.launch { app.prefs.setDoubleTapToLock(it) } },
                    onSetEdgeSide = { scope.launch { app.prefs.setEdgeSide(it) } },
                    onSetEdgeZoneWidth = { scope.launch { app.prefs.setEdgeZoneWidthDp(it) } },
                    onSetAzStripSide = { scope.launch { app.prefs.setAzStripSide(it) } },
                    onSetAzClearOfWidgets = { scope.launch { app.prefs.setAzClearOfWidgets(it) } },
                    onSetAzStripVisibility = { scope.launch { app.prefs.setAzStripVisibility(it) } },
                    onSetShowAlphabet = { scope.launch { app.prefs.setShowAlphabet(it) } },
                    onSetSortByUsage = { scope.launch { app.prefs.setSortByUsage(it) } },
                    onSetTwoColumn = { slot, v -> scope.launch { app.prefs.setTwoColumn(slot, v) } },
                    onSetAutoFrequentTag = {
                        scope.launch {
                            // Turning it off takes its tags back with it: they were its doing,
                            // and leaving them would freeze a ranking that no longer updates.
                            // Every language's word, in case the language moved since — plus
                            // every word ever recorded, for languages added after the set.
                            if (!it) {
                                val reserved = autoTagWords(context) + autoFrequentWords
                                appsByKey.values.forEach { a ->
                                    val current = appTags[a.key] ?: emptySet()
                                    val stripped = current - reserved
                                    if (stripped != current) app.prefs.setAppTags(a.key, stripped)
                                }
                            }
                            app.prefs.setAutoFrequentTag(it)
                        }
                    },
                    onSetAppListSearch = { scope.launch { app.prefs.setAppListSearchEnabled(it) } },
                    onSetAppListSearchBottom = { scope.launch { app.prefs.setAppListSearchBottom(it) } },
                    onSetAppListSearchHidden = { scope.launch { app.prefs.setAppListSearchHidden(it) } },
                    onOpenSlotPicker = { slot, kind ->
                        navController.navigate("slotpicker/" + slot.name + "/" + kind.name)
                    },
                    onSetQuickLaunchLeftAction = { scope.launch { app.prefs.setQuickLaunchAction(QuickLaunchSlot.LEFT, it) } },
                    onSetQuickLaunchRightAction = { scope.launch { app.prefs.setQuickLaunchAction(QuickLaunchSlot.RIGHT, it) } },
                    onSetLastLetterToLine = { scope.launch { app.prefs.setLastLetterToLine(it) } },
                    onSetAutoKeyboard = { scope.launch { app.prefs.setAutoKeyboard(it) } },
                    onSetAlignment = { scope.launch { app.prefs.setAlignment(it) } },
                    onSetAppListAlignment = { scope.launch { app.prefs.setAppListAlignment(it) } },
                    onSetIconSide = { scope.launch { app.prefs.setIconSide(it) } },
                    onSetNowPlayingEnabled = { scope.launch { app.prefs.setNowPlayingEnabled(it) } },
                    onOpenAccessibilitySettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onOpenAppInfo = {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.fromParts("package", context.packageName, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onOpenHiddenApps = { navController.navigate("settings/hidden") },
                    onOpenFreezeApps = { navController.navigate("settings/freeze") },
                    onOpenHomeSettings = {
                        settingsTick++
                        // The system screen, never a silent switch: which launcher runs is the
                        // user's to say and Android asks them properly.
                        val opened = runCatching {
                            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                            true
                        }.getOrDefault(false)
                        if (!opened) {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        }
                    },
                    onOpenFrequentExcluded = { navController.navigate("settings/frequentexcluded") },
                    onOpenFavorites = { navController.navigate("favorites") },
                    onOpenLanguage = { navController.navigate("settings/language") },
                    onOpenChangelog = { navController.navigate("settings/changelog") },
                    onCheckForUpdates = { checkForUpdates() },
                    onOpenReleasePage = { openReleasePage() },
                    onOpenNotificationSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onBack = { navController.popBackStack() },
            )

            val actionsA = buildActionsA()
            val actionsB = buildActionsB()
            // Root and Shizuku are probed off the composition thread: `su` can block on a
            // prompt. Only asked while double-tap locking is on, which is the only case the
            // settings row reports on.
            var lockGestureReady by remember { mutableStateOf(true) }
            LaunchedEffect(settingsResumeTick, doubleTapToLock) {
                lockGestureReady = if (!doubleTapToLock) true else withContext(Dispatchers.IO) {
                    SystemUi.canLockScreen(context)
                }
            }
            SettingsScreen(SettingsScreenModel(
                hiddenCount = hiddenShownCount,
                frozenCount = frozenShownCount,
                freezeEnabled = freezeEnabled,
                freezeHasAccess = freezeStatus.access != dev.delugelauncher.data.FreezeAccess.NONE,
                freezeAccessChecked = freezeStatus.checked,
                onOpenFreezeApps = { navController.navigate("settings/freeze") },
                freezeProtect = freezeProtect,
                onSetFreezeProtect = { enabled ->
                    scope.launch { app.prefs.setFreezeProtect(enabled) }
                },
                networkCount = networkApplied.size,
                networkHasAccess = freezeStatus.access != dev.delugelauncher.data.FreezeAccess.NONE,
                networkEnabled = networkMode.enabled,
                networkSupported = networkSupported,
                onOpenNetwork = { navController.navigate("settings/network") },
                externalControlEnabled = externalControlEnabled,
                onSetExternalControl = { enabled ->
                    scope.launch { app.prefs.setExternalControlEnabled(enabled) }
                },
                externalControlToken = externalControlToken,
                onRegenerateExternalToken = {
                    scope.launch { app.prefs.regenerateExternalControlToken() }
                },
                iconPacks = iconPacks,
                iconPackPackage = iconPackPackage,
                showAppIcons = showAppIcons,
                showFavoriteIcons = showFavoriteIcons,
                onSetShowFavoriteIcons = actionsA.onSetShowFavoriteIcons,
                showListHeaders = showListHeaders,
                showSettingsRow = showSettingsRow,
                appListFolders = appListFolders,
                appListFoldersAtTop = appListFoldersAtTop,
                onSetAppListFoldersAtTop = actionsA.onSetAppListFoldersAtTop,
                appListHideFolderApps = appListHideFolderApps,
                onSetAppListHideFolderApps = actionsA.onSetAppListHideFolderApps,
                releaseToLaunch = releaseToLaunch,
                onSetReleaseToLaunch = actionsA.onSetReleaseToLaunch,
                edgeZoneBandOnly = edgeZoneBandOnly,
                holdScroll = holdScroll,
                stripFollowsPastEnds = stripFollowsPastEnds,
                dimOthersScrubbing = dimOthersScrubbing,
                markWorkApps = markWorkApps,
                textShadow = textShadow,
                textShadowStrength = textShadowStrength,
                onSetTextShadowStrength = actionsA.onSetTextShadowStrength,
                compactTapArea = compactTapArea,
                stayAfterPrivateUnlock = stayAfterPrivateUnlock,
                onSetStayAfterPrivateUnlock = actionsA.onSetStayAfterPrivateUnlock,
                onSetCompactTapArea = actionsA.onSetCompactTapArea,
                privateSpaceSection = privateSpaceSection,
                onSetPrivateSpaceSection = actionsA.onSetPrivateSpaceSection,
                recentSection = recentSection,
                onSetRecentSection = actionsA.onSetRecentSection,
                recentSectionCount = recentSectionCount,
                onSetRecentSectionCount = actionsA.onSetRecentSectionCount,
                onSetTextShadow = actionsA.onSetTextShadow,
                edgeZoneInsetDp = edgeZoneInsetDp,
                edgeZoneInsetAuto = edgeZoneInsetAuto,
                onSetEdgeZoneInsetAuto = actionsA.onSetEdgeZoneInsetAuto,
                onSetEdgeZoneInsetDp = actionsA.onSetEdgeZoneInsetDp,
                onSetMarkWorkApps = actionsA.onSetMarkWorkApps,
                onSetDimOthersScrubbing = actionsA.onSetDimOthersScrubbing,
                webSearchFallback = webSearchFallback,
                onSetWebSearchFallback = actionsA.onSetWebSearchFallback,
                swipeUpOpensSearch = swipeUpOpensSearch,
                onSetSwipeUpOpensSearch = actionsA.onSetSwipeUpOpensSearch,
                onSetHoldScroll = actionsA.onSetHoldScroll,
                onSetStripFollowsPastEnds = actionsA.onSetStripFollowsPastEnds,
                holdScrollSpeed = holdScrollSpeed,
                onSetHoldScrollSpeed = actionsA.onSetHoldScrollSpeed,
                onSetEdgeZoneBandOnly = actionsA.onSetEdgeZoneBandOnly,
                onSetShowSettingsRow = actionsA.onSetShowSettingsRow,
                onSetAppListFolders = actionsA.onSetAppListFolders,
                onSetShowListHeaders = actionsA.onSetShowListHeaders,
                notificationBadges = notificationBadges,
                onSetNotificationBadges = actionsA.onSetNotificationBadges,
                notificationPreview = notificationPreview,
                notificationTextSp = notificationTextSp,
                notificationColor = notificationColor,
                onSetNotificationColor = { value -> scope.launch { app.prefs.setNotificationColor(value) } },
                onSetNotificationTextSp = actionsA.onSetNotificationTextSp,
                onSetNotificationPreview = actionsA.onSetNotificationPreview,
                notificationPanel = notificationPanel,
                onSetNotificationPanel = actionsA.onSetNotificationPanel,
                onOpenNotificationPanel = { navController.navigate("notifications") },
                frozenLook = frozenLook,
                onSetFrozenLook = actionsA.onSetFrozenLook,
                alwaysDark = alwaysDark,
                onSetAlwaysDark = actionsA.onSetAlwaysDark,
                autoDark = autoDark,
                onSetAutoDark = actionsA.onSetAutoDark,
                cornerTapAction = cornerTapAction,
                onSetCornerTapAction = actionsA.onSetCornerTapAction,
                cornerSwipeAction = cornerSwipeAction,
                onSetCornerSwipeAction = actionsA.onSetCornerSwipeAction,
                nightStartHour = nightStartHour,
                onSetNightStartHour = actionsA.onSetNightStartHour,
                nightEndHour = nightEndHour,
                onSetNightEndHour = actionsA.onSetNightEndHour,
                pinchToResize = pinchToResize,
                onSetPinchToResize = actionsA.onSetPinchToResize,
                reduceMotion = reduceMotion,
                onSetReduceMotion = actionsA.onSetReduceMotion,
                sectionTopPercent = sectionTopPercent,
                onSetSectionTopPercent = actionsA.onSetSectionTopPercent,
                closeFolderOnLaunch = closeFolderOnLaunch,
                onSetCloseFolderOnLaunch = actionsA.onSetCloseFolderOnLaunch,
                oneFolderOpen = oneFolderOpen,
                onSetOneFolderOpen = actionsA.onSetOneFolderOpen,
                hideNavBar = hideNavBar,
                onSetHideNavBar = actionsA.onSetHideNavBar,
                favoritesSource = favoritesSource,
                onSetFavoritesSource = actionsA.onSetFavoritesSource,
                frequentCount = frequentCount,
                onSetFrequentCount = actionsA.onSetFrequentCount,
                previewApp = previewApp,
                iconSizeDp = iconSizeDp,
                labelSizeSp = labelSizeSp,
                itemSpacingDp = itemSpacingDp,
                font = font,
                colorScheme = colorSchemeChoice,
                hideStatusBar = hideStatusBar,
                hideStatusBarAppList = hideStatusBarAppList,
                statusBarPeekSeconds = statusBarPeekSeconds,
                dimWallpaperAlpha = dimWallpaperAlpha,
                hapticFeedback = hapticFeedback,
                dimHomeAlpha = dimHomeAlpha,
                showFavoriteLabels = showFavoriteLabels,
                screenshotMode = screenshotMode,
                onSetScreenshotMode = actionsA.onSetScreenshotMode,
                devScalePercent = devScalePercent,
                onSetDevScalePercent = actionsA.onSetDevScalePercent,
                textColorMode = textColorMode,
                textColorCustom = textColorCustom,
                dimColor = dimColor,
                allowRotation = allowRotation,
                shortcutSwipe = shortcutSwipe,
                fontFile = fontFile,
                iconShape = iconShape,
                themedIcons = themedIcons,
                doubleTapToLock = doubleTapToLock,
                appLockTimeout = appLockTimeout,
                onSetAppLockTimeout = { seconds -> scope.launch { app.prefs.setAppLockTimeout(seconds) } },
                appLockScreenOff = appLockScreenOff,
                onSetAppLockScreenOff = { enabled -> scope.launch { app.prefs.setAppLockScreenOff(enabled) } },
                edgeSide = edgeSide,
                scrubStyle = scrubStyle,
                scrubReach = scrubReach,
                onSetScrubReach = { v -> scope.launch { app.prefs.setScrubReach(v) } },
                scrubBubbleShape = scrubBubbleShape,
                rippleParams = rippleParams,
                widgetsStacked = widgetsStacked,
                edgeZoneWidthDp = edgeZoneWidthDp,
                azStrip = AzStripSettings(
                    visibility = azStripVisibility,
                    side = azStripSide,
                    clearOfWidgets = azClearOfWidgets,
                    onSetVisibility = actionsB.onSetAzStripVisibility,
                    onSetSide = actionsB.onSetAzStripSide,
                    onSetClearOfWidgets = actionsB.onSetAzClearOfWidgets,
                ),
                showAlphabet = showAlphabet,
                sortByUsage = sortByUsage,
                appListSearch = appListSearchEnabled,
                appListSearchBottom = appListSearchBottom,
                appListSearchHidden = appListSearchHidden,
                swipeUpOpensList = swipeUpAction == EntryKeys.APP_LIST,
                swipeGestures = SwipeGestureRows(
                    upLabel = swipeActionLabel(swipeUpAction, appsByKey, nameOverrides),
                    downLabel = swipeActionLabel(swipeDownAction, appsByKey, nameOverrides),
                    onOpenUp = { navController.navigate("swipeup/picker") },
                    onOpenDown = { navController.navigate("swipedown/picker") },
                ),
                alignment = alignment,
                appListAlignment = appListAlignment,
                iconSide = iconSide,
                nowPlayingEnabled = nowPlayingEnabled,
                nowPlayingListenerEnabled = listenerEnabled,
                onSetIconPack = actionsA.onSetIconPack,
                onSetShowAppIcons = actionsA.onSetShowAppIcons,
                onSetIconSize = actionsA.onSetIconSize,
                onSetLabelSize = actionsA.onSetLabelSize,
                onSetItemSpacing = actionsA.onSetItemSpacing,
                onSetFont = actionsA.onSetFont,
                onSetColorScheme = actionsA.onSetColorScheme,
                onSetHideStatusBar = actionsA.onSetHideStatusBar,
                onSetHideStatusBarAppList = actionsA.onSetHideStatusBarAppList,
                onSetStatusBarPeekSeconds = actionsA.onSetStatusBarPeekSeconds,
                onSetDimWallpaper = actionsA.onSetDimWallpaper,
                wallpaperBlurDp = wallpaperBlurDp,
                onSetWallpaperBlur = actionsA.onSetWallpaperBlur,
                onSetHapticFeedback = actionsB.onSetHapticFeedback,
                onSetDimHome = actionsB.onSetDimHome,
                onSetShowFavoriteLabels = actionsB.onSetShowFavoriteLabels,
                onSetTextColorMode = actionsB.onSetTextColorMode,
                onSetTextColorCustom = actionsB.onSetTextColorCustom,
                onSetDimColor = actionsB.onSetDimColor,
                onSetAllowRotation = actionsB.onSetAllowRotation,
                onSetShortcutSwipe = actionsB.onSetShortcutSwipe,
                onExportSettings = actionsB.onExportSettings,
                onImportSettings = actionsB.onImportSettings,
                onSetIconShape = actionsB.onSetIconShape,
                onSetThemedIcons = actionsB.onSetThemedIcons,
                onPickFontFile = actionsB.onPickFontFile,
                onSetDoubleTapToLock = actionsB.onSetDoubleTapToLock,
                onSetEdgeSide = actionsB.onSetEdgeSide,
                onSetScrubStyle = { scope.launch { app.prefs.setScrubStyle(it) } },
                onSetScrubBubbleShape = { scope.launch { app.prefs.setScrubBubbleShape(it) } },
                onSetRippleParams = { scope.launch { app.prefs.setRippleParams(it) } },
                onSetWidgetsStacked = { scope.launch { app.prefs.setWidgetsStacked(it) } },
                onSetEdgeZoneWidth = actionsB.onSetEdgeZoneWidth,
                onSetShowAlphabet = actionsB.onSetShowAlphabet,
                onSetSortByUsage = actionsB.onSetSortByUsage,
                autoFrequentTag = autoFrequentTag,
                homeTwoColumnPortrait = homeTwoColumnPortrait,
                homeTwoColumnLandscape = homeTwoColumnLandscape,
                listTwoColumnPortrait = listTwoColumnPortrait,
                listTwoColumnLandscape = listTwoColumnLandscape,
                twoColumnLabels = twoColumnLabels,
                onSetTwoColumn = actionsB.onSetTwoColumn,
                onSetTwoColumnLabels = { scope.launch { app.prefs.setTwoColumnLabels(it) } },
                onSetAutoFrequentTag = actionsB.onSetAutoFrequentTag,
                onSetAppListSearch = actionsB.onSetAppListSearch,
                onSetAppListSearchBottom = actionsB.onSetAppListSearchBottom,
                onSetAppListSearchHidden = actionsB.onSetAppListSearchHidden,
                quickLaunchLeftLabel = quickLaunchLeftKey?.let { key ->
                    appsByKey[key]?.let { nameOverrides[it.key] ?: it.label }
                        ?: key.substringBefore('/')
                },
                quickLaunchRightLabel = quickLaunchRightKey?.let { key ->
                    appsByKey[key]?.let { nameOverrides[it.key] ?: it.label }
                        ?: key.substringBefore('/')
                },
                onOpenSlotPicker = actionsB.onOpenSlotPicker,
                quickLaunchLeftAction = quickLaunchLeftAction,
                onSetQuickLaunchLeftAction = actionsB.onSetQuickLaunchLeftAction,
                quickLaunchRightAction = quickLaunchRightAction,
                onSetQuickLaunchRightAction = actionsB.onSetQuickLaunchRightAction,
                cornerButtonLabel = when (val key = cornerButtonKey) {
                    null -> null
                    EntryKeys.SEARCH -> stringResource(R.string.settings_corner_search)
                    else -> appsByKey[key]?.let { nameOverrides[it.key] ?: it.label }
                        ?: key.substringBefore('/')
                },
                cornerSwipeLabel = when (val key = cornerSwipeKey) {
                    null -> null
                    EntryKeys.SEARCH -> stringResource(R.string.settings_corner_search)
                    else -> appsByKey[key]?.let { nameOverrides[it.key] ?: it.label }
                        ?: key.substringBefore('/')
                },
                autoKeyboard = autoKeyboard,
                lastLetterToLine = lastLetterToLine,
                onSetLastLetterToLine = actionsB.onSetLastLetterToLine,
                onSetAutoKeyboard = actionsB.onSetAutoKeyboard,
                onSetAlignment = actionsB.onSetAlignment,
                onSetAppListAlignment = actionsB.onSetAppListAlignment,
                onSetIconSide = actionsB.onSetIconSide,
                onSetNowPlayingEnabled = actionsB.onSetNowPlayingEnabled,
                shadeGestureReady = remember(homeIntentTick, settingsResumeTick) { SystemUi.canExpandShade() },
                lockGestureReady = lockGestureReady,
                onOpenAccessibilitySettings = actionsB.onOpenAccessibilitySettings,
                onOpenAppInfo = actionsB.onOpenAppInfo,
                onOpenHiddenApps = actionsB.onOpenHiddenApps,
                isDefaultLauncher = isDefaultLauncher,
                onOpenHomeSettings = actionsB.onOpenHomeSettings,
                frequentExcludedCount = frequentExcluded.size,
                frequentExcludedVisible = favoritesSource == FavoritesSource.FREQUENT,
                onOpenFrequentExcluded = actionsB.onOpenFrequentExcluded,
                onOpenFavorites = actionsB.onOpenFavorites,
                favoriteRuleCount = favoriteRules.count { it.enabled },
                onOpenFavoriteRules = { navController.navigate("settings/favoritesrules") },
                onOpenSleepRules = { navController.navigate("settings/sleeprules") },
                onOpenAccess = { navController.navigate("settings/access") },
                onOpenLanguage = actionsB.onOpenLanguage,
                onOpenChangelog = actionsB.onOpenChangelog,
                updateChecking = updateChecking,
                updateResult = updateResult,
                updateKnownVersion = updateKnownVersion,
                updateAutoCheck = updateAutoCheck,
                onSetUpdateAutoCheck = { enabled ->
                    scope.launch { app.prefs.setUpdateAutoCheck(enabled) }
                    // Checked right away on enabling: the user asked, so this is not the
                    // unprompted kind of request.
                    if (enabled) checkForUpdates()
                },
                onCheckForUpdates = actionsB.onCheckForUpdates,
                onOpenReleasePage = actionsB.onOpenReleasePage,
                onOpenNotificationSettings = actionsB.onOpenNotificationSettings,
                onBack = actionsB.onBack,
            ))
        }

        composable("favorites") {
            ManageFavoritesScreen(
                allApps = allApps,
                favoriteKeys = favoriteKeys,
                hiddenApps = hiddenApps,
                folders = folders,
                privateSpace = privateSpace,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                hapticFeedback = hapticFeedback,
                onReorder = { keys -> scope.launch { app.prefs.setFavorites(keys) } },
                onSetFavorite = { appInfo, add ->
                    scope.launch {
                        if (add) app.prefs.addFavorite(appInfo.key) else app.prefs.removeFavorite(appInfo.key)
                    }
                },
                onToggleHidden = { appInfo, hidden ->
                    scope.launch { app.prefs.setHidden(appInfo.key, hidden) }
                },
                // Missing here can just mean a locked private space or a paused work profile,
                // both of which come back — so this only drops the favorite, the same as
                // unticking a row that IS resolved. forgetEntry's wider wipe (rename, icon,
                // folder, hidden, launch count) is for a shortcut that is actually gone for
                // good, which AppRepository.unpin already calls on its own.
                onForget = { key -> scope.launch { app.prefs.removeFavorite(key) } },
                onBack = { navController.popBackStack() },
            )
        }

        composableArgs("folder/{id}") { entry ->
            val id = entry.arguments?.getString("id").orEmpty()
            FolderAppsScreen(
                folder = foldersById[id],
                allApps = allApps,
                privateSpace = privateSpace,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                hapticFeedback = hapticFeedback,
                onSetInFolder = { appInfo, inFolder ->
                    scope.launch {
                        if (inFolder) {
                            app.prefs.addAppToFolder(id, appInfo.key)
                        } else {
                            app.prefs.removeAppFromFolder(id, appInfo.key)
                        }
                    }
                },
                onReorder = { keys -> scope.launch { app.prefs.setFolderApps(id, keys) } },
                onForget = { key -> scope.launch { app.prefs.removeAppFromFolder(id, key) } },
                onBack = { navController.popBackStack() },
            )
        }

        // The two swipe pickers (#194, #225). Their bodies live outside this composable: each
        // captures seven values, and this function is already at the point where the dex call
        // that builds its captured-lambda class cannot encode another one.
        composable("swipeup/picker") {
            SwipePickerScreen(
                titleRes = R.string.settings_swipe_up,
                apps = allApps,
                selectedKey = swipeUpAction,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                choices = listOf(
                    EntryKeys.APP_LIST to R.string.swipe_up_app_list,
                    EntryKeys.RECENTS to R.string.swipe_up_recents,
                    EntryKeys.ASSISTANT to R.string.corner_action_assistant,
                ),
                onStore = { key -> scope.launch { app.prefs.setSwipeUpAction(key) } },
                onPickApp = { key -> scope.launch { app.prefs.setSwipeUpAction(key) } },
                onBack = { navController.popBackStack() },
            )
        }

        composable("swipedown/picker") {
            SwipePickerScreen(
                titleRes = R.string.settings_swipe_down,
                apps = allApps,
                selectedKey = swipeDownAction,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                choices = listOf(EntryKeys.NOTIFICATIONS to R.string.swipe_down_notifications),
                onStore = { key -> scope.launch { app.prefs.setSwipeDownAction(key) } },
                onPickApp = { key -> scope.launch { app.prefs.setSwipeDownAction(key) } },
                onBack = { navController.popBackStack() },
            )
        }

        composableArgs("slotpicker/{slot}/{kind}") { entry ->
            val slot = runCatching {
                SlotTarget.valueOf(entry.arguments?.getString("slot").orEmpty())
            }.getOrDefault(SlotTarget.QUICK_LEFT)
            val kind = runCatching {
                SlotKind.valueOf(entry.arguments?.getString("kind").orEmpty())
            }.getOrDefault(SlotKind.APP)
            // Apps open apps, shortcuts open shortcuts: each picker lists only its own
            // kind, so a binding can never point at the wrong sort of thing.
            val wantShortcuts = kind == SlotKind.SHORTCUT
            val listed = remember(allApps, wantShortcuts) {
                if (wantShortcuts) allApps.filter { it.kind == EntryKind.SHORTCUT }
                else allApps.filter { it.kind == EntryKind.APP }
            }
            val currentKey: String? = when (slot) {
                SlotTarget.CORNER_TAP -> cornerButtonKey
                SlotTarget.CORNER_SWIPE -> cornerSwipeKey
                SlotTarget.QUICK_LEFT -> quickLaunchLeftKey
                SlotTarget.QUICK_RIGHT -> quickLaunchRightKey
            }
            // The action this pick binds: opening an app or opening a shortcut.
            val boundAction =
                if (wantShortcuts) CornerAction.OPEN_SHORTCUT else CornerAction.OPEN_APP
            AppPickerScreen(
                title = stringResource(
                    when (slot) {
                        SlotTarget.CORNER_TAP -> R.string.settings_corner_tap
                        SlotTarget.CORNER_SWIPE -> R.string.settings_corner_swipe
                        SlotTarget.QUICK_LEFT -> R.string.settings_quick_launch_left
                        SlotTarget.QUICK_RIGHT -> R.string.settings_quick_launch_right
                    }
                ),
                allApps = listed,
                selectedKey = currentKey,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                emptyText = if (wantShortcuts) stringResource(R.string.slot_no_shortcuts) else null,
                onPick = { picked ->
                    scope.launch {
                        // Saved together or not at all: backing out (onBack) stores
                        // nothing, so a slot never ends up opening something with nothing
                        // bound. Picking "none" clears the target and parks the slot on
                        // doing nothing, which is the only honest reading of it.
                        val action =
                            if (picked == null) CornerAction.DO_NOTHING else boundAction
                        when (slot) {
                            SlotTarget.CORNER_TAP -> {
                                app.prefs.setCornerButton(picked?.key)
                                app.prefs.setCornerTapAction(action)
                            }
                            SlotTarget.CORNER_SWIPE -> {
                                app.prefs.setCornerSwipeKey(picked?.key)
                                app.prefs.setCornerSwipeAction(action)
                            }
                            SlotTarget.QUICK_LEFT -> {
                                app.prefs.setQuickLaunch(QuickLaunchSlot.LEFT, picked?.key)
                                app.prefs.setQuickLaunchAction(QuickLaunchSlot.LEFT, action)
                            }
                            SlotTarget.QUICK_RIGHT -> {
                                app.prefs.setQuickLaunch(QuickLaunchSlot.RIGHT, picked?.key)
                                app.prefs.setQuickLaunchAction(QuickLaunchSlot.RIGHT, action)
                            }
                        }
                    }
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings/language") {
            LanguageScreen(onBack = { navController.popBackStack() })
        }

        composable("settings/changelog") {
            ChangelogScreen(onBack = { navController.popBackStack() })
        }

        composable("settings/hidden") {            HiddenAppsScreen(
                allApps = allApps,
                hiddenApps = hiddenApps,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                onToggleHidden = { appInfo, hidden ->
                    scope.launch { app.prefs.setHidden(appInfo.key, hidden) }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings/freeze") {
            // The guard list changes with its switch and with the feature itself; reading it
            // here keeps every row's "protected" mark honest without touching disk per row.
            val protectedPackages by produceState(
                initialValue = emptySet<String>(),
                freezeProtect,
                freezeEnabled,
            ) {
                value = app.freezeManager.protectedPackages()
            }
            FreezeAppsScreen(
                allApps = allApps,
                freezeMethods = freezeMethods,
                freezeApplied = freezeApplied,
                freezePermanent = freezePermanent,
                freezePinned = freezePinned,
                lockedApps = lockedApps,
                protectedPackages = protectedPackages,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                status = freezeStatus,
                systemAppsEnabled = freezeSystemApps,
                sourceFilter = freezeSourceFilter,
                stateFilter = freezeStateFilter,
                sort = freezeSort,
                query = freezeQuery,
                channels = freezeChannels,
                defaultMethod = freezeDefaultMethod,
                autoEnabled = freezeAutoEnabled,
                autoDelaySeconds = freezeAutoDelay,
                unfreezeOnUnlock = freezeUnfreezeOnUnlock,
                autoSkipCharging = freezeSkipCharging,
                autoSkipForeground = freezeSkipForeground,
                autoSkipNotifications = freezeSkipNotifications,
                freezeEnabled = freezeEnabled,
                onSetFreezeEnabled = setFreezeEnabled,
                onAddToPlan = { appInfo, method ->
                    scope.launch {
                        val message = when (app.freezeManager.addToPlan(appInfo, method)) {
                            FreezeOutcome.SYSTEM_APPS_OFF -> resources.getString(R.string.freeze_system_off_blocked)
                            FreezeOutcome.PROTECTED ->
                                resources.getString(R.string.freeze_protected, appInfo.label)
                            else -> null
                        }
                        if (message != null) withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onAddAndFreeze = { appInfo, method ->
                    scope.launch {
                        val added = app.freezeManager.addToPlan(appInfo, method)
                        if (added != FreezeOutcome.DONE) {
                            val message = when (added) {
                                FreezeOutcome.SYSTEM_APPS_OFF ->
                                    resources.getString(R.string.freeze_system_off_blocked)
                                FreezeOutcome.PROTECTED ->
                                    resources.getString(R.string.freeze_protected, appInfo.label)
                                else -> resources.getString(R.string.freeze_failed, appInfo.label)
                            }
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                            }
                        } else {
                            val result = app.freezeManager.freeze(appInfo)
                            if (result != FreezeOutcome.DONE) {
                                val message = when (result) {
                                    FreezeOutcome.NO_ACCESS -> resources.getString(R.string.freeze_needs_access)
                                    else -> resources.getString(R.string.freeze_failed, appInfo.label)
                                }
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                },
                onSetApplied = { appInfo, freeze ->
                    scope.launch {
                        val result = if (freeze) {
                            app.freezeManager.freeze(appInfo)
                        } else {
                            app.freezeManager.unfreeze(appInfo)
                        }
                        val message = when (result) {
                            FreezeOutcome.DONE -> null
                            FreezeOutcome.NO_ACCESS -> resources.getString(R.string.freeze_needs_access)
                            FreezeOutcome.SYSTEM_APPS_OFF ->
                                resources.getString(R.string.freeze_system_off_blocked)
                            FreezeOutcome.PROTECTED ->
                                resources.getString(R.string.freeze_protected, appInfo.label)
                            else -> resources.getString(
                                if (freeze) R.string.freeze_failed else R.string.freeze_unfreeze_failed,
                                appInfo.label,
                            )
                        }
                        if (message != null) withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onSetMethod = { appInfo, method ->
                    scope.launch {
                        val message = when (app.freezeManager.setMethod(appInfo.freezeKey, method)) {
                            FreezeOutcome.DONE, FreezeOutcome.SKIPPED -> null
                            FreezeOutcome.NO_ACCESS -> resources.getString(R.string.freeze_needs_access)
                            FreezeOutcome.SYSTEM_APPS_OFF ->
                                resources.getString(R.string.freeze_system_off_blocked)
                            else -> resources.getString(R.string.freeze_failed, appInfo.label)
                        }
                        if (message != null) withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onSetPermanent = { appInfo, permanent ->
                    scope.launch { app.freezeManager.setPermanent(listOf(appInfo), permanent) }
                },
                onFreezeManySelected = { apps ->
                    scope.launch {
                        FreezeToast.progress(context, R.string.freeze_working)
                        val result = app.freezeManager.freezeMany(apps)
                        withContext(Dispatchers.Main) {
                            FreezeToast.result(
                                context,
                                if (result.noAccess) {
                                    resources.getString(R.string.freeze_needs_access)
                                } else if (result.failed > 0) {
                                    resources.getString(
                                        R.string.freeze_many_partial,
                                        result.done,
                                        result.failed,
                                    )
                                } else {
                                    resources.getString(R.string.freeze_many_done, result.done)
                                },
                                long = result.noAccess || result.failed > 0,
                            )
                        }
                    }
                },
                onUnfreezeManySelected = { apps ->
                    scope.launch {
                        FreezeToast.progress(context, R.string.unfreeze_working)
                        val result = app.freezeManager.unfreezeMany(apps)
                        val kept = result.keptPermanent
                        withContext(Dispatchers.Main) {
                            FreezeToast.result(
                                context,
                                if (result.noAccess) {
                                    resources.getString(R.string.freeze_needs_access)
                                } else if (result.failed > 0) {
                                    resources.getString(
                                        R.string.unfreeze_many_partial,
                                        result.done,
                                        result.failed,
                                    )
                                } else if (kept > 0) {
                                    resources.getString(
                                        R.string.freeze_unfrozen_pinned,
                                        result.done,
                                        kept,
                                    )
                                } else {
                                    resources.getString(R.string.freeze_all_done)
                                },
                                long = result.noAccess || result.failed > 0,
                            )
                        }
                    }
                },
                onAddManySelected = { apps, method ->
                    scope.launch {
                        val changed = app.freezeManager.addManyToPlan(apps, method)
                        if (changed > 0) withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.freeze_bulk_changed, changed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onRemoveManySelected = { apps ->
                    scope.launch {
                        val changed = app.freezeManager.removeManyFromPlan(apps)
                        if (changed > 0) withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.freeze_bulk_changed, changed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onSetPermanentMany = { apps, permanent ->
                    scope.launch {
                        val changed = app.freezeManager.setPermanent(apps, permanent)
                        if (changed > 0) withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.freeze_bulk_changed, changed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onSetPinned = { appInfo, pinned ->
                    scope.launch { app.prefs.setFreezePinned(appInfo.freezeKey, pinned) }
                },
                onRemoveFromPlan = { appInfo ->
                    scope.launch {
                        val result = app.freezeManager.removeFromPlan(appInfo)
                        val message = when (result) {
                            FreezeOutcome.NO_ACCESS -> resources.getString(R.string.freeze_needs_access)
                            FreezeOutcome.FAILED -> resources.getString(
                                R.string.freeze_unfreeze_failed,
                                appInfo.label,
                            )
                            else -> null
                        }
                        if (message != null) withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onFreezeAll = {
                    scope.launch {
                        FreezeToast.progress(context, R.string.freeze_working)
                        val result = app.freezeManager.freezeAll(confirmed = freezeMethods.keys)
                        withContext(Dispatchers.Main) {
                            FreezeToast.result(
                                context,
                                if (result.noAccess) {
                                    resources.getString(R.string.freeze_needs_access)
                                } else if (result.failed > 0) {
                                    resources.getString(
                                        R.string.freeze_many_partial,
                                        result.done,
                                        result.failed,
                                    )
                                } else {
                                    resources.getString(R.string.freeze_many_done, result.done)
                                },
                                long = result.noAccess || result.failed > 0,
                            )
                        }
                    }
                },
                onUnfreezeAll = {
                    scope.launch {
                        FreezeToast.progress(context, R.string.unfreeze_working)
                        val result = app.freezeManager.unfreezeAll()
                        // Apps kept frozen on purpose are not a failure or a leftover: saying
                        // "all unfrozen" while some stay asleep is the one thing this toast
                        // must not do. The count comes from the run, so a permanent flag on
                        // an app that was not frozen no longer inflates it.
                        val kept = result.keptPermanent
                        withContext(Dispatchers.Main) {
                            FreezeToast.result(
                                context,
                                if (result.noAccess) {
                                    resources.getString(R.string.freeze_needs_access)
                                } else if (result.failed > 0) {
                                    resources.getString(
                                        R.string.unfreeze_many_partial,
                                        result.done,
                                        result.failed,
                                    )
                                } else if (kept > 0) {
                                    resources.getString(
                                        R.string.freeze_unfrozen_pinned,
                                        result.done,
                                        kept,
                                    )
                                } else {
                                    resources.getString(R.string.freeze_all_done)
                                },
                                long = result.noAccess || result.failed > 0,
                            )
                        }
                    }
                },
                onSetAutoEnabled = { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    scope.launch { app.prefs.setFreezeAutoEnabled(enabled) }
                },
                onSetAutoDelay = { seconds -> scope.launch { app.prefs.setFreezeAutoDelaySeconds(seconds) } },
                onSetUnfreezeOnUnlock = { enabled ->
                    scope.launch { app.prefs.setFreezeUnfreezeOnUnlock(enabled) }
                },
                onSetAutoSkipCharging = { enabled ->
                    scope.launch { app.prefs.setFreezeAutoSkipCharging(enabled) }
                },
                onSetAutoSkipForeground = { enabled ->
                    scope.launch { app.prefs.setFreezeAutoSkipForeground(enabled) }
                },
                onSetAutoSkipNotifications = { enabled ->
                    scope.launch { app.prefs.setFreezeAutoSkipNotifications(enabled) }
                },
                onExportPlan = { uri ->
                    scope.launch {
                        val text = app.freezeManager.exportPlan()
                        val done = runCatching {
                            withContext(Dispatchers.IO) {
                                val stream = context.contentResolver.openOutputStream(uri)
                                    ?: error("no output stream")
                                stream.use { it.write(text.toByteArray()) }
                            }
                        }.isSuccess
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                resources.getString(
                                    if (done) R.string.freeze_export_done else R.string.freeze_export_failed
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onImportPlan = { uri ->
                    scope.launch {
                        val text = runCatching {
                            withContext(Dispatchers.IO) {
                                val stream = context.contentResolver.openInputStream(uri)
                                    ?: error("no input stream")
                                stream.use {
                                    val out = java.io.ByteArrayOutputStream()
                                    val chunk = ByteArray(8192)
                                    while (out.size() < MAX_PLAN_BYTES) {
                                        val read = it.read(chunk)
                                        if (read <= 0) break
                                        out.write(chunk, 0, read)
                                    }
                                    out.toByteArray().toString(Charsets.UTF_8)
                                }
                            }
                        }.getOrDefault("")
                        val added = if (text.isEmpty()) -1 else app.freezeManager.importPlan(text)
                        val message = when {
                            added < 0 -> resources.getString(R.string.freeze_import_failed)
                            added == 0 -> resources.getString(R.string.freeze_import_none)
                            else -> resources.getString(R.string.freeze_import_done, added)
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onSetSystemAppsEnabled = { enabled ->
                    scope.launch {
                        val result = app.freezeManager.setSystemAppsEnabled(enabled)
                        val message = when {
                            result.noAccess -> resources.getString(R.string.freeze_needs_access)
                            result.failed > 0 -> resources.getString(
                                R.string.freeze_system_unfreeze_failed,
                                result.failed,
                            )
                            !enabled -> resources.getString(R.string.freeze_system_disabled_done, result.done)
                            else -> null
                        }
                        if (message != null) withContext(Dispatchers.Main) {
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onSetSourceFilter = { filter -> scope.launch { app.prefs.setFreezeSourceFilter(filter) } },
                onSetStateFilter = { filter -> scope.launch { app.prefs.setFreezeStateFilter(filter) } },
                onSetSort = { sort ->
                    scope.launch {
                        // Install/update times are only read when a screen asks for them. A
                        // sort picked after the list was built needs one more pass, or every
                        // timestamp is zero and both orders silently fall back to the name.
                        val previous = app.prefs.freezeSort.first()
                        app.prefs.setFreezeSort(sort)
                        if (sort.needsTimes() && !previous.needsTimes()) {
                            reloadApps(known = null, pass = reloadOrder.begin())
                        }
                    }
                },
                onSetQuery = { query -> scope.launch { app.prefs.setFreezeQuery(query) } },
                onSetChannel = { method, channel ->
                    scope.launch {
                        app.prefs.setFreezeChannel(
                            method,
                            if (channel == FreezeChannel.AUTO) null else channel,
                        )
                    }
                },
                onSetDefaultMethod = { method ->
                    scope.launch { app.prefs.setFreezeDefaultMethod(method) }
                },
                onNavigateAccess = { navController.navigate("settings/access") },
                onNavigateMethods = { navController.navigate("settings/freeze/methods") },
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings/network") {
            // The chain switch is not stored anywhere by the system, so the page asks once on
            // entry instead of trusting the last write.
            var networkStatus by remember {
                mutableStateOf(
                    NetworkStatus(
                        supported = android.os.Build.VERSION.SDK_INT >= 30,
                        available = freezeStatus.access != dev.delugelauncher.data.FreezeAccess.NONE,
                    ),
                )
            }
            LaunchedEffect(freezeStatus.checked, networkApplied, networkPending, networkUnknown) {
                if (!freezeStatus.checked) return@LaunchedEffect
                networkStatus = withContext(Dispatchers.IO) { app.networkManager.statusNow() }
            }
            val protectedPackages = remember(networkMode, allApps) {
                // The same guard list the manager enforces, so a greyed-out row here is a row
                // the shell would refuse anyway.
                app.networkManager.protectedPackages()
            }
            NetworkAppsScreen(
                allApps = allApps,
                blocked = networkBlocked,
                unrestricted = networkUnrestricted,
                applied = networkApplied,
                pending = networkPending,
                unknown = networkUnknown,
                protectedPackages = protectedPackages,
                frozenPackages = freezeApplied.mapTo(mutableSetOf()) {
                    FreezeTargetKey.packageName(it)
                },
                status = networkStatus,
                mode = networkMode,
                blockNewApps = networkBlockNewApps,
                iconSizeDp = iconSizeDp,
                onBack = { navController.popBackStack() },
                onSetMode = { mode ->
                    scope.launch {
                        val result = app.networkManager.setMode(mode)
                        if (result.noAccess) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.network_needs_access),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        networkStatus = app.networkManager.statusNow()
                    }
                },
                onSetAppState = { appInfo, state ->
                    scope.launch {
                        val result = app.networkManager.setAppState(appInfo.packageName, state)
                        if (result.noAccess) {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.network_needs_access),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                        networkStatus = app.networkManager.statusNow()
                    }
                },
                onSetBlockNewApps = { enabled ->
                    scope.launch { app.prefs.setNetworkBlockNewApps(enabled) }
                },
                onSync = {
                    scope.launch {
                        app.networkManager.sync()
                        networkStatus = app.networkManager.statusNow()
                    }
                },
            )
        }

        composable("settings/freeze/methods") {
            FreezeMethodsScreen(onBack = { navController.popBackStack() })
        }

        composable("settings/frequentexcluded") {
            HiddenAppsScreen(
                allApps = allApps,
                hiddenApps = frequentExcluded,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                onToggleHidden = { appInfo, excluded ->
                    scope.launch { app.prefs.setFrequentExcluded(appInfo.key, excluded) }
                },
                onBack = { navController.popBackStack() },
                titleRes = R.string.settings_frequent_excluded,
                countRes = R.string.frequent_excluded_count,
                addRes = R.string.frequent_excluded_add,
            )
        }

        composable("settings/favoritesrules") {
            var grantTick by remember { mutableIntStateOf(0) }
            val locationGranted = remember(grantTick) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            }
            val locationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { grantTick++ }
            val currentSsid = remember(grantTick) { readWifiSsid(context) }
            FavoriteRulesScreen(
                rules = favoriteRules,
                favoriteTokens = favoriteEntries.map { entry ->
                    when (entry) {
                        is FavoriteEntry.App -> entry.app.key
                        is FavoriteEntry.FolderRef -> folderToken(entry.folder.id)
                    }
                },
                appsByKey = appsByKey,
                foldersById = foldersById,
                nameOverrides = nameOverrides,
                iconSizeDp = iconSizeDp,
                currentSsid = if (locationGranted) currentSsid else null,
                locationGranted = locationGranted,
                onRequestLocation = {
                    // The platform ignores a fine-only request besides hiding the network name.
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                },
                onUpsert = { rule -> scope.launch { app.prefs.upsertFavoriteRule(rule) } },
                onDelete = { id -> scope.launch { app.prefs.deleteFavoriteRule(id) } },
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings/sleeprules") {
            var grantTick by remember { mutableIntStateOf(0) }
            val locationGranted = remember(grantTick) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
            }
            val locationLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { grantTick++ }
            val currentSsid = remember(grantTick) { readWifiSsid(context) }
            val rules by app.prefs.sleepRules.collectAsState(initial = emptyList())
            val runLog by app.prefs.freezeRun.collectAsState(initial = null)
            val planned by app.prefs.freezeMethods.collectAsState(initial = emptyMap())
            val rows by app.prefs.freezeRows.collectAsState(initial = emptyMap())
            val limits by app.prefs.openLimits.collectAsState(initial = emptyMap())
            val lastLaunch by app.prefs.lastLaunch.collectAsState(initial = emptyMap())
            val status by app.freezeManager.status.collectAsState()
            // Planned keys are freeze keys (`pkg`, `pkg|u10`); the app map is keyed by the
            // row key (`pkg/Activity`). Looking one up in the other always missed, so renames
            // and work labels never reached these lists.
            val appsByFreezeKey = remember(appsByKey) {
                appsByKey.values.associateBy { it.freezeKey }
            }
            val workSuffix = stringResource(R.string.app_work_suffix)
            fun labelFor(key: String): String {
                val app = appsByFreezeKey[key]
                if (app != null) {
                    val base = nameOverrides[app.key] ?: app.label
                    return if (app.work) base + workSuffix else base
                }
                return rows[key]?.label ?: key.substringBefore('|')
            }
            val listedApps = remember(planned, appsByFreezeKey, rows, nameOverrides, workSuffix) {
                planned.keys.sorted().map { key -> key to labelFor(key) }
            }
            val unusedApps = remember(lastLaunch, planned, appsByKey, nameOverrides, workSuffix) {
                // The launch log is keyed by freeze key, so this list was never built from
                // the row map at all. Ask the installed set for the labels instead.
                val tracked = appsByFreezeKey.keys
                val stale = Hibernation.staleKeys(
                    lastLaunch = lastLaunch,
                    tracked = tracked,
                    nowMillis = System.currentTimeMillis(),
                    days = Hibernation.DEFAULT_DAYS,
                    installedAt = appsByFreezeKey.mapValues { it.value.installedAt },
                ) - planned.keys
                stale.sorted().map { key -> key to labelFor(key) }
            }
            SleepRulesScreen(
                rules = rules,
                runLog = runLog,
                listedCount = planned.size,
                hasAccess = status.access != dev.delugelauncher.data.FreezeAccess.NONE,
                listedApps = listedApps,
                ruleLimit = dev.delugelauncher.data.MAX_SLEEP_RULES,
                openLimits = limits,
                unusedApps = unusedApps,
                currentSsid = if (locationGranted) currentSsid else null,
                locationGranted = locationGranted,
                onRequestLocation = {
                    // The platform ignores a fine-only request besides hiding the network name.
                    locationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                },
                onSave = { rule ->
                    scope.launch {
                        val replacing = rules.any { it.id == rule.id }
                        if (!replacing && rules.size >= dev.delugelauncher.data.MAX_SLEEP_RULES) {
                            // Rare race against the screen's own cap check; refuse instead of
                            // appending past the end and losing the new rule to take().
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    resources.getString(
                                        R.string.sleep_rules_full,
                                        dev.delugelauncher.data.MAX_SLEEP_RULES,
                                    ),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        } else {
                            app.prefs.setSleepRules(
                                (rules.filterNot { it.id == rule.id } + rule)
                                    .take(dev.delugelauncher.data.MAX_SLEEP_RULES)
                            )
                            // The watcher is what hears the network and the clock; a saved
                            // rule that is on has to have somewhere to run.
                            if (rule.enabled) FreezeAutoService.sync(context, enabled = true)
                        }
                    }
                },
                onDelete = { id ->
                    scope.launch { app.prefs.setSleepRules(rules.filterNot { it.id == id }) }
                },
                onUndoRun = { log ->
                    scope.launch {
                        log.frozen.forEach { app.freezeManager.unfreezeKey(it, keepPermanent = true) }
                        // The run also woke apps; putting only the frozen ones back would
                        // leave the phone in a state the log says never happened.
                        val methods = app.prefs.freezeMethodsNow()
                        val bricked = FreezeProtection.loadBearing(context)
                        log.thawed.forEach { key ->
                            // Undo restores what the run did. It is not a way to freeze a
                            // package the dialog exists to ask about.
                            if (methods.containsKey(key) &&
                                FreezeTargetKey.packageName(key) !in bricked
                            ) {
                                app.freezeManager.freezeKey(key)
                            }
                        }
                        app.prefs.clearFreezeRun()
                    }
                },
                onSetLimit = { key, value -> scope.launch { app.prefs.setOpenLimit(key, value) } },
                onUnusedAdd = { key -> scope.launch { app.freezeManager.addKeyToPlan(key) } },
                onBack = { navController.popBackStack() },
            )
        }

        composable("settings/access") {
            val status by app.freezeManager.status.collectAsState()
            fun openShizukuDownload() {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            AccessScreen(
                status = status,
                networkSupported = networkSupported,
                onRefresh = { scope.launch { runCatching { app.freezeManager.refreshAccess() } } },
                onOpenShizuku = {
                    // FreezeManager resolves the package that owns the API permission, so a
                    // Shevery install opens Shevery instead of failing on the official name.
                    if (!app.freezeManager.openShizuku()) openShizukuDownload()
                },
                onGetShizuku = ::openShizukuDownload,
                onRemoveDeviceOwner = {
                    scope.launch {
                        val removed = runCatching {
                            app.freezeManager.removeDeviceOwner()
                        }.getOrDefault(false)
                        // The manager only re-probes on success; a failed removal used to
                        // leave the card claiming a channel that was no longer there.
                        runCatching { app.freezeManager.refreshAccess() }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                if (removed) R.string.access_owner_removed
                                else R.string.access_owner_remove_failed,
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composableArgs("iconpicker/{key}") { entry ->
            // Decoded once already by the router: decoding again turns a literal %25
            // in a shortcut id into % and then into whatever follows it.
            val key = entry.arguments?.getString("key").orEmpty()
            val folderId = folderIdFromToken(key)
            val targetApp = allApps.find { it.key == key }
            val label = when {
                folderId != null -> foldersById[folderId]?.name.orEmpty()
                else -> nameOverrides[key] ?: targetApp?.label.orEmpty()
            }

            fun applyIcon(value: String?) {
                val current = if (folderId != null) foldersById[folderId]?.icon else iconOverrides[key]
                val stillUsed = current != null && (
                    iconOverrides.any { (other, icon) -> icon == current && (folderId != null || other != key) } ||
                        foldersById.any { (other, folder) -> folder.icon == current && other != folderId }
                    )
                if (current != null && !stillUsed && !current.startsWith(ICON_PACK_OVERRIDE_PREFIX) && current != value) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(
                            Uri.parse(current),
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    }
                }
                scope.launch {
                    if (folderId != null) {
                        app.prefs.setFolderIcon(folderId, value)
                    } else {
                        app.prefs.setIconOverride(key, value)
                    }
                }
            }

            IconPickerScreen(
                appLabel = label,
                onPickPackIcon = { packPkg, drawableName ->
                    applyIcon(encodePackOverride(packPkg, drawableName))
                    navController.popBackStack()
                },
                onPickFromGallery = {
                    pendingIconTarget = key
                    pickImageLauncher.launch(arrayOf("image/*", "image/svg+xml"))
                },
                onResetIcon = {
                    applyIcon(null)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() },
            )
        }
    }

    // Asked once, on the first launch: until it is answered, the launcher sends no request of
    // its own. Answering "allow" starts a check right away, so the answer has something to show.
    if (updateConsent == UpdateConsent.UNASKED) {
        AlertDialog(
            onDismissRequest = { scope.launch { app.prefs.setUpdateConsent(UpdateConsent.DENIED) } },
            title = { Text(stringResource(R.string.update_consent_title)) },
            text = { Text(stringResource(R.string.update_consent_message)) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { app.prefs.setUpdateConsent(UpdateConsent.ALLOWED) }
                    checkForUpdates()
                }) { Text(stringResource(R.string.update_consent_allow)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch { app.prefs.setUpdateConsent(UpdateConsent.DENIED) }
                }) { Text(stringResource(R.string.update_consent_deny)) }
            },
        )
    }

    // Once per release, and no more than once a day for a release already shown: a launcher that
    // greeted every HOME press with the same news would be a reason to turn the check off. The row
    // in About still says an update is there, so nothing is lost but the interruption.
    val promptAge = System.currentTimeMillis() - lastUpdatePrompt
    val updateToOffer = updateKnownVersion.takeIf {
        updateAutoCheck && it > BuildConfig.VERSION_CODE &&
            (it > updatePromptedVersion || promptAge > UPDATE_PROMPT_INTERVAL_MS)
    }
    if (updateToOffer != null) {
        val offeredVersion = "$updateToOffer"
        fun dismissOffer() {
            scope.launch { app.prefs.markUpdatePrompted(updateToOffer, System.currentTimeMillis()) }
        }
        AlertDialog(
            onDismissRequest = { dismissOffer() },
            title = { Text(stringResource(R.string.update_dialog_title)) },
            text = { Text(stringResource(R.string.update_dialog_message, offeredVersion)) },
            confirmButton = {
                TextButton(onClick = {
                    openReleasePage()
                    dismissOffer()
                }) { Text(stringResource(R.string.update_dialog_open)) }
            },
            dismissButton = {
                TextButton(onClick = { dismissOffer() }) {
                    Text(stringResource(R.string.update_dialog_later))
                }
            },
        )
    }
    BrickWarningDialog(brickWarning)
    }
}

/**
 * The app list and the private-space state it was enumerated against, held as one value.
 *
 * Two pieces of state would let a composition see a list from one read beside a state from
 * another, and every consumer needs them to agree: the settings screens decide what to conceal
 * from the state and then look the rest up in the list, and the home screen draws the padlock
 * from one and the rows from the other. Published together, there is no such moment.
 */
private data class AppsAndSpace(val privateSpace: PrivateSpace, val apps: List<AppInfo>)

/** One package change waiting to be folded into the next enumeration. */
private data class RefreshRequest(val packageName: String?, val clearIcons: Boolean)

/**
 * Whether this app is the device's home app right now.
 *
 * Asked of the role on Android 10+, which is the answer the system itself acts on; the
 * resolved-activity fallback below that is what the settings row used before. Both wrapped:
 * a launcher that cannot tell must behave as it always did rather than fail.
 */
private fun isDefaultHome(context: Context): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
    } else {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == context.packageName
    }
}.getOrDefault(false)

/**
 * What the "swipe up" and "swipe down" rows say they will do.
 *
 * The three built-in choices are the same words the picker lists, so a row and its picker can
 * never disagree; an app shows the name the list shows it under, which a rename has to follow.
 */
/**
 * The word for a built-in swipe choice, or null when [action] is an app (or nothing).
 *
 * Every sentinel either picker can store belongs here: a missing case falls through to
 * the app lookup, finds nothing, and the settings row reads as "none" while the gesture
 * it runs is the built-in — exactly the way "open notifications" drew as None (#225).
 * A top-level function so the mapping can be tested without a composition behind it.
 */
internal fun swipeBuiltinLabelRes(action: String?): Int? = when (action) {
    EntryKeys.APP_LIST -> R.string.swipe_up_app_list
    EntryKeys.RECENTS -> R.string.swipe_up_recents
    EntryKeys.ASSISTANT -> R.string.corner_action_assistant
    EntryKeys.NOTIFICATIONS -> R.string.swipe_down_notifications
    else -> null
}

@Composable
private fun swipeActionLabel(
    action: String?,
    appsByKey: Map<String, AppInfo>,
    nameOverrides: Map<String, String>,
): String? {
    if (action == null) return null
    swipeBuiltinLabelRes(action)?.let { return stringResource(it) }
    // Bound but gone (uninstalled, or a key an old backup carried): name the package
    // rather than reading as "none" beside a gesture that still fires at it.
    return appsByKey[action]?.let { nameOverrides[it.key] ?: it.label }
        ?: action.substringBefore('/')
}

/**
 * One of the two swipe pickers: the built-in choices above the apps.
 *
 * Its own composable rather than a lambda inside [DelugeNavHost] because that function already
 * captures more values than the dex call building it can encode — see the note on the routes.
 * Whether a stored key is an app or a built-in word is decided by the caller's two callbacks,
 * so nothing here needs to know how prefs are written.
 */
@Composable
private fun SwipePickerScreen(
    @StringRes titleRes: Int,
    apps: List<AppInfo>,
    selectedKey: String?,
    nameOverrides: Map<String, String>,
    iconSizeDp: Int,
    choices: List<Pair<String, Int>>,
    onStore: (String) -> Unit,
    onPickApp: (String?) -> Unit,
    onBack: () -> Unit,
) {
    AppPickerScreen(
        title = stringResource(titleRes),
        allApps = apps.filter { it.kind == EntryKind.APP },
        selectedKey = selectedKey,
        nameOverrides = nameOverrides,
        iconSizeDp = iconSizeDp,
        extraChoices = choices.map { (key, res) -> key to stringResource(res) },
        onPickExtra = { key ->
            onStore(key)
            onBack()
        },
        onPick = { picked ->
            onPickApp(picked?.key)
            onBack()
        },
        onBack = onBack,
    )
}
