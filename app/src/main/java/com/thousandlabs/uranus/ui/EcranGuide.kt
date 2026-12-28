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
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Folder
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
        "Le bouclier à gauche de l'adresse indique combien de pisteurs ont été bloqués sur la page. Touchez-le pour voir l'état de la protection, couper la protection sur un site qui ne fonctionne pas, ou ouvrir uBlock Origin pour y couper le bloqueur de pubs. En mode Tor, il propose aussi « Nouvelle identité »."),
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
        "Tirez la page vers le bas, tout en haut, pour la recharger. Glissez sur la barre d'adresse vers la gauche ou la droite pour passer à l'onglet suivant ou précédent. Dans la liste des onglets, glissez une carte sur le côté pour la fermer, et appuyez longuement dessus pour la ranger dans un groupe. La barre se cache quand vous descendez et revient quand vous remontez. Chaque geste se désactive dans Réglages, Apparence et confort."),
    Rubrique(Icons.AutoMirrored.Outlined.ChromeReaderMode, "Mode lecture",
        "Menu, Mode lecture : l'article s'affiche seul, sans publicité ni menus, avec le temps de lecture et des boutons A- et A+ pour la taille du texte. Tout se fait sur le téléphone."),
    Rubrique(Icons.Outlined.DarkMode, "Mode sombre partout",
        "Réglages, Apparence et confort, Mode sombre sur tous les sites : Dark Reader assombrit aussi les sites qui n'ont pas de version sombre. Son panneau, dans le menu, permet de l'ajuster ou de l'arrêter sur un site."),
    Rubrique(Icons.Outlined.Folder, "Groupes et recherche d'onglets",
        "Appuyez longuement sur un onglet pour le ranger dans un groupe (Cours, Projets…). Les groupes apparaissent en haut de la liste des onglets, avec un champ pour retrouver un onglet par son titre ou son adresse."),
    Rubrique(Icons.Outlined.Apps, "Icône qui change avec l'heure",
        "Uranus a quatre icônes : Emblème ailé le matin, U et impact l'après-midi, Orbite le soir, Bouclier la nuit. Elle change toute seule en arrière-plan. Réglages, Icône de l'application : choisir les heures, ou garder une seule icône."),
    Rubrique(Icons.Outlined.Palette, "Thèmes",
        "Réglages, Thème : choisissez le mode (sombre, clair, ou comme le téléphone), puis une palette sombre et une palette claire parmi douze : Uranus, Abysses (noir pur pour les écrans AMOLED), Braise, Poséidon, Pluton, Or, Forêt, Uranus clair, Lagon, Papier, Aube et Lavande. En mode « Téléphone », Uranus passe tout seul de la palette claire à la sombre."),
    Rubrique(Icons.Outlined.ViewWeek, "Barre d'outils et page d'accueil",
        "En bas de l'écran, comme sur Brave : page précédente, accueil, nouvel onglet, liste des onglets et menu. Elle se désactive dans Réglages, Barre d'outils en bas. La page d'accueil affiche vos sites les plus visités, vos favoris et ce qu'Uranus vous a épargné : pisteurs et pubs bloqués, données économisées et temps gagné (estimations).")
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
        "Mode Tor intégré : toute la navigation passe par le réseau Tor, adresse IP masquée, avec « Nouvelle identité ».",
        "Mode lecture, mode sombre sur tous les sites (Dark Reader), groupes et recherche d'onglets.",
        "Gestes : tirer pour recharger, glisser sur la barre pour changer d'onglet, glisser une carte pour la fermer.",
        "Protection réglable site par site depuis le bouclier.",
        "Quatre icônes qui changent selon l'heure, et une identité visuelle propre à Uranus.",
        "Douze thèmes au choix, sombres et clairs, avec passage automatique selon le mode du téléphone.",
        "Barre d'outils en bas comme sur Brave, page d'accueil avec raccourcis et compteurs (pisteurs bloqués, données économisées, temps gagné), aperçu des pages dans la liste des onglets.",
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
