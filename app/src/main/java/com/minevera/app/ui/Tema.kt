package com.minevera.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta "interior de nevera": azules profundos, cristal y luz fría.
val Hielo = Color(0xFF7FD8FF)
val HieloSuave = Color(0xFFBFEAFF)
val TextoPrincipal = Color(0xFFEAF6FF)
val TextoSecundario = Color(0xFF9DB7C9)
val TextoTenue = Color(0xFF6B8799)

val FondoNevera1 = Color(0xFF091A26)
val FondoNevera2 = Color(0xFF123247)
val FondoNevera3 = Color(0xFF0A1D2B)
val FondoNevera4 = Color(0xFF06121B)

val SuperficieCristal = Color(0xFF123044)
val BordeCristal = Color(0x1FFFFFFF)
val FondoDialogo = Color(0xFF0F2536)

val VerdeOk = Color(0xFF6EE7A8)
val Ambar = Color(0xFFFFC857)
val Naranja = Color(0xFFFF9F5A)
val RojoAlerta = Color(0xFFFF6B6B)

private val EsquemaOscuro = darkColorScheme(
    primary = Hielo,
    onPrimary = Color(0xFF052031),
    primaryContainer = Color(0xFF1B4A63),
    onPrimaryContainer = Color(0xFFDFF6FF),
    secondary = HieloSuave,
    onSecondary = Color(0xFF052031),
    background = FondoNevera1,
    onBackground = TextoPrincipal,
    surface = FondoDialogo,
    onSurface = TextoPrincipal,
    surfaceVariant = Color(0xFF173447),
    onSurfaceVariant = TextoSecundario,
    outline = Color(0xFF3B647E),
    error = RojoAlerta,
    onError = Color(0xFF2A0606)
)

@Composable
fun MiNeveraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EsquemaOscuro, content = content)
}
