package com.kefanlee.hongguoqingtiao

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.materialswitch.MaterialSwitch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "zh-rCN-w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {
    @Before fun disconnectedService() {
        AdSkipService.running.value = false
        AdSkipService.state.value = AdSkipService.State.IDLE
        AdSkipService.skipCount.value = 0
        AdSkipService.countdownRemain.value = -1
    }

    private fun render(activity: MainActivity, name: String) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        val root = activity.findViewById<View>(android.R.id.content)
        val image = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        canvas.drawColor(activity.getColor(R.color.canvas))
        root.draw(canvas)
        val previews = File("build/previews").apply { mkdirs() }
        File(previews, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    @Test fun launcherIcon() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val icon = requireNotNull(controller.get().getDrawable(R.mipmap.ic_launcher))
        val image = Bitmap.createBitmap(320, 320, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, image.width, image.height)
        icon.draw(Canvas(image))
        val previews = File("build/previews").apply { mkdirs() }
        File(previews, "launcher.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertEquals(controller.get().getColor(R.color.icon_tile), image.getPixel(160, 32))
        val center = image.getPixel(160, 160)
        assertTrue(android.graphics.Color.red(center) > android.graphics.Color.green(center) + 60)
        image.recycle()
        controller.pause().stop().destroy()
    }

    @Test fun standaloneNavigationAndSettings() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val nav = activity.findViewById<BottomNavigationView>(R.id.navigation)
        render(activity, "home")
        assertFalse(activity.findViewById<View>(R.id.btnTestSwipe).isEnabled)
        assertEquals(activity.getString(R.string.status_off), activity.findViewById<TextView>(R.id.statusPill).text)
        assertFalse(Prefs.isFeedbackButtonEnabled(activity))
        activity.findViewById<View>(R.id.rowAuto).performClick()
        assertFalse(Prefs.isAutoSwipeEnabled(activity))
        nav.selectedItemId = R.id.navRules
        render(activity, "rules")
        assertTrue(activity.findViewById<View>(R.id.pageRules).isVisible)
        assertFalse(activity.findViewById<View>(R.id.pageHome).isVisible)
        assertEquals(5, activity.findViewById<SeekBar>(R.id.delayBar).progress)
        assertEquals(2, activity.findViewById<SeekBar>(R.id.fallbackBar).progress)
        activity.findViewById<MaterialSwitch>(R.id.switchVisualFallback).performClick()
        assertFalse(Prefs.isVisualAdFallbackEnabled(activity))
        nav.selectedItemId = R.id.navTools
        render(activity, "tools")
        assertTrue(activity.findViewById<View>(R.id.btnCheckUpdate).isShown)
        activity.findViewById<View>(R.id.btnReleases).performClick()
        assertEquals(GitHubReleases.PAGE, shadowOf(activity).nextStartedActivity.dataString)
        activity.findViewById<MaterialSwitch>(R.id.switchFeedback).performClick()
        controller.recreate()
        val restored = controller.get()
        assertTrue(restored.findViewById<View>(R.id.pageTools).isVisible)
        assertTrue(restored.findViewById<MaterialSwitch>(R.id.switchFeedback).isChecked)
        restored.onBackPressedDispatcher.onBackPressed()
        assertTrue(restored.findViewById<View>(R.id.pageHome).isVisible)
        assertFalse(restored.findViewById<MaterialSwitch>(R.id.switchAuto).isChecked)
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "zh-rCN-w390dp-h844dp-night-xhdpi")
    fun darkModeServiceTransitions() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        AdSkipService.running.value = true
        AdSkipService.skipCount.value = 128
        render(activity, "night")
        val status = activity.findViewById<TextView>(R.id.statusPill)
        assertEquals(activity.getString(R.string.status_on), status.text)
        assertEquals("128", activity.findViewById<TextView>(R.id.countText).text.toString())
        activity.findViewById<MaterialSwitch>(R.id.switchAuto).performClick()
        assertEquals(activity.getString(R.string.status_paused), status.text)
        activity.findViewById<View>(R.id.btnPrimary).performClick()
        assertTrue(Prefs.isAutoSwipeEnabled(activity))
        AdSkipService.state.value = AdSkipService.State.AD_COUNTDOWN
        AdSkipService.countdownRemain.value = 4
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(activity.getString(R.string.state_countdown_fmt, 4),
            activity.findViewById<TextView>(R.id.stateText).text)
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "zh-rCN-w320dp-h568dp-mdpi")
    fun narrowScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        render(activity, "compact")
        val title = activity.findViewById<TextView>(R.id.pageTitle)
        assertEquals(1, title.lineCount)
        assertTrue(activity.findViewById<View>(R.id.pageHome).canScrollVertically(1))
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "zh-rCN-w1024dp-h720dp-land-mdpi")
    fun landscapeTablet() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        render(activity, "tablet")
        assertEquals(620, activity.findViewById<View>(R.id.contentColumn).width)
        controller.pause().stop().destroy()
    }
}
