package com.jiating.caidan.ui.layout

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 布局以平板（掌玩 Mini 2 等）为优先：宽屏分栏、更大边距与头像触控区；
 * 手机 Compact 再收紧为单列。
 *
 * 掌玩 Mini 2 竖屏约 711dp → Medium；横屏约 1138×711dp → Expanded × Medium。
 */
@Immutable
data class MenuLayout(
    val widthClass: WindowWidthSizeClass,
    val heightClass: WindowHeightSizeClass,
    val pagePadding: Dp,
) {
    /** 统一底部导航；平板横屏也不再使用侧边栏。 */
    val useRail: Boolean
        get() = false

    val isPad: Boolean
        get() = widthClass != WindowWidthSizeClass.Compact

    /**
     * 宽屏内容分栏（菜谱列表+详情、设置双栏等）。
     * 平板横屏优先开启；高度极矮（Compact）时仍单栏以免挤爆。
     */
    val twoPane: Boolean
        get() = isPad &&
            widthClass == WindowWidthSizeClass.Expanded &&
            heightClass != WindowHeightSizeClass.Compact

    /** 家人列表列数：手机 1、平板竖屏 2、平板横屏 3。 */
    val familyColumns: Int
        get() = when (widthClass) {
            WindowWidthSizeClass.Compact -> 1
            WindowWidthSizeClass.Medium -> 2
            else -> 3
        }

    /** 首页餐次卡片列数：手机 1 列，平板 2 列。 */
    val mealCardColumns: Int
        get() = if (widthClass == WindowWidthSizeClass.Compact) 1 else 2

    val spreadDays: Boolean
        get() = isPad

    /** 家人列表头像边长（dp）。 */
    val memberListAvatarDp: Int
        get() = if (isPad) 72 else 48

    /** 菜谱「谁会做」气泡边长。 */
    val canCookBubbleDp: Int
        get() = if (isPad) 48 else 36

    /** 编辑页头像选项外框。 */
    val avatarChoiceDp: Int
        get() = if (isPad) 88 else 64

    /** 编辑页当前选中预览头像。 */
    val avatarPreviewDp: Int
        get() = if (isPad) 112 else 72

    /** 平板编辑页是否左右分栏（头像选型 | 表单）。 */
    val editorSplit: Boolean
        get() = isPad && widthClass == WindowWidthSizeClass.Expanded
}

@Composable
fun rememberMenuLayout(): MenuLayout {
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp
    val height = configuration.screenHeightDp
    val widthClass = when {
        width < 600 -> WindowWidthSizeClass.Compact
        width < 840 -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }
    val heightClass = when {
        height < 480 -> WindowHeightSizeClass.Compact
        height < 900 -> WindowHeightSizeClass.Medium
        else -> WindowHeightSizeClass.Expanded
    }
    // 平板边距更大，避免内容贴边；Expanded 横屏略收一点给分栏留白。
    val pagePadding = when (widthClass) {
        WindowWidthSizeClass.Compact -> 20.dp
        WindowWidthSizeClass.Medium -> 32.dp
        else -> 28.dp
    }
    return MenuLayout(
        widthClass = widthClass,
        heightClass = heightClass,
        pagePadding = pagePadding,
    )
}
