package com.fuelcompare.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp

/** Fondo translúcido común de los paneles de cristal. */
val GlassSurface: Color = Color(0xB3121B21)

/** Borde claro sutil que define el cristal sobre la foto. */
val GlassBorder: Color = Color(0x40FFFFFF)

/**
 * Tarjeta de cristal: panel oscuro semitransparente con borde fino y esquinas
 * redondeadas. Si se pasa [accent] (p. ej. verde/ámbar/rojo por coste/km) el
 * panel se tiñe suavemente con ese color y el borde pasa a ser de 2 dp.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Card(
        modifier = modifier,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = accent
                ?.copy(alpha = 0.16f)
                ?.compositeOver(GlassSurface)
                ?: GlassSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(
            width = if (accent != null) 2.dp else 1.dp,
            color = accent ?: GlassBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}
