package com.puneet.soundbox.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val TvBg = Color(0xFF0B1220)
val TvSurface = Color(0xFF131C2E)
val TvSurfaceFocused = Color(0xFF1B273D)
val TvBorder = Color(0xFF25324A)
val TvGreen = Color(0xFF22C55E)
val TvAmber = Color(0xFFF59E0B)
val TvBlue = Color(0xFF3B82F6)
val TvTextPrimary = Color(0xFFF8FAFC)
val TvTextSecondary = Color(0xFF94A3B8)

@Composable
fun PuneetTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = TvBg,
            surface = TvSurface,
            primary = TvGreen,
            secondary = TvBlue
        ),
        content = content
    )
}

@Composable
fun TvFocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isFocused) TvSurfaceFocused else TvSurface)
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) TvGreen else TvBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        content()
    }
}

