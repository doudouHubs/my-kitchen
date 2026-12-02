package com.jiating.caidan

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 掌玩 Mini 2：1920×1200、270dpi。
 * 竖屏 1200×1920（约 711×1138dp），横屏 1920×1200（约 1138×711dp）。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PadScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w711dp-h1138dp-port-270dpi")
    fun portrait() = capture(folder = "portrait", twoPane = false)

    @Test
    @Config(qualifiers = "w1138dp-h711dp-land-270dpi")
    fun landscape() = capture(folder = "landscape", twoPane = true)

    private fun capture(folder: String, twoPane: Boolean) {
        val out = File("../docs/screenshots/pad/$folder").apply { mkdirs() }
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("林家小厨").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "week.png")

        rule.onNodeWithText("菜谱").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("番茄炒蛋").fetchSemanticsNodes().isNotEmpty()
        }
        if (twoPane) {
            rule.onNodeWithText("番茄炒蛋").performClick()
            rule.waitUntil(timeoutMillis = 10_000) {
                rule.onAllNodesWithText("菜谱份量").fetchSemanticsNodes().isNotEmpty()
            }
            save(out, "recipes.png")
        } else {
            save(out, "recipes.png")
            rule.onNodeWithText("番茄炒蛋").performClick()
            rule.waitUntil(timeoutMillis = 10_000) {
                rule.onAllNodesWithText("用料").fetchSemanticsNodes().isNotEmpty()
            }
            save(out, "recipe-detail.png")
            rule.runOnUiThread {
                rule.activity.onBackPressedDispatcher.onBackPressed()
            }
            rule.waitForIdle()
        }

        rule.onNodeWithText("本周").performClick()
        rule.onNodeWithText("生成本周采购清单").assertIsDisplayed().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("蔬果").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "shopping.png")

        rule.onNodeWithText("家人").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("林妈妈").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "family.png")

        rule.onNodeWithText("设置").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("家庭名称").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "settings.png")
    }

    private fun save(out: File, name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File(out, name)
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("screenshot ${file.absolutePath} ${bitmap.width}x${bitmap.height}")
    }
}
