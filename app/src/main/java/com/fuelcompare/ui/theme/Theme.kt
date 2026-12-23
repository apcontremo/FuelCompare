package com.fuelcompare.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.fuelcompare.R

/**
 * Tema "cristal" de FuelCompare: la foto de la carretera ocupa toda la pantalla
 * y las superficies (tarjetas, barra de navegación, diálogos) son paneles
 * oscuros translúcidos que dejan ver el fondo sin perder legibilidad.
 */
private val GlassColors = darkColorScheme(
    primary = Color(0xFF5CE1D0),
    onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF00514A),
    onPrimaryContainer = Color(0xFFB8F5EE),
    secondary = Color(0xFF9FE7DE),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF1E5B55),
    onSecondaryContainer = Color(0xFFD6FFF9),
    tertiary = Color(0xFFFFC078),
    onTertiary = Color(0xFF3D2600),
    tertiaryContainer = Color(0xFF5C3D00),
    onTertiaryContainer = Color(0xFFFFDDB8),
    background = Color.Transparent,
    onBackground = Color(0xFFF2F7F8),
    surface = Color(0xE610181D),
    onSurface = Color(0xFFF2F7F8),
    surfaceVariant = Color(0xB3141F26),
    onSurfaceVariant = Color(0xFFC5D3D6),
    outline = Color(0x99FFFFFF),
    outlineVariant = Color(0x40FFFFFF),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0000),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE1E7E8),
    inverseOnSurface = Color(0xFF10181D),
    inversePrimary = Color(0xFF00695C),
    surfaceDim = Color(0x990B1116),
    surfaceBright = Color(0xCC31404A),
    surfaceContainerLowest = Color(0xE60B1116),
    surfaceContainerLow = Color(0xCC10181E),
    surfaceContainer = Color(0xCC141E25),
    surfaceContainerHigh = Color(0xD919242C),
    surfaceContainerHighest = Color(0xE61F2B34)
)

@Composable
fun FuelCompareTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GlassColors) {
        Box(Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(R.drawable.fondo_carretera),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Velo oscuro para que el texto y los paneles se lean sobre cualquier
            // zona de la foto (cielo claro arriba, asfalto abajo).
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xA60B131A),
                            0.45f to Color(0x800B131A),
                            1.0f to Color(0xCC0B131A)
                        )
                    )
            )
            content()
        }
    }
}
