package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.domain.JarColorKey
import com.example.domain.JarIconKey
import com.example.ui.theme.EmeraldMist
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JarAmber
import com.example.ui.theme.JarAmberSoft
import com.example.ui.theme.JarSage
import com.example.ui.theme.JarSageSoft
import com.example.ui.theme.JarSlate
import com.example.ui.theme.JarSlateSoft
import com.example.ui.theme.JarTeal
import com.example.ui.theme.JarTealSoft
import com.example.ui.theme.JarTerracotta
import com.example.ui.theme.JarTerracottaSoft

data class JarSwatch(
    val accent: Color,
    val softBg: Color
)

fun jarSwatchFor(colorKey: String): JarSwatch {
    return when (JarColorKey.fromKey(colorKey)) {
        JarColorKey.EMERALD -> JarSwatch(EmeraldPrimary, EmeraldMist)
        JarColorKey.TEAL -> JarSwatch(JarTeal, JarTealSoft)
        JarColorKey.AMBER -> JarSwatch(JarAmber, JarAmberSoft)
        JarColorKey.TERRACOTTA -> JarSwatch(JarTerracotta, JarTerracottaSoft)
        JarColorKey.SAGE -> JarSwatch(JarSage, JarSageSoft)
        JarColorKey.SLATE -> JarSwatch(JarSlate, JarSlateSoft)
    }
}

fun jarIconFor(iconKey: String): ImageVector {
    return when (JarIconKey.fromKey(iconKey)) {
        JarIconKey.SAVINGS -> Icons.Rounded.Savings
        JarIconKey.TRAVEL -> Icons.Rounded.FlightTakeoff
        JarIconKey.HOME -> Icons.Rounded.Home
        JarIconKey.EMERGENCY -> Icons.Rounded.Shield
        JarIconKey.TECH -> Icons.Rounded.Devices
        JarIconKey.GIFT -> Icons.Rounded.CardGiftcard
    }
}

@Composable
fun LocalArtImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}
