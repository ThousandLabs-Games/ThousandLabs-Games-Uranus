# Uranus

Navigateur privé et sécurisé de **Thousand Labs Games**, pour Android et pour PC (Windows, Linux).

- Moteur **Gecko** (celui de Firefox) : le plus respectueux de la vie privée, compatible avec les extensions Firefox.
- **uBlock Origin** intégré, protection stricte contre le pistage, résistance à l'empreinte numérique.
- **DNS chiffré** et **HTTPS uniquement** par défaut.
- **DuckDuckGo** comme moteur de recherche par défaut.
- Interface inspirée de Brave (barre d'outils en bas, page d'accueil avec compteurs) et **douze thèmes** sombres et clairs.
- Aucune publicité, aucune télémétrie, aucun serveur Thousand Labs : tout reste sur l'appareil.

## Télécharger

Dernière version : [Releases](https://github.com/ThousandLabs-Games/ThousandLabs-Games-Uranus/releases/latest)

| Appareil | Fichier |
|---|---|
| Android 10+ (64 bits) | `Uranus-x.y.z.apk` |
| Windows 10 / 11 | `Uranus-Setup-x.y.z.exe` |
| Linux 64 bits | `Uranus-x.y.z-linux-x86_64.tar.xz` puis `./installer.sh` |

Sur Android, Uranus se met à jour depuis ses réglages (signature vérifiée). Sur PC, le moteur se met à jour tout seul avec les correctifs de sécurité de Firefox ESR.

## Synchronisation PC et téléphone

La version PC accepte un compte Mozilla (gratuit, chiffré de bout en bout) pour synchroniser favoris, mots de passe et onglets entre ordinateurs. Entre le téléphone et le PC, les favoris passent par l'export et l'import (format standard des navigateurs).

## Structure

- `app/` : application Android (Kotlin, Jetpack Compose, GeckoView).
- `desktop/` : configuration et installateurs pour PC (Firefox ESR durci, politiques, installateur Windows, archive Linux).
- `CARTE.md` : où se trouve quoi dans le code.

Site : [thousandlabs-games.github.io](https://thousandlabs-games.github.io)
