package com.pizzeria.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.LocalPizza
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Paleta de colores centralizada
object PizzeriaColors {
    val PrimaryRed = Color(0xFFC62828)
    val PrimaryRedDark = Color(0xFF8E0000)
    val PrimaryContainer = Color(0xFFFFEBEE)
    val SecondaryOrange = Color(0xFFEF6C00)
    val SecondaryContainer = Color(0xFFFFF3E0)
    val BackgroundLight = Color(0xFFF6F6F8)
    val SurfaceWhite = Color(0xFFFFFFFF)
    val SuccessGreen = Color(0xFF2E7D32)
    val SuccessContainer = Color(0xFFE8F5E9)
    val TextDark = Color(0xFF1C1B1F)
    val TextMuted = Color(0xFF616161)
}

private val LightPizzeriaScheme = lightColorScheme(
    primary = PizzeriaColors.PrimaryRed,
    onPrimary = Color.White,
    primaryContainer = PizzeriaColors.PrimaryContainer,
    onPrimaryContainer = PizzeriaColors.PrimaryRedDark,
    secondary = PizzeriaColors.SecondaryOrange,
    onSecondary = Color.White,
    secondaryContainer = PizzeriaColors.SecondaryContainer,
    background = PizzeriaColors.BackgroundLight,
    surface = PizzeriaColors.SurfaceWhite,
    onBackground = PizzeriaColors.TextDark,
    onSurface = PizzeriaColors.TextDark
)

@Composable
fun PizzeriaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightPizzeriaScheme,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp)
        ),
        content = content
    )
}

/**
 * Contenedor responsivo:
 * - En celulares ocupa el 100% con márgenes cómodos.
 * - En PC / Web centra el contenido con un ancho máximo elegante (maxWidth).
 */
@Composable
fun ResponsiveContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 1024.dp,
    content: @Composable BoxScope.(isWideScreen: Boolean) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth > 680.dp && this.maxWidth > 680.dp
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxSize()
                .padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 12.dp)
        ) {
            content(isWide)
        }
    }
}

/**
 * Barra superior unificada para todos los roles
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PizzeriaTopBar(
    title: String,
    roleBadge: String,
    onLogout: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalPizza,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = roleBadge.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        actions = {
            TextButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Salir",
                    tint = Color.White
                )
                Spacer(Modifier.width(4.dp))
                Text("Salir", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

/**
 * Banner de alertas de éxito o error
 */
@Composable
fun StatusBanner(
    message: String?,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    if (message.isNullOrBlank()) return
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer else PizzeriaColors.SuccessContainer
    val fg = if (isError) MaterialTheme.colorScheme.error else PizzeriaColors.SuccessGreen

    Surface(
        color = bg,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = fg,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(12.dp)
        )
    }
}