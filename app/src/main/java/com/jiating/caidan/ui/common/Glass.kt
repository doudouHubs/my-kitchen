package com.jiating.caidan.ui.common

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.jiating.caidan.ui.theme.LocalMealPalette
import com.jiating.caidan.ui.theme.categoryColor
import com.jiating.caidan.ui.theme.dishImageUrl
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule

internal val LocalMealBackdrop = staticCompositionLocalOf<Backdrop?> { null }
internal val LocalMealGlassEnabled = staticCompositionLocalOf { false }
internal val LocalMealGlassLens = staticCompositionLocalOf { false }

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val glassEnabled = LocalMealGlassEnabled.current
    if (!glassEnabled) {
        Box(modifier.fillMaxSize()) {
            GlassBackdropCanvas(Modifier.fillMaxSize())
            content()
        }
        return
    }
    val backdrop = rememberLayerBackdrop {
        drawContent()
    }
    Box(modifier.fillMaxSize()) {
        GlassBackdropCanvas(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        )
        CompositionLocalProvider(LocalMealBackdrop provides backdrop) {
            content()
        }
    }
}

@Composable
private fun GlassBackdropCanvas(modifier: Modifier = Modifier) {
    val palette = LocalMealPalette.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .background(palette.backdrop)
            .drawBehind {
                val cool = if (dark) Color(0xFF3D7EFF) else Color(0xFF7EB6FF)
                val warm = if (dark) Color(0xFF7A5CFF) else Color(0xFFFFC58A)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cool.copy(alpha = if (dark) 0.28f else 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.minDimension * 0.72f,
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(warm.copy(alpha = if (dark) 0.18f else 0.26f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.78f),
                        radius = size.minDimension * 0.68f,
                    ),
                    radius = size.minDimension * 0.68f,
                    center = Offset(size.width * 0.92f, size.height * 0.78f),
                )
            },
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    highlighted: Boolean = false,
    dense: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMealPalette.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val backdrop = LocalMealBackdrop.current
    val lensEnabled = LocalMealGlassLens.current
    val container = if (dark) {
        Color(0xFF121212).copy(alpha = 0.42f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.46f)
    }
    if (backdrop != null) {
        val resolvedShape = (shape as? CornerBasedShape) ?: RoundedCornerShape(28.dp)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { resolvedShape },
                    effects = {
                        vibrancy()
                        if (dense) {
                            blur(4f.dp.toPx())
                        } else {
                            blur(8f.dp.toPx())
                            if (lensEnabled) {
                                lens(16f.dp.toPx(), 32f.dp.toPx())
                            }
                        }
                    },
                    highlight = { Highlight.Default },
                    shadow = { if (dense) null else Shadow.Default },
                    onDrawSurface = {
                        drawRect(container)
                        if (highlighted) {
                            drawRect(Color(0xFF0A84FF).copy(alpha = 0.10f))
                        }
                    },
                ),
            content = content,
        )
        return
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = if (dark) 0.10f else 0.42f),
                        0.18f to Color.Transparent,
                    ),
                )
            },
        shape = shape,
        color = palette.glassFill,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                palette.glassStroke
            },
        ),
        shadowElevation = if (Build.VERSION.SDK_INT >= 31) 2.dp else 8.dp,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val backdrop = LocalMealBackdrop.current
    val lensEnabled = LocalMealGlassLens.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    if (backdrop != null) {
        val glassContent = MaterialTheme.colorScheme.primary
        CompositionLocalProvider(LocalContentColor provides glassContent) {
            Row(
                modifier
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            vibrancy()
                            blur(2f.dp.toPx())
                            if (lensEnabled) {
                                lens(12f.dp.toPx(), 24f.dp.toPx())
                            }
                        },
                        highlight = { Highlight.Default },
                        onDrawSurface = {
                            drawRect(
                                if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.38f),
                            )
                        },
                    )
                    .clickable(role = Role.Button, onClick = onClick)
                    .height(48.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
        return
    }
    val fallbackContainer = if (dark) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(0xFF0057D9)
    }
    val fallbackContent = if (dark) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        Color.White
    }
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = fallbackContainer,
            contentColor = fallbackContent,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides fallbackContent) {
            content()
        }
    }
}

/** 兼容旧调用名，统一成玻璃卡片。 */
@Composable
fun WarmCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Unspecified,
    dense: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(
        modifier = modifier,
        highlighted = borderColor != Color.Unspecified &&
            borderColor != MaterialTheme.colorScheme.outlineVariant,
        dense = dense,
        content = content,
    )
}

@Composable
fun RecipeHeroImage(
    dishName: String,
    category: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = dishName,
) {
    val context = LocalContext.current
    val fallback = Brush.linearGradient(
        listOf(
            categoryColor(category).copy(alpha = 0.85f),
            categoryColor(category).copy(alpha = 0.35f),
            MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(0.dp))
            .background(fallback),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(dishImageUrl(dishName, category))
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f),
                    ),
                ),
        )
    }
}
