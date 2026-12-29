package dev.cashire.hideout.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import dev.cashire.hideout.compose.theme.DarkGrey
import dev.cashire.hideout.compose.theme.DarkPrimary
import dev.cashire.hideout.compose.theme.Red400
import dev.cashire.hideout.compose.theme.Red500
import dev.cashire.hideout.compose.theme.Red700
import dev.cashire.hideout.compose.theme.Shapes
import dev.cashire.hideout.ui.theme.Typography
import dev.cashire.hideout.compose.theme.White
import com.google.accompanist.systemuicontroller.rememberSystemUiController

private val DarkColorPalette = darkColors(
    primary = DarkGrey,
    primaryVariant = Red400,
    secondary = Red400,
    onPrimary = White,
    surface = Color(0xFD1F1F1F),
    onSecondary = Color.Black
)

private val LightColorPalette = lightColors(
    primary = Red500,
    primaryVariant = Red700,
    secondary = Red400,
    background = Color(0xFFFAFAFA)
)

@Composable
fun HideoutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val systemUiController = rememberSystemUiController()
    DisposableEffect(systemUiController, true) {
        systemUiController.setSystemBarsColor(Color.Transparent, false)
        onDispose {}
    }

    val colors = if (darkTheme) {
        DarkColorPalette
    } else {
        DarkColorPalette
    }

    MaterialTheme(
        colors = colors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}

private val DarkPalette = darkColors(
    primary = Red400,
    primaryVariant = DarkPrimary
    //surface = Color(0xFE1F1F1F)
)

private val LightPalette = lightColors(
    primary = Red400,
    primaryVariant = Red700
)

@Composable
fun TheHideoutTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val systemUiController = rememberSystemUiController()

    val colors = if (darkTheme) {
        DarkPalette
    } else {
        LightPalette
    }

    systemUiController.setStatusBarColor(colors.primaryVariant)

    MaterialTheme(
        colors = colors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}