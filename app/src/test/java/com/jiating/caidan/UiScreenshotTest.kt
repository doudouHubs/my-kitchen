package com.jiating.caidan

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class UiScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun captureMainScreens() {
        val out = File("../docs/screenshots").apply { mkdirs() }
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("林家小厨").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("家庭菜单").fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitForIdle()
        save(out, "01-home.png")

        rule.onNodeWithText("菜谱").performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("番茄炒蛋").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("西红柿炒鸡蛋").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("简易红烧肉").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "02-recipes.png")

        rule.onNodeWithText("冰箱").performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("冰箱库存").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "03-fridge.png")

        rule.onNodeWithText("家人").performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("林妈妈").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "04-family.png")

        rule.onNodeWithText("设置").performClick()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithText("家庭名称").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "05-settings.png")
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
