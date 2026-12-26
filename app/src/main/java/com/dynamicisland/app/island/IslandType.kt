package com.dynamicisland.app.island

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.movableContentOf
import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.dynamicisland.app.data.IslandFont
import com.dynamicisland.app.data.IslandSettings
import com.dynamicisland.app.ui.Inter
import java.io.File

object IslandType {
    var family: FontFamily by mutableStateOf(Inter)
        private set

    var shift: Int by mutableIntStateOf(0)
        private set

    var actionAccent: Color? by mutableStateOf(null)
        private set

    private var key: String? = null

    fun apply(context: Context, s: IslandSettings) {
        val k = "${s.islandFont}|${s.customFontFile}"
        if (k != key) {
            key = k
            family = when (s.islandFont) {
                IslandFont.INTER -> Inter
                IslandFont.SYSTEM -> FontFamily.Default
                IslandFont.CUSTOM -> customFamily(context, s.customFontFile) ?: Inter
            }
        }
        shift = s.fontWeightShift.coerceIn(-1, 2)
        actionAccent = if (s.actionColorEnabled) Color(s.actionColor) else null
    }

    fun fontsDir(context: Context) = File(context.filesDir, "fonts")

    fun isFont(file: File): Boolean = runCatching { Typeface.createFromFile(file) != null }.getOrDefault(false)

    private fun customFamily(context: Context, name: String): FontFamily? {
        if (name.isEmpty()) return null
        val f = File(fontsDir(context), name)
        if (!f.isFile || !isFont(f)) return null
        return runCatching { FontFamily(Font(f)) }.getOrNull()
    }
}

val FontWeight.island: FontWeight
    get() {
        val shift = IslandType.shift
        return if (shift == 0) this else FontWeight((weight + shift * 100).coerceIn(100, 900))
    }

private fun TextStyle.islandText(family: FontFamily): TextStyle =
    copy(fontFamily = family, fontWeight = (fontWeight ?: FontWeight.Normal).island)

private fun islandTypography(family: FontFamily): Typography = Typography().let { t ->
    t.copy(
        displayLarge = t.displayLarge.islandText(family),
        displayMedium = t.displayMedium.islandText(family),
        displaySmall = t.displaySmall.islandText(family),
        headlineLarge = t.headlineLarge.islandText(family),
        headlineMedium = t.headlineMedium.islandText(family),
        headlineSmall = t.headlineSmall.islandText(family),
        titleLarge = t.titleLarge.islandText(family),
        titleMedium = t.titleMedium.islandText(family),
        titleSmall = t.titleSmall.islandText(family),
        bodyLarge = t.bodyLarge.islandText(family),
        bodyMedium = t.bodyMedium.islandText(family),
        bodySmall = t.bodySmall.islandText(family),
        labelLarge = t.labelLarge.islandText(family),
        labelMedium = t.labelMedium.islandText(family),
        labelSmall = t.labelSmall.islandText(family),
    )
}

@Composable
fun IslandTheme(content: @Composable () -> Unit) {
    val family = IslandType.family
    val shift = IslandType.shift
    val typography = remember(family, shift) { islandTypography(family) }
    MaterialTheme(colorScheme = darkColorScheme(), typography = typography, content = content)
}

@Composable
fun Scaled(percent: Int, content: @Composable () -> Unit) {
    if (percent == 100) {
        content()
        return
    }
    val d = LocalDensity.current
    val k = percent.coerceIn(70, 130) / 100f
    CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale), content = content)
}

@Composable
fun Rotated(degrees: Int, content: @Composable () -> Unit) {
    // Movable content keeps the island's animation state when the window turns upright for live lyrics.
    val latest by rememberUpdatedState(content)
    val island = remember { movableContentOf { latest() } }
    if (degrees == 0) {
        island()
        return
    }
    val conf = LocalConfiguration.current
    val portrait = remember(conf) {
        Configuration(conf).apply {
            val w = screenWidthDp
            screenWidthDp = screenHeightDp
            screenHeightDp = w
            orientation = Configuration.ORIENTATION_PORTRAIT
        }
    }
    CompositionLocalProvider(LocalConfiguration provides portrait) {
        Layout(island) { measurables, constraints ->
            val along = constraints.maxHeight
            val inward = constraints.maxWidth
            val placeables = measurables.map { it.measure(Constraints.fixed(along, inward)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeables.forEach { p ->
                    if (degrees < 0) {
                        p.placeWithLayer(0, along) {
                            rotationZ = -90f
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    } else {
                        p.placeWithLayer(inward, 0) {
                            rotationZ = 90f
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                }
            }
        }
    }
}
