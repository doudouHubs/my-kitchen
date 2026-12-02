package com.jiating.caidan.ui.common

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.jiating.caidan.ui.theme.LocalMealPalette
import com.jiating.caidan.ui.theme.categoryColor
import com.jiating.caidan.ui.theme.dishImageUrl

@Composable
fun GlassBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LocalMealPalette.current.backdrop),
    ) {
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalMealPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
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
        shadowElevation = if (Build.VERSION.SDK_INT >= 31) 0.dp else 6.dp,
        tonalElevation = 0.dp,
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/** 兼容旧调用名，统一成玻璃卡片。 */
@Composable
fun WarmCard(
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassCard(
        modifier = modifier,
        highlighted = borderColor != Color.Unspecified &&
            borderColor != MaterialTheme.colorScheme.outlineVariant,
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
