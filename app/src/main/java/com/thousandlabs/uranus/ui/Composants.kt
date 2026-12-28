package com.thousandlabs.uranus.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.donnees.Theme

const val URL_DEPOT = "https://github.com/ThousandLabs-Games/ThousandLabs-Games-Uranus"
const val URL_SITE = "https://thousandlabs-games.github.io"

private val Sombre = darkColorScheme(
    primary = Color(0xFF7FD4FF),
    onPrimary = Color(0xFF00263A),
    primaryContainer = Color(0xFF123A57),
    onPrimaryContainer = Color(0xFFCDEBFF),
    secondary = Color(0xFFA899FF),
    onSecondary = Color(0xFF1C1250),
    secondaryContainer = Color(0xFF2E2566),
    onSecondaryContainer = Color(0xFFE5DEFF),
    tertiary = Color(0xFF6FE3C1),
    background = Color(0xFF0A0F1E),
    onBackground = Color(0xFFE6ECFF),
    surface = Color(0xFF0A0F1E),
    onSurface = Color(0xFFE6ECFF),
    surfaceVariant = Color(0xFF1A2342),
    onSurfaceVariant = Color(0xFFA9B4D6),
    surfaceContainerLowest = Color(0xFF070B17),
    surfaceContainerLow = Color(0xFF0F1628),
    surfaceContainer = Color(0xFF131B31),
    surfaceContainerHigh = Color(0xFF18213B),
    surfaceContainerHighest = Color(0xFF1F2946),
    outline = Color(0xFF3A4670),
    outlineVariant = Color(0xFF263052),
    error = Color(0xFFFF8A80)
)

private val Clair = lightColorScheme(
    primary = Color(0xFF00658F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC7E7FF),
    onPrimaryContainer = Color(0xFF001E2E),
    secondary = Color(0xFF5B4EC9),
    secondaryContainer = Color(0xFFE5DEFF),
    tertiary = Color(0xFF006B55),
    background = Color(0xFFF7F9FF),
    surface = Color(0xFFF7F9FF),
    surfaceVariant = Color(0xFFDDE3F0),
    onSurfaceVariant = Color(0xFF41485A),
    surfaceContainerLow = Color(0xFFF0F3FA),
    surfaceContainer = Color(0xFFEAEEF7),
    surfaceContainerHigh = Color(0xFFE3E8F3),
    surfaceContainerHighest = Color(0xFFDCE2EE),
    outline = Color(0xFF727A8E)
)

/** Couleurs des onglets privés : violet profond, pour ne jamais les confondre. */
val VioletPrive = Color(0xFF2A1B5E)
val VioletPriveClair = Color(0xFFB9A6FF)

@Composable
fun ThemeUranus(theme: Theme, contenu: @Composable () -> Unit) {
    val sombre = when (theme) {
        Theme.SOMBRE -> true
        Theme.CLAIR -> false
        Theme.SYSTEME -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (sombre) Sombre else Clair, content = contenu)
}

fun ouvrirLien(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}

fun partagerTexte(context: Context, texte: String, titre: String? = null) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texte)
    if (titre != null) i.putExtra(Intent.EXTRA_SUBJECT, titre)
    context.startActivity(Intent.createChooser(i, "Partager").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun copier(context: Context, texte: String) {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return
    cm.setPrimaryClip(android.content.ClipData.newPlainText("Uranus", texte))
}

fun lirePressePapiers(context: Context): String? {
    val cm = context.getSystemService(android.content.ClipboardManager::class.java) ?: return null
    return runCatching { cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString() }.getOrNull()
}

fun hote(url: String): String = Uri.parse(url).host?.removePrefix("www.") ?: url

/** Écran secondaire avec barre de titre et bouton retour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranSecondaire(
    titre: String,
    onRetour: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    contenu: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titre, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Retour") }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { marges -> contenu(marges) }
}

@Composable
fun TitreSection(texte: String) {
    Text(
        texte.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 6.dp)
    )
}

@Composable
fun LigneInterrupteur(
    icone: ImageVector,
    titre: String,
    detail: String?,
    valeur: Boolean,
    actif: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = actif) { onChange(!valeur) }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titre, color = if (actif) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = valeur, onCheckedChange = if (actif) onChange else null, enabled = actif)
    }
}

@Composable
fun LigneAction(icone: ImageVector, titre: String, detail: String? = null, fleche: Boolean = true, onClic: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClic)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titre)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (fleche) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun CarteInfo(icone: ImageVector, texte: String, modifier: Modifier = Modifier, contenu: @Composable ColumnScope.() -> Unit = {}) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
                Text(texte, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            contenu()
        }
    }
}

@Composable
fun MessageVide(icone: ImageVector, titre: String, texte: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Spacer(Modifier.size(56.dp))
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Spacer(Modifier.size(12.dp))
        Text(titre, style = MaterialTheme.typography.titleMedium)
        Text(
            texte,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** Pastille ronde avec l'initiale d'un site (aucune icône téléchargée chez un tiers). */
@Composable
fun Initiale(url: String, taille: Int = 40) {
    val h = hote(url)
    val lettre = h.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "·"
    val teintes = listOf(0xFF2B5F8A, 0xFF4B3F99, 0xFF1F6B5C, 0xFF7A3E66, 0xFF6B5A1F, 0xFF2F4A7D, 0xFF5E2F7D, 0xFF2D6B3A)
    val fond = Color(teintes[(h.hashCode() and 0x7fffffff) % teintes.size])
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(taille.dp).clip(RoundedCornerShape((taille / 3.2).dp)).background(fond)
    ) {
        Text(lettre, color = Color.White, fontWeight = FontWeight.SemiBold, style = if (taille > 44) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun LigneSite(url: String, titre: String, detail: String? = null, onClic: () -> Unit, fin: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClic).padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Initiale(url, 36)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titre.ifBlank { hote(url) }, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                detail ?: url, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        fin()
    }
}
