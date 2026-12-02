package com.jiating.caidan.ui.layout

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 按当前窗口宽度分档，不写死机型。
 * 掌玩 Mini 2 竖屏约 711dp，落在 Medium；横屏约 1138dp，落在 Expanded，但高度只有约 711dp。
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

    /** 宽屏内容分栏（菜谱详情、设置等），与导航方式无关。 */
    val twoPane: Boolean
        get() = widthClass == WindowWidthSizeClass.Expanded &&
            heightClass != WindowHeightSizeClass.Compact

    val familyColumns: Int
        get() = if (widthClass == WindowWidthSizeClass.Compact) 1 else 2

    val shoppingColumns: Int
        get() = if (widthClass == WindowWidthSizeClass.Compact) 1 else 2

    /** 首页餐次卡片列数：手机 1 列，平板 2 列。 */
    val mealCardColumns: Int
        get() = if (widthClass == WindowWidthSizeClass.Compact) 1 else 2

    val spreadDays: Boolean
        get() = widthClass != WindowWidthSizeClass.Compact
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
    val pagePadding = when (widthClass) {
        WindowWidthSizeClass.Compact -> 20.dp
        WindowWidthSizeClass.Medium -> 28.dp
        else -> 20.dp
    }
    return MenuLayout(
        widthClass = widthClass,
        heightClass = heightClass,
        pagePadding = pagePadding,
    )
}
