package com.thousandlabs.uranus.ui

import android.content.Intent
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.donnees.Favori
import com.thousandlabs.uranus.donnees.Visite
import com.thousandlabs.uranus.moteur.EtatTelechargement
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Telechargements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun EcranFavoris(onRetour: () -> Unit, onOuvrir: (String) -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var liste by remember { mutableStateOf<List<Favori>>(emptyList()) }
    var edition by remember { mutableStateOf<Favori?>(null) }
    var menu by remember { mutableStateOf(false) }
    LaunchedEffect(version) { liste = withContext(Dispatchers.IO) { Navigateur.base.favoris() } }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val html = runCatching { context.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } }.getOrNull()
            val n = if (html != null) Navigateur.base.importerFavorisHtml(html) else 0
            Navigateur.annonce = if (n > 0) "$n favoris importés" else "Aucun favori trouvé dans ce fichier"
            version++
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(Navigateur.base.exporterFavorisHtml().toByteArray()) } }
            Navigateur.annonce = "Favoris exportés"
        }
    }

    EcranSecondaire("Favoris", onRetour, actions = {
        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Plus") }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Importer (Brave, Chrome, Firefox…)") },
                leadingIcon = { Icon(Icons.Outlined.FileDownload, null) },
                onClick = { menu = false; importer.launch(arrayOf("text/html", "application/octet-stream", "*/*")) }
            )
            DropdownMenuItem(
                text = { Text("Exporter") },
                leadingIcon = { Icon(Icons.Outlined.FileUpload, null) },
                onClick = { menu = false; exporter.launch("favoris-uranus.html") }
            )
        }
    }) { marges ->
        if (liste.isEmpty()) {
            Column(Modifier.padding(marges)) {
                MessageVide(
                    Icons.Outlined.Bookmarks, "Aucun favori",
                    "Ajoutez une page avec le menu, ou importez vos favoris de Brave : dans Brave, Favoris, Exporter, puis ici, menu en haut à droite, Importer."
                )
            }
        } else {
            LazyColumn(Modifier.padding(marges).fillMaxSize()) {
                var dossier: String? = null
                liste.forEach { f ->
                    if (f.dossier != dossier) {
                        dossier = f.dossier
                        if (f.dossier.isNotEmpty()) item(key = "d-${f.dossier}") { TitreSection(f.dossier) }
                    }
                    item(key = f.id) {
                        LigneSite(f.url, f.titre, onClic = { onOuvrir(f.url) }) {
                            IconButton(onClick = { edition = f }) { Icon(Icons.Outlined.Edit, "Modifier", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
        }
    }

    edition?.let { f ->
        var titre by remember(f) { mutableStateOf(f.titre) }
        var url by remember(f) { mutableStateOf(f.url) }
        var dossier by remember(f) { mutableStateOf(f.dossier) }
        AlertDialog(
            onDismissRequest = { edition = null },
            title = { Text("Modifier le favori") },
            text = {
                Column {
                    OutlinedTextField(titre, { titre = it }, label = { Text("Nom") }, singleLine = true)
                    OutlinedTextField(url, { url = it }, label = { Text("Adresse") }, singleLine = true)
                    OutlinedTextField(dossier, { dossier = it }, label = { Text("Dossier (facultatif)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = { Navigateur.base.modifierFavori(f.id, titre, url, dossier.trim()); edition = null; version++ }) { Text("Enregistrer") }
            },
            dismissButton = {
                TextButton(onClick = { Navigateur.base.retirerFavori(f.url); edition = null; version++ }) { Text("Supprimer") }
            }
        )
    }
}

@Composable
fun EcranHistorique(onRetour: () -> Unit, onOuvrir: (String) -> Unit) {
    var filtre by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    var liste by remember { mutableStateOf<List<Visite>>(emptyList()) }
    var effacer by remember { mutableStateOf(false) }
    LaunchedEffect(filtre, version) { liste = withContext(Dispatchers.IO) { Navigateur.base.historique(800, filtre) } }

    EcranSecondaire("Historique", onRetour, actions = {
        IconButton(onClick = { effacer = true }) { Icon(Icons.Outlined.DeleteSweep, "Effacer l'historique") }
    }) { marges ->
        Column(Modifier.padding(marges)) {
            OutlinedTextField(
                filtre, { filtre = it }, singleLine = true,
                placeholder = { Text("Rechercher dans l'historique") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (filtre.isNotEmpty()) IconButton(onClick = { filtre = "" }) { Icon(Icons.Outlined.Close, "Effacer") } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (liste.isEmpty()) {
                MessageVide(Icons.Outlined.History, "Historique vide", if (Navigateur.reglages.garderHistorique) "Les pages visitées apparaîtront ici. Les onglets privés n'y figurent jamais." else "L'historique est désactivé dans les réglages.")
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    var jour = ""
                    liste.forEach { v ->
                        val j = DateUtils.getRelativeTimeSpanString(v.derniere, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
                        if (j != jour) { jour = j; item(key = "j-$j-${v.derniere}") { TitreSection(j) } }
                        item(key = v.url) {
                            LigneSite(v.url, v.titre, onClic = { onOuvrir(v.url) }) {
                                IconButton(onClick = { Navigateur.base.supprimerVisite(v.url); version++ }) {
                                    Icon(Icons.Outlined.Close, "Supprimer", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (effacer) {
        val choix = listOf("La dernière heure" to 3600_000L, "Aujourd'hui et hier" to 2 * 86_400_000L, "Tout" to -1L)
        AlertDialog(
            onDismissRequest = { effacer = false },
            title = { Text("Effacer l'historique") },
            text = {
                Column {
                    choix.forEach { (nom, duree) ->
                        TextButton(onClick = {
                            Navigateur.base.effacerHistorique(if (duree < 0) 0L else System.currentTimeMillis() - duree)
                            effacer = false; version++
                        }, modifier = Modifier.fillMaxWidth()) { Text(nom) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { effacer = false }) { Text("Annuler") } }
        )
    }
}

@Composable
fun EcranTelechargements(onRetour: () -> Unit) {
    val context = LocalContext.current
    EcranSecondaire("Téléchargements", onRetour) { marges ->
        if (Telechargements.liste.isEmpty()) {
            Column(Modifier.padding(marges)) {
                MessageVide(Icons.Outlined.Download, "Aucun téléchargement", "Les fichiers sont enregistrés dans le dossier Téléchargements/Uranus du téléphone.")
            }
        } else {
            LazyColumn(Modifier.padding(marges).fillMaxSize()) {
                items(Telechargements.liste, key = { it.id }) { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.nom, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val detail = when (t.etat) {
                                EtatTelechargement.EN_COURS -> Formatter.formatShortFileSize(context, t.recus) +
                                    (if (t.total > 0) " sur " + Formatter.formatShortFileSize(context, t.total) else "")
                                EtatTelechargement.TERMINE -> "Terminé · " + Formatter.formatShortFileSize(context, t.recus)
                                EtatTelechargement.ECHEC -> "Échec : " + (t.erreur ?: "")
                                EtatTelechargement.ANNULE -> "Annulé"
                            }
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (t.etat == EtatTelechargement.EN_COURS) {
                                if (t.total > 0) LinearProgressIndicator(progress = { t.recus.toFloat() / t.total }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                                else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                            }
                        }
                        when (t.etat) {
                            EtatTelechargement.EN_COURS -> IconButton(onClick = { Telechargements.annuler(t) }) { Icon(Icons.Outlined.Close, "Annuler") }
                            EtatTelechargement.TERMINE -> {
                                IconButton(onClick = {
                                    t.uri?.let { u ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, t.type)
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                                        }.onFailure { Navigateur.annonce = "Aucune application ne peut ouvrir ce fichier." }
                                    }
                                }) { Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, "Ouvrir") }
                                IconButton(onClick = {
                                    t.uri?.let { u ->
                                        context.startActivity(Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).setType(t.type).putExtra(Intent.EXTRA_STREAM, u)
                                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Partager"
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                    }
                                }) { Icon(Icons.Outlined.Share, "Partager") }
                            }
                            EtatTelechargement.ECHEC, EtatTelechargement.ANNULE -> {
                                IconButton(onClick = {
                                    Telechargements.retirer(t)
                                    TelechargementDirect.enregistrer(context, t.source, null)
                                }) { Icon(Icons.Outlined.Refresh, "Réessayer") }
                            }
                        }
                        IconButton(onClick = { Telechargements.retirer(t) }) { Icon(Icons.Outlined.Delete, "Retirer de la liste", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
    }
}
