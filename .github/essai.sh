#!/bin/bash
# Essai automatique d'Uranus sur l'émulateur (appelé par essai.yml).
set -u
mkdir -p essai
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)
PKG=com.thousandlabs.uranus
capture() { adb exec-out screencap -p > "essai/$1.png"; echo "Capture : $1"; }
vivant() { if adb shell pidof $PKG > /dev/null; then echo "Uranus fonctionne"; else echo "PLANTAGE : Uranus ne fonctionne plus ($1)"; ECHEC=1; fi; }
ECHEC=0
adb install -r -g "$APK" || exit 1
adb logcat -c
adb shell am start -n $PKG/.MainActivity
sleep 40
capture 1-accueil
vivant accueil
adb shell am start -a android.intent.action.VIEW -d "https://duckduckgo.com/?q=planete+uranus" $PKG
sleep 25
capture 2-recherche
vivant recherche
adb shell am start -a android.intent.action.VIEW -d "https://d3ward.github.io/toolz/adblock" $PKG
sleep 45
capture 3-test-bloqueur
vivant bloqueur
adb shell am start -a android.intent.action.VIEW -d "https://www.youtube.com/" $PKG
sleep 30
capture 4-youtube
vivant youtube
adb shell am start -a android.intent.action.VIEW -d "https://coveryourtracks.eff.org/" $PKG
sleep 25
capture 5-pistage
vivant pistage
adb logcat -d > essai/logcat.txt
echo "----- Erreurs relevées -----"
grep -E "FATAL EXCEPTION|AndroidRuntime: |Process: $PKG|Caused by|uBlock|ublock|WebExtension|GeckoRuntime.*rror" essai/logcat.txt | head -60
exit $ECHEC
