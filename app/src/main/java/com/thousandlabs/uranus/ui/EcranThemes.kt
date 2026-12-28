package com.thousandlabs.uranus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.donnees.Theme
import com.thousandlabs.uranus.moteur.Moteur
import com.thousandlabs.uranus.moteur.Navigateur

/** Choix du mode (sombre, clair, comme le téléphone) et des palettes de couleurs. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EcranThemes(onRetour: () -> Unit) {
    val r = Navigateur.reglages
    fun mode(t: Theme) { r.theme = t; Moteur.appliquer(r) }
    EcranSecondaire("Thème", onRetour) { marges ->
        Column(Modifier.padding(marges).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            TitreSection("Mode")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                listOf(
                    Triple(Theme.SOMBRE, "Sombre", Icons.Outlined.DarkMode),
                    Triple(Theme.CLAIR, "Clair", Icons.Outlined.LightMode),
                    Triple(Theme.SYSTEME, "Téléphone", Icons.Outlined.PhoneAndroid)
                ).forEach { (t, nom, icone) ->
                    FilterChip(
                        selected = r.theme == t, onClick = { mode(t) },
                        label = { Text(nom) },
                        leadingIcon = { Icon(icone, null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
            Text(
                "« Téléphone » suit le mode sombre d'Android : le thème sombre la nuit, le thème clair le jour.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )

            TitreSection("Thèmes sombres")
            Grille(PALETTES_SOMBRES, r.paletteSombre) {
                r.paletteSombre = it.nom
                if (r.theme == Theme.CLAIR) mode(Theme.SOMBRE)
            }
            TitreSection("Thèmes clairs")
            Grille(PALETTES_CLAIRES, r.paletteClaire) {
                r.paletteClaire = it.nom
                if (r.theme == Theme.SOMBRE) mode(Theme.CLAIR)
            }
            Text(
                "Les onglets privés gardent toujours leur couleur violette, pour ne jamais les confondre.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Grille(palettes: List<Palette>, choisie: String, onChoix: (Palette) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 3,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        palettes.forEach { p -> Apercu(p, p.nom == choisie, Modifier.weight(1f)) { onChoix(p) } }
        repeat((3 - palettes.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
    }
}

/** Miniature d'un thème : un petit navigateur dessiné avec ses couleurs. */
@Composable
private fun Apercu(p: Palette, choisi: Boolean, modifier: Modifier, onClic: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.clickable(onClick = onClic)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = p.fond,
            border = BorderStroke(if (choisi) 2.5.dp else 1.dp, if (choisi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(96.dp)
        ) {
            Box {
                Column(Modifier.padding(10.dp)) {
                    Box(Modifier.size(22.dp).background(p.doux, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(8.dp).background(p.accent, CircleShape))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(12.dp).background(p.carte, RoundedCornerShape(6.dp)))
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(26.dp).height(6.dp).background(p.texte.copy(alpha = 0.7f), RoundedCornerShape(3.dp)))
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.width(14.dp).height(6.dp).background(p.second, RoundedCornerShape(3.dp)))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(14.dp).background(p.carte, RoundedCornerShape(7.dp)), contentAlignment = Alignment.CenterEnd) {
                        Box(Modifier.padding(end = 4.dp).size(8.dp).background(p.accent, CircleShape))
                    }
                }
                if (choisi) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Outlined.Check, "Thème choisi", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp)) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(p.nom, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
