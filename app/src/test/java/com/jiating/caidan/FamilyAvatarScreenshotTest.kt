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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-420dpi")
class FamilyAvatarScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun captureFamilyEditorAvatars() {
        val out = File("../docs/screenshots").apply { mkdirs() }
        val artifacts = File("/opt/cursor/artifacts").apply { mkdirs() }

        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("今天吃什么").fetchSemanticsNodes().isNotEmpty()
        }
        clickLast("家人")
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("林妈妈").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("林妈妈")[0].performClick()
        rule.waitUntil(15_000) {
            rule.onAllNodesWithText("卡通头像").fetchSemanticsNodes().isNotEmpty() &&
                rule.onAllNodesWithText("爸爸").fetchSemanticsNodes().isNotEmpty()
        }
        save(out, "06-family-editor-avatars.png")
        save(artifacts, "06-family-editor-avatars.png")
    }

    private fun clickLast(text: String) {
        val nodes = rule.onAllNodesWithText(text)
        val count = nodes.fetchSemanticsNodes().size
        require(count > 0) { "找不到文案：$text" }
        nodes[count - 1].performClick()
    }

    private fun save(out: File, name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(out, name)).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
