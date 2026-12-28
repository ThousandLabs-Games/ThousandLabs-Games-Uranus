# Carte du code d'Uranus

Navigateur principal. Android : GeckoView (moteur Firefox) + Jetpack Compose. PC : Firefox ESR durci et rebaptisé.

## Où est quoi

| Sujet | Fichier | Repère |
|---|---|---|
| Version de l'appli | `app/build.gradle.kts` | `val versionNom` |
| Version du moteur Gecko | `app/build.gradle.kts` | `val versionGecko` (branche release, ex. `162.+`) |
| Démarrage du moteur, protection, DNS, préférences Gecko | `moteur/Moteur.kt` | `runtime(`, `protection(`, `ecrirePreferences` |
| Onglets, délégués Gecko (navigation, téléchargements, autorisations, médias, traduction) | `moteur/Navigateur.kt` | `brancher(`, `class Onglet` |
| Fenêtres des pages (alertes, listes, dates, fichiers) | `moteur/Invites.kt`, `ui/Dialogues.kt` | `sealed class Invite`, `fun Dialogues` |
| Extensions (uBlock Origin d'office, installation depuis AMO, panneaux) | `moteur/Extensions.kt` | `installerUblock`, `onInstallPromptRequest` |
| Téléchargements | `moteur/Telechargements.kt`, `ui/TelechargementDirect.kt` | `demarrer(` |
| Lecture en arrière-plan | `moteur/LectureService.kt` | `mettreAJour` |
| Réglages (clés de stockage) | `donnees/Reglages.kt` | `uranus_reglages` |
| Favoris, historique, import/export HTML | `donnees/Base.kt` | `importerFavorisHtml` |
| Écran principal, barre d'adresse, saisie, recherche dans la page | `ui/EcranNavigateur.kt` | `BarreNavigation`, `Saisie` |
| Accueil, menu, bouclier, panneau d'extension, logo | `ui/Panneaux.kt` | `Accueil`, `MenuPrincipal`, `PanneauBouclier` |
| Navigation entre écrans, annonces | `ui/Racine.kt` | `enum class Ecran` |
| Thème, couleurs, composants communs, lien du dépôt | `ui/Composants.kt` | `ThemeUranus`, `URL_DEPOT` |
| Verrou (code + empreinte) | `ui/EcranVerrou.kt`, `securite/Code.kt` | `EcranVerrou` |
| Guide intégré et nouveautés | `ui/EcranGuide.kt` | `rubriques`, `nouveautes` |
| Mises à jour Android | `maj/MisesAJour.kt`, `ui/EcranMisesAJour.kt` | `URL_DERNIERE` |
| Intents (liens, partage, raccourcis), captures bloquées, plein écran | `MainActivity.kt` | `traiterIntent` |
| PC : politiques, préférences, installateurs | `desktop/commun/policies.json`, `desktop/commun/uranus.cfg`, `desktop/windows/uranus.nsi`, `desktop/linux/` | |
| Icônes | `app/src/main/res/drawable/ic_launcher_*.xml`, `desktop/commun/uranus.svg` | |

## À mettre à jour à chaque changement visible

- `NOUVEAUTES.md` (devient la note de version) et `nouveautes` dans `ui/EcranGuide.kt`.
- `rubriques` du guide dans `ui/EcranGuide.kt`, et `README.md`.
- `val versionNom` : une nouvelle version n'est publiée que si ce numéro change.

## Pièges connus

- Les classes de l'interface Java de GeckoView changent d'une version à l'autre : avant de changer `versionGecko`, vérifier `mobile/android/geckoview/api.txt` de la branche `release` de mozilla-firefox/firefox.
- Les délégués GeckoView se branchent avec `setXxxDelegate(...)` (pas de propriété Kotlin pour certains).
- Une fenêtre d'extension (`ouvrirPopup`) doit recevoir une session déjà ouverte (`open(runtime)`).
- Le moteur ne doit être créé qu'une fois et seulement dans le processus principal (pas dans `UranusApp`).
- Les préférences Gecko passent par le fichier YAML `uranus-gecko.yaml` écrit avant le démarrage : un changement s'applique au prochain lancement.
- Ne jamais renommer une clé de `Reglages.kt` ni le nom de la base `uranus.db`.
- APK limité à arm64-v8a (taille divisée par deux).

## Compilation et publication

- Branche `test/...` : compile Android et PC sans publier.
- Branche `main` : compile puis publie une version GitHub (APK, installateur Windows, archive Linux) si `versionNom` a changé.
- Signature Android : clé propre à Uranus (PKCS12, alias `uranus`) dans les secrets du dépôt `URANUS_KEYSTORE` (fichier en base64) et `URANUS_CLE` (mot de passe). Ne jamais changer cette clé : les mises à jour seraient refusées par les téléphones.
