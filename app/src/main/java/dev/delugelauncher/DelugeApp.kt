// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher

import dev.delugelauncher.data.LanguagePrefs

import android.app.Application
import dev.delugelauncher.data.AppLock
import dev.delugelauncher.data.AppRepository
import dev.delugelauncher.data.FreezeManager
import dev.delugelauncher.data.FreezeNetworkShell
import dev.delugelauncher.data.NetworkManager
import dev.delugelauncher.data.IconPackRepository
import dev.delugelauncher.data.CrashLog
import dev.delugelauncher.data.Prefs
import dev.delugelauncher.service.FreezeAutoService
import dev.delugelauncher.service.FreezeShortcuts
import dev.delugelauncher.widget.ClockWidgetBattery
import dev.delugelauncher.widget.DelugeAppWidgetHost
import dev.delugelauncher.widget.HostedWidgets
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class DelugeApp : Application() {

    /**
     * The language reaches every Context the app builds, not only the Activity's: the
     * notification-listener and accessibility services, the widget providers and the
     * AppWidget hosts all inflate from their own Context, and one of them left in the
     * system language is a widget drawn in a language the rest of the phone is not in.
     */
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(LanguagePrefs.wrap(base))
    }


    lateinit var prefs: Prefs
        private set
    lateinit var appRepository: AppRepository
        private set
    lateinit var freezeManager: FreezeManager
        private set
    lateinit var networkManager: NetworkManager
        private set
    lateinit var iconPackRepository: IconPackRepository
        private set
    lateinit var widgetHost: DelugeAppWidgetHost
        private set

    /** Where the widgets on the home screen are, for the edge strip drawn over them. */
    val hostedWidgets = HostedWidgets()

    /** Outlives any screen, for work that must finish even as the launcher is left behind. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Runs [block] off the main thread, for work that must not hold up the first frame after
     * a resume. The clock widget's refresh is the case for this: binder round trips into the
     * system server on a process that has been sitting in the background, producing nothing
     * the waiting screen shows.
     */
    fun offMain(block: () -> Unit) {
        appScope.launch { runCatching { block() } }
    }

    /**
     * Runs suspending work that has to finish even though its caller — a tile, a shortcut
     * trampoline — is gone the moment it returns.
     */
    fun runInBackground(block: suspend () -> Unit) {
        appScope.launch { runCatching { block() } }
    }

    override fun onCreate() {
        super.onCreate()
        // First, so a crash on the way up is still recorded.
        CrashLog.install(this)
        prefs = Prefs(this)
        freezeManager = FreezeManager(this, prefs)
        networkManager = NetworkManager(this, prefs, FreezeNetworkShell(freezeManager.networkShell))
        appRepository = AppRepository(this, prefs, appScope, freezeManager)
        // The status the settings and access screens draw is a probe, not a default. Do it
        // once, off the main thread, before the first frame can show "no access".
        //
        // The restore below runs after it in the same coroutine on purpose: a reinstall has
        // no channel recorded yet, so asking before the probe would answer "no access" and
        // skip the very restore that this start exists for.
        appScope.launch {
            runCatching { freezeManager.checkAccessOnStart() }
            // Try the restore directly instead of asking whether a channel "should" be there:
            // on a fresh install the answer is computed before the binder connects, and the
            // list was skipped exactly when the user needed it back. A call without a channel
            // fails immediately and changes nothing.
            var restored = false
            repeat(8) {
                if (restored) return@repeat
                restored = runCatching { freezeManager.restoreBackupIfNeeded() }.getOrDefault(false)
                if (!restored) kotlinx.coroutines.delay(1500)
            }
            if (!restored) return@launch
            if (freezeManager.hasFreezePlan() || freezeManager.hasLockedApps()) {
                // Only a restore needs its layers rebuilt here. A normal cold start must not
                // suspend/hide a locked app the owner is already using.
                runCatching { appRepository.rehideLockedApps() }
                runCatching { appRepository.syncLockGuard() }
                runCatching { freezeManager.writeBackup() }
            }
        }
        // A pause the system lifted while this process was gone leaves no event behind: the
        // dialog that offers "unpause and open" is run by the system, not by this app. Ask the
        // device once per start, then let the firewall catch up with the record it corrected —
        // the app must not stay offline after it is already open.
        appScope.launch {
            runCatching { freezeManager.reconcileApplied() }
            if (prefs.networkModeNow().enabled) runCatching { networkManager.sync() }
        }
        appScope.launch {
            freezeManager.changes.filter { it > 0 }.collect {
                runCatching { freezeManager.writeBackup() }
                // Following the freeze is the default answer, so every freeze or release is
                // a change to the desired set; reconcile here rather than only when the
                // firewall's own page is open.
                if (prefs.networkModeNow().enabled) runCatching { networkManager.sync() }
            }
        }
        // Pinning is a change to the freeze record too, but it goes through the list setter
        // rather than the manager, so `changes` never sees it. Without this, the copy outside
        // the app data keeps the old pins until something else happens to be frozen.
        appScope.launch {
            prefs.freezePinned.drop(1).collect {
                runCatching { freezeManager.writeBackup() }
            }
        }
        // Locks hide and suspend apps too; their record needs the same out-of-data copy.
        appScope.launch {
            prefs.lockedApps.drop(1).collect {
                runCatching { freezeManager.writeBackup() }
            }
        }
        // A list saved by an older build has no guard yet. This writes it before the first
        // lock tap, and does nothing where root is unavailable.
        appScope.launch { runCatching { appRepository.syncLockGuard() } }
        // A limit freeze ends with the calendar day, which may have passed while this was shut.
        appScope.launch {
            runCatching { appRepository.reconcileLimitFreezes() }
            // The lift is handed straight to the rules: an app a rule keeps asleep must be
            // frozen again now, not at the next network, battery or clock event.
            if (prefs.sleepRulesNow().any { it.enabled }) {
                FreezeAutoService.applyRulesNow(this@DelugeApp, "limit")
            }
        }
        // Sleep rules need the same watcher as the screen-off freeze; it is the service that
        // hears the network and the clock, so a rule with the freeze trigger off still works.
        appScope.launch {
            if (prefs.sleepRulesNow().any { it.enabled }) {
                FreezeAutoService.sync(this@DelugeApp, true)
            }
        }
        iconPackRepository = IconPackRepository(this)
        widgetHost = DelugeAppWidgetHost(this, HOST_ID)
        // Nothing else keeps the clock widget's battery line current; see the object.
        ClockWidgetBattery.watch(this)
        // A locked app that was opened stays open for the timeout; the screen going off is the
        // moment that should stop being true, since the phone may have been handed over since.
        ContextCompat.registerReceiver(
            this,
            object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
                    appScope.launch {
                        if (prefs.appLockScreenOffNow()) AppLock.forgetAll()
                        // The screen going off is the same boundary as leaving the launcher:
                        // an app opened through the lock goes back out of sight, and the
                        // hidden flag stops whatever it was still doing.
                        appRepository.rehideLockedApps()
                    }
                }
            },
            android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // Settings offers an Unhide button for a hidden package. Hiding is still the right
        // first layer (it keeps the app out of every launcher), but it is not a boundary on
        // its own. This catches that unhide and puts the package back; suspension, applied
        // beside hiding, is what stops the app from opening in the moment before the re-hide
        // lands. The receiver is only a repair path — a killed launcher leaves the
        // suspension in place.
        ContextCompat.registerReceiver(
            this,
            object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
                    val packageName = intent.data?.schemeSpecificPart ?: return
                    // Freeze records survive this package's uninstall and reinstall on purpose:
                    // the list is the user's choice, not a fact that dies with the APK. Only
                    // the lock's own hide/suspend layer is repaired here.
                    appScope.launch {
                        if (!appRepository.isLockRevealActive(packageName)) {
                            appRepository.rehideLockedApps(only = packageName)
                        }
                    }
                }
            },
            android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_PACKAGE_CHANGED)
                addAction(android.content.Intent.ACTION_PACKAGE_ADDED)
                addAction(android.content.Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // The system lifts a pause by itself when the user answers that dialog with "unpause
        // and open": the launch comes from the share sheet or another app, so no freeze call
        // ever reaches this process. Registered-only, which is why the start above also asks
        // the device once; together they cover the pause being lifted either way.
        ContextCompat.registerReceiver(
            this,
            object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
                    val names = intent.getStringArrayExtra(EXTRA_CHANGED_PACKAGE_LIST)
                    if (names.isNullOrEmpty()) return
                    // Reconciles the whole record rather than the named packages: the answer
                    // is read from the device, so the list it reports is the one to correct.
                    appScope.launch { runCatching { freezeManager.reconcileApplied() } }
                }
            },
            android.content.IntentFilter(ACTION_PACKAGES_UNSUSPENDED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        // The automatic freeze is a running watcher rather than a scheduled job: it is started
        // and stopped from here alone, so the preference and the notification can never
        // disagree about whether something is watching the screen.
        appScope.launch {
            // Before anything reads it: an older build's state has to be in this build's shape.
            freezeManager.migrateLegacyState()
            kotlinx.coroutines.flow.combine(
                prefs.freezeEnabled,
                prefs.freezeAutoEnabled,
                prefs.sleepRules,
            ) { feature, auto, rules -> feature && (auto || rules.any { it.enabled }) }
                .collect { enabled ->
                    FreezeAutoService.sync(this@DelugeApp, enabled)
                }
        }
        // The long-press shortcuts are part of the feature, so they appear and disappear with it.
        appScope.launch {
            // The token is part of the shortcut intent; re-publishing on a rotation keeps the
            // old shortcut from silently stopping working.
            kotlinx.coroutines.flow.combine(
                prefs.freezeEnabled,
                prefs.externalControlToken,
            ) { enabled, _ -> enabled }.collect { enabled ->
                FreezeShortcuts.sync(this@DelugeApp, enabled)
            }
        }
    }

    companion object {
        const val HOST_ID = 1024

        /** `Intent.ACTION_PACKAGES_UNSUSPENDED`, hidden. The system sends it registered-only. */
        private const val ACTION_PACKAGES_UNSUSPENDED =
            "android.intent.action.PACKAGES_UNSUSPENDED"

        /** `Intent.EXTRA_CHANGED_PACKAGE_LIST`. */
        private const val EXTRA_CHANGED_PACKAGE_LIST =
            "android.intent.extra.changed_package_list"
    }
}