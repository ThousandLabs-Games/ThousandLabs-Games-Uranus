package com.thousandlabs.uranus.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thousandlabs.uranus.BuildConfig

private class Rubrique(val icone: ImageVector, val titre: String, val texte: String)

private val rubriques = listOf(
    Rubrique(Icons.Outlined.Search, "Rechercher et naviguer",
        "Touchez la barre d'adresse pour rechercher avec DuckDuckGo ou saisir une adresse. Les suggestions viennent de vos favoris, de votre historique et du moteur de recherche. La flèche à droite d'une suggestion la complète sans lancer la recherche. Le moteur se change dans Réglages, Recherche."),
    Rubrique(Icons.Outlined.Shield, "Le bouclier",
        "Le bouclier à gauche de l'adresse indique combien de pisteurs ont été bloqués sur la page. Touchez-le pour voir l'état de la protection et ouvrir uBlock Origin, par exemple pour désactiver le blocage sur un site qui ne fonctionne pas."),
    Rubrique(Icons.Outlined.Lock, "Quatre couches de protection",
        "1. uBlock Origin bloque les publicités et les scripts indésirables. 2. La protection stricte du moteur Gecko bloque les pisteurs, les boutons des réseaux sociaux et les mineurs, et isole les cookies de chaque site. 3. Le DNS chiffré empêche votre opérateur de voir les sites visités. 4. La résistance à l'empreinte numérique empêche les sites de vous reconnaître. Uranus n'envoie aucune statistique, à personne."),
    Rubrique(Icons.Outlined.Tab, "Onglets",
        "Le carré avec un chiffre ouvre la liste des onglets. Touchez une carte pour y aller, la croix pour la fermer. Les onglets sont rouverts au démarrage (réglable). Appui long sur un lien : ouvrir dans un nouvel onglet, en privé, copier, partager ou télécharger."),
    Rubrique(Icons.Outlined.VisibilityOff, "Onglets privés",
        "Reconnaissables à leur couleur violette. À la fermeture, ils ne laissent ni historique, ni cookies, ni cache. Les captures d'écran y sont bloquées et ils peuvent être protégés par votre code ou votre empreinte (Réglages, Confidentialité)."),
    Rubrique(Icons.Outlined.Extension, "Extensions",
        "Uranus accepte les extensions Firefox : menu, Extensions, Ajouter des extensions. Choisissez une extension sur le site officiel de Mozilla puis « Ajouter à Firefox » : Uranus vous montre ce qu'elle pourra faire avant de l'installer. Le panneau d'une extension s'ouvre depuis le menu principal."),
    Rubrique(Icons.Outlined.Translate, "Traduction",
        "Menu, Traduire en français : la traduction est faite sur le téléphone par le moteur de traduction de Firefox. La page n'est envoyée à aucun service. Le premier usage télécharge le modèle de la langue."),
    Rubrique(Icons.Outlined.MusicNote, "Lecture en arrière-plan",
        "Une vidéo ou une musique continue quand vous quittez Uranus ou éteignez l'écran. Une notification permet de mettre en pause ou d'arrêter. Réglable dans Apparence et confort."),
    Rubrique(Icons.Outlined.Download, "Téléchargements et PDF",
        "Les fichiers sont enregistrés dans Téléchargements/Uranus. Menu, Enregistrer en PDF : la page entière devient un PDF dans le même dossier."),
    Rubrique(Icons.Outlined.Bookmarks, "Favoris venus de Brave",
        "Dans Brave : Favoris, menu, Exporter les favoris. Dans Uranus : Favoris, menu en haut à droite, Importer, puis choisissez le fichier exporté. Les dossiers sont conservés."),
    Rubrique(Icons.Outlined.Hub, "Mode Tor",
        "Réglages, Protection, Mode Tor : après redémarrage, tous les onglets passent par le réseau Tor. Les sites ne voient plus votre adresse IP ni votre pays, et votre opérateur ne voit plus quels sites vous visitez. La navigation est plus lente et certains sites demandent des vérifications. Pour un anonymat maximal face à des adversaires puissants, le Tor Browser officiel reste la référence."),
    Rubrique(Icons.Outlined.Dns, "DNS chiffré",
        "Par défaut, Mullvad avec blocage des pubs : sans compte et sans journal. Vous pouvez choisir Quad9, AdGuard, Cloudflare, ou le DNS privé de votre téléphone (Réglages, Protection, DNS chiffré)."),
    Rubrique(Icons.Outlined.TouchApp, "Gestes utiles",
        "La barre se cache quand vous descendez dans une page et revient quand vous remontez. Le bouton retour du téléphone revient à la page précédente, puis à l'accueil. Version ordinateur, recherche dans la page et partage sont dans le menu.")
)

@Composable
fun EcranGuide(onRetour: () -> Unit) {
    EcranSecondaire("Guide", onRetour) { marges ->
        Column(Modifier.padding(marges).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            rubriques.forEach { r ->
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Icon(r.icone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(r.titre, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.size(4.dp))
                        Text(r.texte, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Notes de version affichées dans l'application (mêmes que NOUVEAUTES.md). */
private val nouveautes = listOf(
    "1.0.0" to listOf(
        "Première version d'Uranus, navigateur principal de Thousand Labs Games.",
        "Moteur Gecko de Firefox, mis à jour avec les correctifs de sécurité de Firefox.",
        "uBlock Origin installé d'office, protection stricte contre le pistage, résistance à l'empreinte numérique, Global Privacy Control.",
        "DNS chiffré intégré (Mullvad avec blocage des pubs par défaut) et mode HTTPS uniquement.",
        "Mode Tor intégré : toute la navigation passe par le réseau Tor, adresse IP masquée.",
        "Extensions Firefox depuis le catalogue officiel, avec confirmation des autorisations.",
        "Onglets privés violets, verrouillables par code ou empreinte, sans captures d'écran.",
        "Traduction des pages sur le téléphone, lecture en arrière-plan, enregistrement en PDF, version ordinateur, recherche dans la page.",
        "Favoris avec dossiers, import et export au format de Brave, Chrome et Firefox ; historique avec recherche.",
        "Refus automatique des bannières de cookies, effacement des données à la sortie, aucune télémétrie.",
        "Mises à jour vérifiées depuis le dépôt officiel."
    )
)

@Composable
fun EcranNouveautes(onRetour: () -> Unit) {
    EcranSecondaire("Nouveautés", onRetour) { marges ->
        Column(Modifier.padding(marges).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            nouveautes.forEach { (version, points) ->
                Text("Version $version" + if (version == BuildConfig.VERSION_NAME) " (installée)" else "",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.size(8.dp))
                points.forEach { p ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(p, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.size(20.dp))
            }
        }
    }
}
