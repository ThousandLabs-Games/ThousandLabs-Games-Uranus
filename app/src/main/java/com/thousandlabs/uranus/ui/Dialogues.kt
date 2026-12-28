package com.thousandlabs.uranus.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.moteur.Invite
import com.thousandlabs.uranus.moteur.Navigateur
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoSession.PermissionDelegate
import org.mozilla.geckoview.GeckoSession.PromptDelegate
import java.util.Calendar

/** Affiche la première fenêtre en attente demandée par une page. */
@Composable
fun Dialogues(onFichier: (Invite.Fichier) -> Unit) {
    val i = Navigateur.invites.firstOrNull() ?: return
    fun fini() { Navigateur.invites.remove(i) }
    val site = i.onglet?.url?.let { hote(it) } ?: ""

    when (i) {
        is Invite.Alerte -> AlertDialog(
            onDismissRequest = { i.r.complete(i.prompt.dismiss()); fini() },
            title = { Text(site.ifBlank { "Message" }) },
            text = { Text(i.message) },
            confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.dismiss()); fini() }) { Text("OK") } }
        )

        is Invite.Confirmation -> AlertDialog(
            onDismissRequest = { i.r.complete(i.prompt.confirm(PromptDelegate.ButtonPrompt.Type.NEGATIVE)); fini() },
            title = { Text(site.ifBlank { "Confirmation" }) },
            text = { Text(i.message) },
            confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(PromptDelegate.ButtonPrompt.Type.POSITIVE)); fini() }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(PromptDelegate.ButtonPrompt.Type.NEGATIVE)); fini() }) { Text("Annuler") } }
        )

        is Invite.Saisie -> {
            var texte by remember(i) { mutableStateOf(i.defaut) }
            AlertDialog(
                onDismissRequest = { i.r.complete(i.prompt.dismiss()); fini() },
                title = { Text(site.ifBlank { "Saisie" }) },
                text = {
                    Column {
                        if (i.message.isNotBlank()) Text(i.message)
                        Spacer(Modifier.size(8.dp))
                        OutlinedTextField(texte, { texte = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(texte)); fini() }) { Text("OK") } },
                dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.dismiss()); fini() }) { Text("Annuler") } }
            )
        }

        is Invite.Identification -> {
            var nom by remember(i) { mutableStateOf(i.prompt.authOptions.username ?: "") }
            var mdp by remember(i) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { i.r.complete(i.prompt.dismiss()); fini() },
                title = { Text("Identification requise") },
                text = {
                    Column {
                        Text(i.message.ifBlank { site })
                        Spacer(Modifier.size(8.dp))
                        OutlinedTextField(nom, { nom = it }, label = { Text("Nom d'utilisateur") }, singleLine = true)
                        OutlinedTextField(
                            mdp, { mdp = it }, label = { Text("Mot de passe") }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(nom, mdp)); fini() }) { Text("Se connecter") } },
                dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.dismiss()); fini() }) { Text("Annuler") } }
            )
        }

        is Invite.Choix -> Choix(i) { fini() }

        is Invite.Couleur -> {
            val couleurs = listOf(
                "#000000", "#ffffff", "#e53935", "#d81b60", "#8e24aa", "#5e35b1", "#3949ab", "#1e88e5",
                "#039be5", "#00acc1", "#00897b", "#43a047", "#7cb342", "#c0ca33", "#fdd835", "#ffb300",
                "#fb8c00", "#f4511e", "#6d4c41", "#757575", "#546e7a"
            )
            AlertDialog(
                onDismissRequest = { i.r.complete(i.prompt.dismiss()); fini() },
                title = { Text("Choisir une couleur") },
                text = { PaletteCouleurs(couleurs) { c -> i.r.complete(i.prompt.confirm(c)); fini() } },
                confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.dismiss()); fini() }) { Text("Annuler") } }
            )
        }

        is Invite.DateHeure -> DateHeure(i) { fini() }

        is Invite.Fenetre -> AlertDialog(
            onDismissRequest = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() },
            title = { Text("Fenêtre surgissante bloquée") },
            text = { Text("$site veut ouvrir une nouvelle fenêtre" + (i.cible?.let { " :\n${it.take(120)}" } ?: ".")) },
            confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.ALLOW)); fini() }) { Text("Autoriser") } },
            dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() }) { Text("Bloquer") } }
        )

        is Invite.Renvoi -> AlertDialog(
            onDismissRequest = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() },
            title = { Text("Renvoyer le formulaire ?") },
            text = { Text("Les informations déjà envoyées seront envoyées une seconde fois (par exemple un paiement).") },
            confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.ALLOW)); fini() }) { Text("Renvoyer") } },
            dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() }) { Text("Annuler") } }
        )

        is Invite.Quitter -> AlertDialog(
            onDismissRequest = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() },
            title = { Text("Quitter la page ?") },
            text = { Text("Les modifications non enregistrées seront perdues.") },
            confirmButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.ALLOW)); fini() }) { Text("Quitter") } },
            dismissButton = { TextButton(onClick = { i.r.complete(i.prompt.confirm(AllowOrDeny.DENY)); fini() }) { Text("Rester") } }
        )

        is Invite.Autorisation -> {
            val quoi = when (i.type) {
                PermissionDelegate.PERMISSION_GEOLOCATION -> "connaître votre position"
                PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "vous envoyer des notifications"
                PermissionDelegate.PERMISSION_PERSISTENT_STORAGE -> "conserver des données sur le téléphone"
                PermissionDelegate.PERMISSION_STORAGE_ACCESS -> "accéder à ses cookies depuis un autre site"
                PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS -> "lire des vidéos protégées (DRM)"
                PermissionDelegate.PERMISSION_XR -> "utiliser la réalité virtuelle"
                PermissionDelegate.PERMISSION_LOCAL_DEVICE_ACCESS, PermissionDelegate.PERMISSION_LOCAL_NETWORK_ACCESS ->
                    "accéder aux appareils de votre réseau local"
                else -> "obtenir une autorisation"
            }
            AlertDialog(
                onDismissRequest = { i.r.complete(PermissionDelegate.ContentPermission.VALUE_DENY); fini() },
                title = { Text(i.site) },
                text = { Text("Ce site veut $quoi.") },
                confirmButton = { TextButton(onClick = { i.r.complete(PermissionDelegate.ContentPermission.VALUE_ALLOW); fini() }) { Text("Autoriser") } },
                dismissButton = { TextButton(onClick = { i.r.complete(PermissionDelegate.ContentPermission.VALUE_DENY); fini() }) { Text("Refuser") } }
            )
        }

        is Invite.Media -> {
            val camera = i.videos?.firstOrNull { it.source == PermissionDelegate.MediaSource.SOURCE_CAMERA } ?: i.videos?.firstOrNull()
            val micro = i.audios?.firstOrNull()
            val quoi = listOfNotNull(camera?.let { "la caméra" }, micro?.let { "le micro" }).joinToString(" et ")
            AlertDialog(
                onDismissRequest = { i.rappel.reject(); fini() },
                title = { Text(i.site) },
                text = { Text("Ce site veut utiliser ${quoi.ifBlank { "un périphérique" }}.") },
                confirmButton = { TextButton(onClick = { i.rappel.grant(camera, micro); fini() }) { Text("Autoriser") } },
                dismissButton = { TextButton(onClick = { i.rappel.reject(); fini() }) { Text("Refuser") } }
            )
        }

        is Invite.MenuLien -> MenuLien(i) { fini() }

        is Invite.Fichier -> LaunchedEffect(i) { onFichier(i) }

        is Invite.Telechargement -> {
            val context = LocalContext.current
            val apk = i.nom.endsWith(".apk", true) || i.type == "application/vnd.android.package-archive"
            val taille = if (i.taille > 0) " (" + android.text.format.Formatter.formatShortFileSize(context, i.taille) + ")" else ""
            AlertDialog(
                onDismissRequest = { runCatching { i.flux.close() }; fini() },
                title = { Text("Télécharger ce fichier ?") },
                text = {
                    Column {
                        Text("« ${i.nom} »$taille", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                        Text("Depuis $site", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (apk) {
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "C'est une application Android. N'installez que les applications venant d'une source de confiance.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        com.thousandlabs.uranus.moteur.Telechargements.demarrer(context.applicationContext, i.nom, i.type, i.source, i.taille, i.flux)
                        fini()
                    }) { Text("Télécharger") }
                },
                dismissButton = { TextButton(onClick = { runCatching { i.flux.close() }; fini() }) { Text("Annuler") } }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaletteCouleurs(couleurs: List<String>, onChoix: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        couleurs.forEach { c ->
            Box(
                Modifier.size(36.dp).background(Color(android.graphics.Color.parseColor(c)), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onChoix(c) }
            )
        }
    }
}

@Composable
private fun Choix(i: Invite.Choix, fini: () -> Unit) {
    val p = i.prompt
    val multiple = p.type == PromptDelegate.ChoicePrompt.Type.MULTIPLE
    // Les groupes (optgroup) sont aplatis : leurs éléments sont listés à la suite du titre du groupe.
    val elements = remember(i) {
        buildList {
            p.choices.forEach { c ->
                if (c.items != null) {
                    add(c)
                    c.items!!.forEach { add(it) }
                } else add(c)
            }
        }
    }
    val choisis = remember(i) { mutableStateListOf<String>().apply { addAll(elements.filter { it.selected }.map { it.id }) } }
    AlertDialog(
        onDismissRequest = { i.r.complete(p.dismiss()); fini() },
        title = { p.title?.takeIf { it.isNotBlank() }?.let { Text(it) } },
        text = {
            LazyColumn(Modifier.heightIn(max = 460.dp)) {
                items(elements) { c ->
                    if (c.separator) {
                        Spacer(Modifier.size(6.dp))
                    } else if (c.items != null) {
                        Text(
                            c.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !c.disabled) {
                                if (multiple) {
                                    if (c.id in choisis) choisis.remove(c.id) else choisis.add(c.id)
                                } else {
                                    i.r.complete(p.confirm(c)); fini()
                                }
                            }.padding(vertical = 4.dp)
                        ) {
                            if (multiple) Checkbox(checked = c.id in choisis, onCheckedChange = null, enabled = !c.disabled)
                            else RadioButton(selected = c.selected, onClick = null, enabled = !c.disabled)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                c.label, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                color = if (c.disabled) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (multiple) TextButton(onClick = { i.r.complete(p.confirm(choisis.toTypedArray())); fini() }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = { i.r.complete(p.dismiss()); fini() }) { Text("Annuler") } }
    )
}

@Composable
private fun DateHeure(i: Invite.DateHeure, fini: () -> Unit) {
    val context = LocalContext.current
    val p = i.prompt
    LaunchedEffect(i) {
        val cal = Calendar.getInstance()
        val defaut = p.defaultValue ?: ""
        fun deuxChiffres(n: Int) = n.toString().padStart(2, '0')
        when (p.type) {
            PromptDelegate.DateTimePrompt.Type.TIME -> {
                Regex("^(\\d{2}):(\\d{2})").find(defaut)?.let {
                    cal.set(Calendar.HOUR_OF_DAY, it.groupValues[1].toInt()); cal.set(Calendar.MINUTE, it.groupValues[2].toInt())
                }
                val d = TimePickerDialog(context, { _, h, m ->
                    i.r.complete(p.confirm("${deuxChiffres(h)}:${deuxChiffres(m)}")); fini()
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true)
                d.setOnCancelListener { i.r.complete(p.dismiss()); fini() }
                d.show()
            }
            else -> {
                Regex("^(\\d{4})-(\\d{2})(?:-(\\d{2}))?").find(defaut)?.let {
                    cal.set(it.groupValues[1].toInt(), it.groupValues[2].toInt() - 1, it.groupValues[3].ifEmpty { "1" }.toInt())
                }
                val d = DatePickerDialog(context, { _, a, mo, j ->
                    val date = "$a-${deuxChiffres(mo + 1)}-${deuxChiffres(j)}"
                    val valeur = when (p.type) {
                        PromptDelegate.DateTimePrompt.Type.MONTH -> "$a-${deuxChiffres(mo + 1)}"
                        PromptDelegate.DateTimePrompt.Type.WEEK -> {
                            val c = Calendar.getInstance().apply { set(a, mo, j); minimalDaysInFirstWeek = 4; firstDayOfWeek = Calendar.MONDAY }
                            "${c.getWeekYear()}-W${deuxChiffres(c.get(Calendar.WEEK_OF_YEAR))}"
                        }
                        PromptDelegate.DateTimePrompt.Type.DATETIME_LOCAL -> {
                            val heure = Regex("T(\\d{2}:\\d{2})").find(defaut)?.groupValues?.get(1) ?: "12:00"
                            "${date}T$heure"
                        }
                        else -> date
                    }
                    i.r.complete(p.confirm(valeur)); fini()
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                d.setOnCancelListener { i.r.complete(p.dismiss()); fini() }
                d.show()
            }
        }
    }
}

/** Appui long sur un lien ou une image. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuLien(i: Invite.MenuLien, fini: () -> Unit) {
    val e = i.element
    val context = LocalContext.current
    val lien = e.linkUri
    val image = e.srcUri
    val prive = i.onglet?.prive ?: false
    ModalBottomSheet(onDismissRequest = fini) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text(
                lien ?: image ?: "", maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            if (lien != null) {
                LigneAction(Icons.Outlined.Tab, "Ouvrir dans un nouvel onglet", fleche = false) {
                    Navigateur.nouvelOnglet(lien, prive, activer = false, apres = i.onglet); Navigateur.annonce = "Ouvert dans un nouvel onglet"; fini()
                }
                LigneAction(Icons.AutoMirrored.Outlined.OpenInNew, "Ouvrir et afficher", fleche = false) {
                    Navigateur.nouvelOnglet(lien, prive, apres = i.onglet); fini()
                }
                if (!prive) LigneAction(Icons.Outlined.VisibilityOff, "Ouvrir dans un onglet privé", fleche = false) {
                    Navigateur.nouvelOnglet(lien, prive = true); fini()
                }
                LigneAction(Icons.Outlined.ContentCopy, "Copier le lien", fleche = false) { copier(context, lien); fini() }
                LigneAction(Icons.Outlined.Share, "Partager le lien", fleche = false) { partagerTexte(context, lien); fini() }
                LigneAction(Icons.Outlined.Download, "Télécharger le lien", fleche = false) {
                    TelechargementDirect.enregistrer(context, lien, i.onglet?.url, prive); fini()
                }
            }
            if (image != null) {
                LigneAction(Icons.Outlined.Image, "Ouvrir l'image dans un nouvel onglet", fleche = false) {
                    Navigateur.nouvelOnglet(image, prive, apres = i.onglet); fini()
                }
                LigneAction(Icons.Outlined.ContentCopy, "Copier l'adresse de l'image", fleche = false) { copier(context, image); fini() }
                LigneAction(Icons.Outlined.Download, "Enregistrer l'image", fleche = false) {
                    TelechargementDirect.enregistrer(context, image, i.onglet?.url, prive); fini()
                }
            }
        }
    }
}
