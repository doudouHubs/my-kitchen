package com.jiating.caidan

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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

        clickText("菜谱", preferLast = true)
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("搜索菜名、食材或标签").fetchSemanticsNodes().isNotEmpty()
        }
        val sampleDish = firstVisibleDishName()
        if (twoPane) {
            clickText(sampleDish, preferLast = false)
            rule.waitUntil(timeoutMillis = 10_000) {
                rule.onAllNodesWithText("菜谱份量").fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodesWithText("用料").fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodesWithText("谁会做").fetchSemanticsNodes().isNotEmpty()
            }
            save(out, "recipes.png")
        } else {
            save(out, "recipes.png")
            clickText(sampleDish, preferLast = false)
            rule.waitUntil(timeoutMillis = 10_000) {
                rule.onAllNodesWithText("用料").fetchSemanticsNodes().isNotEmpty() ||
                    rule.onAllNodesWithText("谁会做").fetchSemanticsNodes().isNotEmpty()
            }
            save(out, "recipe-detail.png")
            rule.runOnUiThread {
                rule.activity.onBackPressedDispatcher.onBackPressed()
            }
            rule.waitForIdle()
        }

        clickText("首页", preferLast = true)
        save(out, "home.png")

        clickText("家人", preferLast = true)
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("林妈妈").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "family.png")

        clickText("设置", preferLast = true)
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("家庭名称").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "settings.png")
    }

    private fun clickText(text: String, preferLast: Boolean) {
        val nodes = rule.onAllNodesWithText(text)
        val count = nodes.fetchSemanticsNodes().size
        require(count > 0) { "找不到文案：$text" }
        val index = if (preferLast) count - 1 else 0
        nodes[index].performClick()
    }

    private fun firstVisibleDishName(): String {
        val candidates = listOf(
            "蒸蛋羹",
            "酸辣土豆丝",
            "红烧茄子",
            "简易红烧肉",
            "西红柿炒鸡蛋",
            "番茄炒蛋",
        )
        return candidates.first {
            rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()
        }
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
