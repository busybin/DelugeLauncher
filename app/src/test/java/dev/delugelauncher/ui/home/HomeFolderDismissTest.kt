package dev.delugelauncher.ui.home

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import dev.delugelauncher.R
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.CornerAction
import dev.delugelauncher.data.Folder
import dev.delugelauncher.data.FrozenLook
import dev.delugelauncher.data.HapticFeedback
import dev.delugelauncher.data.HomeAlignment
import dev.delugelauncher.data.HomePaddings
import dev.delugelauncher.data.IconSide
import dev.delugelauncher.data.PaddingSlot
import dev.delugelauncher.data.QuickLaunchSlot
import dev.delugelauncher.data.ShortcutSwipe
import dev.delugelauncher.widget.WidgetSlotActions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * An open folder has three ways out, not one. BACK always worked; HOME only scrolled the
 * list back to the top and left the drawer open, and bare wallpaper had no tap handler at
 * all because the only background gesture was the long-press menu.
 *
 * HOME arrives as a new [homeIntentTick], and the window is rebuilt with it here for the
 * same reason: the launcher receives it as a fresh intent, not as state it drags along.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class HomeFolderDismissTest {

    @get:Rule
    val compose = createComposeRule()

    private var rootHeightDp: Dp = Dp.Unspecified

    /** The HOME tick the current composition is reading. */
    private var tick by mutableStateOf(0)

    private fun app(id: String) = AppInfo(
        componentName = ComponentName("com.example.$id", "com.example.$id.Main"),
        label = id,
    )

    private val folderName = "Open This"
    private val members = listOf("m1", "m2", "m3").map(::app)

    /** One folder at the top, plain rows under it, so there is wallpaper left to tap. */
    private fun homeFavorites() = listOf(
        FavoriteEntry.FolderRef(
            Folder(id = "f", name = folderName, apps = members.map { it.key }),
        ),
    ) + (1..3).map { app("a$it") }.map(FavoriteEntry::App)

    /** The home screen over [homeFavorites], in the given HOME-tick state. */
    private fun showHome(homeTick: Int = 0) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Touch the string table on the same context the screen uses, so a missing resource
        // fails here rather than at first composition.
        context.getString(R.string.home_folder_choose_apps)
        val apps = homeFavorites().flatMap {
            when (it) {
                is FavoriteEntry.App -> listOf(it.app)
                is FavoriteEntry.FolderRef -> emptyList()
            }
        } + members
        tick = homeTick
        compose.setContent {

            rootHeightDp = LocalConfiguration.current.screenHeightDp.dp
            HomeScreen(
                homeIntentTick = tick,
                closeFolderOnLaunch = true,
                showFavoriteIcons = false,
                showEmptyHint = false,
                avoidStatusBar = false,
                markWorkApps = false,
                textShadow = false,
                compactTapArea = false,
                textShadowStrength = 0,
                favoritesReorderable = false,
                shortcutSwipe = ShortcutSwipe.OFF,
                favorites = homeFavorites(),
                nameOverrides = emptyMap(),
                iconSizeDp = 48,
                labelSizeSp = 12,
                itemSpacingDp = 8,
                sidePaddingDp = 16,
                widgetSidePaddingDp = 8,
                widgetOffsetXDp = 0,
                onSetSidePadding = {},
                onSetWidgetSidePadding = {},
                onSetWidgetOffsetX = {},
                paddings = HomePaddings.Default,
                widgetIds = emptyList(),
                homeTwoColumnPortrait = false,
                homeTwoColumnLandscape = false,
                disguiseNames = emptyMap(),
                folderDisguise = emptyMap(),
                widgetPosition = 0,
                widgetHeightDp = 180,
                widgetsStacked = false,
                widgetTick = 0,
                hapticFeedback = HapticFeedback.OFF,
                nowPlayingEnabled = false,
                nowPlayingHeightDp = 0,
                onResizeNowPlaying = {},
                widgetActions = WidgetSlotActions(
                    onAddWidget = {},
                    onRemoveWidget = {},
                    onWidgetSettings = {},
                    onAppInfo = {},
                    onResize = {},
                    onOpenSettings = {},
                ),
                onLaunch = {},
                onRemoveFavorite = {},
                onHideFavorite = {},
                onOpenFolderApp = {},
                onRemoveFromFolder = { _, _ -> },
                onRenameFolder = { _, _ -> },
                onChangeFolderIcon = {},
                onResetFolderIcon = {},
                onDeleteFolder = {},
                onManageFolder = {},
                onMoveToFolder = {},
                appsByKey = apps.associateBy { it.key },
                onReorderHome = { _, _, _ -> },
                onCommitPadding = { _: PaddingSlot, _: Int -> },
                onFavoritesBoundsChanged = { _, _ -> },
                onFavoritesCleared = {},
                nowPlayingHasContent = false,
                contentColor = Color.White,
                showFavoriteLabels = true,
                frozenLook = FrozenLook.DIMMED,
                pinchToResize = false,
                onSetIconSize = {},
                lockedApps = emptySet(),
                onToggleLock = {},
                alignment = HomeAlignment.LEFT,
                iconSide = IconSide.LEFT,
                editMode = false,
                onEditModeChange = {},
                onEditScrubBand = {},
                centerFavorites = false,
                swipeUpOpensAppList = false,
                onSwipeUpDrag = { _, _ -> },
                onSwipeUpEnd = {},
                quickLaunchEnabled = false,
                onQuickLaunch = { _: QuickLaunchSlot -> },
                onPeekStatusBar = {},
                onExpandShade = {},
                onDoubleTapBackground = null,
                onManageFavorites = {},
                onChangeWallpaper = {},
                onSetName = { _, _ -> },
                onChangeIcon = {},
                onAppInfo = {},
                onUninstall = {},
                onUnpinShortcut = {},
                onOpenSettings = {},
                cornerButtonApp = null,
                cornerButtonIsSearch = false,
                cornerTapAction = CornerAction.DO_NOTHING,
                cornerSwipeAction = CornerAction.DO_NOTHING,
                onCornerAction = {},
                onCornerSwipeAction = {},
                cornerPos = null,
                onSetCornerPos = { _, _ -> },
                onCornerBoundsChanged = { _: Rect? -> },
                cornerSwipeBound = false,
                onCornerOwnershipChanged = {},
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun homeButtonClosesAnOpenFolder() {
        showHome(homeTick = 0)
        compose.onNodeWithText(folderName).performClick()
        compose.waitForIdle()
        assertTrue("the folder did not open", isShown(members.first().label))

        // HOME lands as a new intent, which the screen sees as a higher tick.
        tick = 1
        compose.waitForIdle()

        assertFalse("HOME left the folder open", isShown(members.first().label))
    }

    @Test
    fun tappingTheWallpaperClosesAnOpenFolder() {
        showHome()
        compose.onNodeWithText(folderName).performClick()
        compose.waitForIdle()
        assertTrue("the folder did not open", isShown(members.first().label))

        // Bare wallpaper. The same press must not also open the customize menu: a tap that
        // closes a folder ends there.
        compose.onRoot().performClick()
        compose.waitForIdle()

        assertFalse("a wallpaper tap left the folder open", isShown(members.first().label))
    }

    /** Whether a label is laid out right now, i.e. the node exists and has bounds. */
    private fun isShown(label: String): Boolean = runCatching {
        compose.onNodeWithText(label).getBoundsInRoot()
        true
    }.getOrDefault(false)
}
