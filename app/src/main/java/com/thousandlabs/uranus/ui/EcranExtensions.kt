package com.thousandlabs.uranus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.moteur.Extensions
import com.thousandlabs.uranus.moteur.Navigateur
import org.mozilla.geckoview.WebExtension

@Composable
fun EcranExtensions(onRetour: () -> Unit, onOuvrir: (String) -> Unit) {
    val rt = Navigateur.runtime
    var aSupprimer by remember { mutableStateOf<WebExtension?>(null) }
    EcranSecondaire("Extensions", onRetour) { marges ->
        LazyColumn(Modifier.padding(marges).fillMaxSize()) {
            item {
                CarteInfo(
                    Icons.Outlined.Info,
                    "Uranus accepte les extensions Firefox. uBlock Origin est installé d'office. Les extensions sont mises à jour automatiquement chaque jour.",
                    modifier = Modifier.padding(16.dp)
                )
            }
            item {
                LigneAction(Icons.Outlined.Add, "Ajouter des extensions", "Catalogue officiel addons.mozilla.org") { onOuvrir(Extensions.URL_CATALOGUE) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            if (Extensions.liste.isEmpty()) {
                item { MessageVide(Icons.Outlined.Extension, "Aucune extension", "uBlock Origin s'installera au prochain lancement avec une connexion.") }
            }
            items(Extensions.liste, key = { it.id }) { e ->
                val m = e.metaData
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Extension, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.name ?: e.id, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Version ${m.version}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = m.enabled, onCheckedChange = { Extensions.activer(rt, e, it, Navigateur::ouvrirPopup) })
                        }
                        m.description?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Checkbox(checked = m.allowedInPrivateBrowsing, onCheckedChange = { Extensions.autoriserPrive(rt, e, it, Navigateur::ouvrirPopup) })
                            Icon(Icons.Outlined.VisibilityOff, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text("Onglets privés", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            if (m.optionsPageUrl != null) {
                                IconButton(onClick = { m.optionsPageUrl?.let(onOuvrir) }) { Icon(Icons.Outlined.Settings, "Réglages de l'extension") }
                            }
                            IconButton(onClick = { aSupprimer = e }) { Icon(Icons.Outlined.Delete, "Désinstaller") }
                        }
                    }
                }
            }
        }
    }
    aSupprimer?.let { e ->
        AlertDialog(
            onDismissRequest = { aSupprimer = null },
            title = { Text("Désinstaller ${e.metaData.name ?: "l'extension"} ?") },
            text = { if (e.id == Extensions.ID_UBLOCK) Text("Sans uBlock Origin, les publicités ne sont plus bloquées dans les pages (la protection contre les pisteurs reste active).") },
            confirmButton = {
                TextButton(onClick = {
                    if (e.id == Extensions.ID_UBLOCK) Navigateur.reglages.bloqueur = false
                    Extensions.desinstaller(rt, e, Navigateur::ouvrirPopup); aSupprimer = null
                }) { Text("Désinstaller") }
            },
            dismissButton = { TextButton(onClick = { aSupprimer = null }) { Text("Annuler") } }
        )
    }
}

/** Confirmation d'installation d'une extension depuis addons.mozilla.org. */
@Composable
fun DemandeInstallation() {
    val d = Extensions.demande.value ?: return
    var prive by remember(d) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { Extensions.repondre(false, false) },
        title = { Text("Ajouter ${d.extension.metaData.name ?: "cette extension"} ?") },
        text = {
            Column {
                val droits = d.permissions.mapNotNull { traduirePermission(it) }.distinct()
                if (droits.isNotEmpty() || d.origines.isNotEmpty()) {
                    Text("Elle pourra :", fontWeight = FontWeight.SemiBold)
                    droits.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                    if (d.origines.any { it == "<all_urls>" || it.startsWith("*://*/") }) Text("• Lire et modifier toutes les pages", style = MaterialTheme.typography.bodySmall)
                    else if (d.origines.isNotEmpty()) Text("• Agir sur : " + d.origines.take(4).joinToString(", "), style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Checkbox(checked = prive, onCheckedChange = { prive = it })
                    Text("Autoriser dans les onglets privés")
                }
            }
        },
        confirmButton = { TextButton(onClick = { Extensions.repondre(true, prive) }) { Text("Ajouter") } },
        dismissButton = { TextButton(onClick = { Extensions.repondre(false, false) }) { Text("Annuler") } }
    )
}

private fun traduirePermission(p: String): String? = when (p) {
    "tabs" -> "Accéder aux onglets"
    "history" -> "Lire l'historique"
    "bookmarks" -> "Lire et modifier les favoris"
    "downloads" -> "Gérer les téléchargements"
    "cookies" -> "Lire et modifier les cookies"
    "webRequest", "webRequestBlocking" -> "Filtrer les requêtes réseau"
    "storage", "unlimitedStorage" -> null
    "clipboardRead" -> "Lire le presse-papiers"
    "clipboardWrite" -> "Écrire dans le presse-papiers"
    "geolocation" -> "Connaître votre position"
    "notifications" -> "Afficher des notifications"
    "privacy" -> "Modifier les réglages de confidentialité"
    "proxy" -> "Contrôler le proxy"
    "nativeMessaging" -> "Communiquer avec d'autres applications"
    "browsingData" -> "Effacer les données de navigation"
    else -> null
}
