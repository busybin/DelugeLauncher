package dev.delugelauncher.ui.common

import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SystemMotionTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun put(scale: Float) {
        Settings.Global.putFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            scale,
        )
    }

    @Test
    fun readsTheGlobalAnimatorScale() {
        put(0f)
        assertTrue(readAnimationsOff(context))
    }

    @Test
    fun normalSpeedIsNotOff() {
        put(1f)
        assertFalse(readAnimationsOff(context))
    }

    @Test
    fun halfSpeedIsNotOff() {
        put(0.5f)
        assertFalse(readAnimationsOff(context))
    }
}
