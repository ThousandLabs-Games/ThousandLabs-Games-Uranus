package com.thousandlabs.uranus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.securite.Biometrie
import com.thousandlabs.uranus.securite.Code
import kotlinx.coroutines.delay

/**
 * Clavier à code. Mode vérification ([definition] = false) ou création d'un nouveau code (saisi deux fois).
 */
@Composable
fun EcranVerrou(titre: String, definition: Boolean = false, onOk: () -> Unit, onAnnuler: (() -> Unit)? = null) {
    val context = LocalContext.current
    var saisie by remember { mutableStateOf("") }
    var premier by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var essais by remember { mutableIntStateOf(0) }
    var attente by remember { mutableIntStateOf(0) }
    val r = Navigateur.reglages

    fun empreinte() {
        val a = Biometrie.activite(context) ?: return
        if (!definition && Biometrie.disponible(context)) {
            Biometrie.demander(a, "Uranus", titre, onSucces = onOk)
        }
    }
    LaunchedEffect(Unit) { empreinte() }
    LaunchedEffect(attente) { if (attente > 0) { delay(1000); attente-- } }

    fun valider(code: String) {
        if (definition) {
            if (premier == null) { premier = code; saisie = ""; message = "Saisissez à nouveau le code" }
            else if (premier == code) { Code.definir(r, code); onOk() }
            else { premier = null; saisie = ""; message = "Les deux codes sont différents. Recommencez." }
        } else {
            if (Code.verifier(r, code)) onOk()
            else {
                essais++
                saisie = ""
                if (essais >= 5) { attente = 30 * (essais - 4); message = "Trop d'essais." }
                else message = "Code incorrect"
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
            LogoUranus(64)
            Spacer(Modifier.height(16.dp))
            Text(if (definition && premier == null) "Choisissez un code (4 à 8 chiffres)" else titre, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                if (attente > 0) "Nouvel essai dans $attente s" else message ?: " ",
                color = if (message != null && message!!.contains("incorrect")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(maxOf(4, saisie.length)) { i ->
                    Box(Modifier.size(14.dp).background(if (i < saisie.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, CircleShape))
                }
            }
            Spacer(Modifier.height(32.dp))
            val touches = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "E", "0", "<")
            touches.chunked(3).forEach { ligne ->
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                    ligne.forEach { t ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(72.dp)
                                .background(if (t == "E" || t == "<") Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                .clickable(enabled = attente == 0) {
                                    when (t) {
                                        "<" -> saisie = saisie.dropLast(1)
                                        "E" -> if (saisie.length >= 4) valider(saisie) else empreinte()
                                        else -> if (saisie.length < 8) saisie += t
                                    }
                                }
                        ) {
                            when (t) {
                                "<" -> Icon(Icons.AutoMirrored.Outlined.Backspace, "Effacer")
                                "E" -> if (saisie.length >= 4) Text("OK", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                       else if (!definition && Biometrie.disponible(context)) Icon(Icons.Outlined.Fingerprint, "Empreinte", tint = MaterialTheme.colorScheme.primary)
                                       else Spacer(Modifier.size(1.dp))
                                else -> Text(t, style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }
            }
            if (onAnnuler != null) {
                Spacer(Modifier.height(12.dp))
                Text("Annuler", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onAnnuler() }.padding(12.dp))
            }
        }
    }
}
