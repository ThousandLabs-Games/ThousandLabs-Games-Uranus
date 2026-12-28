package com.thousandlabs.uranus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.BuildConfig
import com.thousandlabs.uranus.maj.MisesAJour
import com.thousandlabs.uranus.moteur.Extensions
import com.thousandlabs.uranus.moteur.Invite
import com.thousandlabs.uranus.moteur.Navigateur
import com.thousandlabs.uranus.moteur.Telechargements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Ecran { NAVIGATEUR, ONGLETS, FAVORIS, HISTORIQUE, TELECHARGEMENTS, EXTENSIONS, REGLAGES, PROTECTION, GUIDE, NOUVEAUTES, MISES_A_JOUR, ICONE, THEMES, QUITTER }

@Composable
fun Racine(verrouille: Boolean, onDeverrouille: () -> Unit, onQuitter: () -> Unit, onFichier: (Invite.Fichier) -> Unit) {
    val r = Navigateur.reglages
    var ecran by remember { mutableStateOf(Ecran.NAVIGATEUR) }
    var definirCode by remember { mutableStateOf(false) }
    var verrouPrive by remember { mutableStateOf<(() -> Unit)?>(null) }
    val annonces = remember { SnackbarHostState() }

    ThemeUranus(r.theme) {
        if (verrouille) {
            EcranVerrou("Uranus est verrouillé", onOk = onDeverrouille)
            return@ThemeUranus
        }

        LaunchedEffect(Navigateur.demandeAffichage) { if (Navigateur.demandeAffichage > 0) ecran = Ecran.NAVIGATEUR }
        fun aller(e: Ecran) { if (e == Ecran.QUITTER) onQuitter() else ecran = e }
        fun ouvrir(url: String) {
            val o = Navigateur.courant
            if (o != null && o.accueil && !o.prive) Navigateur.charger(o, url)
            else Navigateur.nouvelOnglet(url, prive = false)
            ecran = Ecran.NAVIGATEUR
        }
        val retour = { ecran = if (ecran == Ecran.PROTECTION || ecran == Ecran.GUIDE || ecran == Ecran.NOUVEAUTES || ecran == Ecran.MISES_A_JOUR || ecran == Ecran.ICONE || ecran == Ecran.THEMES) Ecran.REGLAGES else Ecran.NAVIGATEUR }
        if (ecran != Ecran.NAVIGATEUR) BackHandler { retour() }

        Box(Modifier.fillMaxSize()) {
            when (ecran) {
                Ecran.NAVIGATEUR, Ecran.QUITTER -> EcranNavigateur(::aller)
                Ecran.ONGLETS -> EcranOnglets(onRetour = { ecran = Ecran.NAVIGATEUR }, onVerrouPrive = { suite -> verrouPrive = suite })
                Ecran.FAVORIS -> EcranFavoris(retour, ::ouvrir)
                Ecran.HISTORIQUE -> EcranHistorique(retour, ::ouvrir)
                Ecran.TELECHARGEMENTS -> EcranTelechargements(retour)
                Ecran.EXTENSIONS -> EcranExtensions(retour, ::ouvrir)
                Ecran.REGLAGES -> EcranReglages(retour, ::aller, ::ouvrir, onCode = { definirCode = true })
                Ecran.PROTECTION -> EcranProtection(retour, onUblock = {
                    Extensions.liste.firstOrNull { it.id == Extensions.ID_UBLOCK }?.metaData?.optionsPageUrl?.let { ouvrir(it) }
                        ?: run { Navigateur.annonce = "uBlock Origin n'est pas encore installé." }
                })
                Ecran.GUIDE -> EcranGuide(retour)
                Ecran.NOUVEAUTES -> EcranNouveautes(retour)
                Ecran.MISES_A_JOUR -> EcranMisesAJour(retour)
                Ecran.ICONE -> EcranIcone(retour)
                Ecran.THEMES -> EcranThemes(retour)
            }
            SnackbarHost(annonces, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 72.dp))
        }

        Dialogues(onFichier)
        DemandeInstallation()

        if (definirCode) {
            EcranVerrou("Confirmez le code", definition = true, onOk = {
                definirCode = false; Navigateur.annonce = "Code enregistré"
            }, onAnnuler = { definirCode = false })
        }
        if (Navigateur.privesVerrouilles && Navigateur.courant?.prive == true && verrouPrive == null) {
            EcranVerrou("Onglets privés", onOk = { Navigateur.privesVerrouilles = false }, onAnnuler = {
                Navigateur.privesVerrouilles = false
                Navigateur.onglets.lastOrNull { !it.prive }?.let { Navigateur.selectionner(it) } ?: Navigateur.nouvelOnglet(null, prive = false)
            })
        }
        verrouPrive?.let { suite ->
            EcranVerrou("Onglets privés", onOk = { verrouPrive = null; suite() }, onAnnuler = { verrouPrive = null })
        }
    }

    // Messages courts (favori ajouté, téléchargement terminé…)
    LaunchedEffect(Navigateur.annonce) {
        Navigateur.annonce?.let { annonces.currentSnackbarHostState(it); Navigateur.annonce = null }
    }
    LaunchedEffect(Extensions.message.value) {
        Extensions.message.value?.let { annonces.currentSnackbarHostState(it); Extensions.message.value = null }
    }
    LaunchedEffect(Telechargements.annonce.value) {
        Telechargements.annonce.value?.let { annonces.currentSnackbarHostState(it); Telechargements.annonce.value = null }
    }

    // Vérification quotidienne des mises à jour
    LaunchedEffect(Unit) {
        val jour = 24L * 3600 * 1000
        // En mode Tor, aucune connexion directe : la vérification automatique attend un retour au mode normal.
        if (r.verifierMisesAJour && !r.modeTor && System.currentTimeMillis() - r.derniereVerificationMaj > jour) {
            r.derniereVerificationMaj = System.currentTimeMillis()
            val v = withContext(Dispatchers.IO) { runCatching { MisesAJour.derniereVersion() }.getOrNull() }
            if (v != null && MisesAJour.plusRecente(v.version, BuildConfig.VERSION_NAME)) {
                Navigateur.annonce = "Uranus ${v.version} est disponible : Réglages, Mises à jour."
            }
        }
        if (r.versionVue != BuildConfig.VERSION_NAME) {
            if (r.versionVue.isNotEmpty()) Navigateur.annonce = "Uranus a été mis à jour en ${BuildConfig.VERSION_NAME}. Nouveautés dans les réglages."
            r.versionVue = BuildConfig.VERSION_NAME
        }
    }
}

private suspend fun SnackbarHostState.currentSnackbarHostState(texte: String) {
    currentSnackbarData?.dismiss()
    showSnackbar(texte)
}
