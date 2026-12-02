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
import androidx.compose.ui.test.performScrollTo
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 在没有可用画面缓冲的环境里，用 Robolectric 把真正的 Compose 界面画出来。
 * 数据来自应用自己的首次启动预置，不是手写的假图。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class UiScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun captureMainScreens() {
        val out = File("../docs/screenshots").apply { mkdirs() }
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("林家小厨").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("鱼香肉丝").performScrollTo()
        rule.waitForIdle()
        rule.onNodeWithText("林妈妈：不能吃辣").performScrollTo()
        rule.waitForIdle()
        save(out, "01-week.png")

        rule.onNodeWithText("菜谱").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("番茄炒蛋").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "02-recipes.png")

        rule.onNodeWithText("番茄炒蛋").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("用料").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "03-recipe-detail.png")

        rule.runOnUiThread {
            rule.activity.onBackPressedDispatcher.onBackPressed()
        }
        rule.waitForIdle()
        rule.onNodeWithText("本周").performClick()
        rule.onNodeWithText("生成本周采购清单").assertIsDisplayed().performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("采购清单").fetchSemanticsNodes().isNotEmpty() &&
                rule.onAllNodesWithText("按本周菜单生成").fetchSemanticsNodes().isEmpty()
        }
        save(out, "04-shopping.png")

        rule.onNodeWithText("家人").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("林妈妈").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "05-family.png")

        rule.onNodeWithText("设置").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("家庭名称").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "06-settings.png")
    }

    private fun save(out: File, name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val file = File(out, name)
        FileOutputStream(file).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("screenshot ${file.absolutePath} ${file.length()} bytes ${bitmap.width}x${bitmap.height}")
    }
}
