package com.thousandlabs.uranus.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.thousandlabs.uranus.donnees.Theme
import com.thousandlabs.uranus.moteur.Navigateur

/**
 * Un thème complet : fond, cartes, textes, bordures, couleur principale ([accent]), sa version douce ([doux]),
 * la couleur du texte posé dessus ([surAccent]) et une couleur secondaire ([second]). Même principe qu'Ohara.
 * Les palettes sont enregistrées par leur nom : ne jamais renommer une palette existante.
 */
class Palette(
    val nom: String, val sombre: Boolean, val fond: Color, val carte: Color, val texte: Color, val discret: Color,
    val bordure: Color, val accent: Color, val doux: Color, val surAccent: Color, val second: Color
)

private fun p(nom: String, sombre: Boolean, vararg c: Long) =
    Palette(nom, sombre, Color(c[0]), Color(c[1]), Color(c[2]), Color(c[3]), Color(c[4]), Color(c[5]), Color(c[6]), Color(c[7]), Color(c[8]))

val PALETTES_SOMBRES: List<Palette> = listOf(
    p("Uranus", true, 0xFF061322, 0xFF0D2233, 0xFFE3F1F4, 0xFF9DB7C2, 0xFF203B4B, 0xFF5ED9D6, 0xFF0E4A5E, 0xFF00302F, 0xFFFFE9A8),
    p("Abysses", true, 0xFF000000, 0xFF0B1114, 0xFFE2EEF0, 0xFF98AEB5, 0xFF1C2A2F, 0xFF4FD1CC, 0xFF0B3A3E, 0xFF00302F, 0xFFFFE9A8),
    p("Braise", true, 0xFF17181D, 0xFF222329, 0xFFECEDEF, 0xFFA4A6AD, 0xFF33353C, 0xFFFF6B3D, 0xFF4A2418, 0xFF2A0C02, 0xFFFFC36B),
    p("Poséidon", true, 0xFF0A1630, 0xFF132246, 0xFFEAF0FF, 0xFFA3B1D1, 0xFF25365F, 0xFF7EA8FF, 0xFF1E3466, 0xFF0A1A40, 0xFFB8E1FF),
    p("Pluton", true, 0xFF17112B, 0xFF221A3D, 0xFFF1ECFF, 0xFFB4A8D4, 0xFF382C5C, 0xFFC29BFF, 0xFF3A2766, 0xFF1E0F3D, 0xFFFFD6F4),
    p("Or", true, 0xFF111111, 0xFF1C1B19, 0xFFF4F0E6, 0xFFB3AC9A, 0xFF33302A, 0xFFE3B53A, 0xFF3A3018, 0xFF1C1400, 0xFFFFE9A8),
    p("Forêt", true, 0xFF0D1A15, 0xFF15261F, 0xFFE5F0EA, 0xFFA0B6AA, 0xFF263B31, 0xFF5FD3A0, 0xFF1C3D2F, 0xFF03150D, 0xFFE8F5B0)
)

val PALETTES_CLAIRES: List<Palette> = listOf(
    p("Uranus clair", false, 0xFFF4FAFA, 0xFFE8F0F0, 0xFF161D1D, 0xFF3F4949, 0xFFD4DFDF, 0xFF00696B, 0xFFB8F1EE, 0xFFFFFFFF, 0xFF7A5C00),
    p("Lagon", false, 0xFFEAF7F6, 0xFFDDF0EE, 0xFF0E2626, 0xFF4E6969, 0xFFC0E0DE, 0xFF0B7575, 0xFFD0EEEC, 0xFFFFFFFF, 0xFF8A6100),
    p("Papier", false, 0xFFFAFAF8, 0xFFF0F0EC, 0xFF1B1C1A, 0xFF55595A, 0xFFDCDCD6, 0xFF2B5C9E, 0xFFDFE9F7, 0xFFFFFFFF, 0xFF9A5B13),
    p("Aube", false, 0xFFFFF6F2, 0xFFFBE9E1, 0xFF2A1712, 0xFF6E5750, 0xFFEFD2C6, 0xFFD9481F, 0xFFFDDFD4, 0xFFFFFFFF, 0xFF8A5A00),
    p("Lavande", false, 0xFFF6F3FF, 0xFFECE6FB, 0xFF1D1730, 0xFF5D5677, 0xFFD9D0F2, 0xFF6A4BC4, 0xFFE6DDFF, 0xFFFFFFFF, 0xFF9A4F7A)
)

fun paletteSombre(nom: String) = PALETTES_SOMBRES.firstOrNull { it.nom == nom } ?: PALETTES_SOMBRES[0]
fun paletteClaire(nom: String) = PALETTES_CLAIRES.firstOrNull { it.nom == nom } ?: PALETTES_CLAIRES[0]

private fun Color.vers(o: Color, f: Float) = Color(red + (o.red - red) * f, green + (o.green - green) * f, blue + (o.blue - blue) * f, 1f)

private fun schema(p: Palette) = (if (p.sombre) darkColorScheme() else lightColorScheme()).copy(
    primary = p.accent, onPrimary = p.surAccent, primaryContainer = p.doux, onPrimaryContainer = p.texte,
    inversePrimary = if (p.sombre) p.accent.vers(Color.Black, 0.45f) else p.accent.vers(Color.White, 0.55f),
    secondary = p.second, onSecondary = p.fond, secondaryContainer = p.second.vers(p.fond, 0.7f), onSecondaryContainer = p.texte,
    tertiary = p.accent.vers(p.texte, 0.35f), onTertiary = p.fond, tertiaryContainer = p.doux, onTertiaryContainer = p.texte,
    background = p.fond, onBackground = p.texte, surface = p.fond, onSurface = p.texte, surfaceTint = p.accent,
    surfaceVariant = p.carte.vers(p.bordure, 0.45f), onSurfaceVariant = p.discret,
    surfaceBright = if (p.sombre) p.carte.vers(p.texte, 0.08f) else p.fond, surfaceDim = p.carte,
    surfaceContainerLowest = if (p.sombre) p.fond.vers(Color.Black, 0.3f) else Color.White,
    surfaceContainerLow = p.fond.vers(p.carte, 0.55f), surfaceContainer = p.carte,
    surfaceContainerHigh = p.carte.vers(p.bordure, 0.3f), surfaceContainerHighest = p.carte.vers(p.bordure, 0.6f),
    inverseSurface = p.texte, inverseOnSurface = p.fond,
    outline = p.discret.vers(p.fond, 0.45f), outlineVariant = p.bordure,
    error = if (p.sombre) Color(0xFFFF8A80) else Color(0xFFB3261E)
)

/** Palette affichée en ce moment, selon le mode choisi (sombre, clair ou comme le téléphone). */
@Composable
fun paletteActuelle(theme: Theme): Palette {
    val r = Navigateur.reglages
    val sombre = when (theme) {
        Theme.SOMBRE -> true
        Theme.CLAIR -> false
        Theme.SYSTEME -> isSystemInDarkTheme()
    }
    return if (sombre) paletteSombre(r.paletteSombre) else paletteClaire(r.paletteClaire)
}

@Composable
fun ThemeUranus(theme: Theme, contenu: @Composable () -> Unit) {
    val p = paletteActuelle(theme)
    val vue = LocalView.current
    if (!vue.isInEditMode) SideEffect {
        val fenetre = (vue.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(fenetre, vue).apply {
            isAppearanceLightStatusBars = !p.sombre
            isAppearanceLightNavigationBars = !p.sombre
        }
    }
    MaterialTheme(colorScheme = schema(p), content = contenu)
}
