#!/bin/bash
# Essai automatique d'Uranus sur l'émulateur (appelé par essai.yml).
set -u
mkdir -p essai
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)
PKG=com.thousandlabs.uranus
capture() { timeout 20 adb exec-out screencap -p > "essai/$1.png"; echo "Capture : $1"; }
vivant() { if adb shell pidof $PKG > /dev/null; then echo "Uranus fonctionne"; else echo "PLANTAGE : Uranus ne fonctionne plus ($1)"; ECHEC=1; fi; }
ECHEC=0
adb install -r -g "$APK" || exit 1
adb logcat -c
adb shell am start -n $PKG/.MainActivity
sleep 70
capture 1-accueil
timeout 25 adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && echo "Accueil : $(adb shell cat /sdcard/ui.xml | grep -oE 'text=\"[^\"]+\"' | head -15 | tr '\n' ' ')"
vivant accueil
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://duckduckgo.com/?q=planete+uranus" $PKG
sleep 25
capture 2-recherche
vivant recherche
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://d3ward.github.io/toolz/adblock" $PKG
sleep 45
capture 3-test-bloqueur
vivant bloqueur
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://www.youtube.com/" $PKG
sleep 30
capture 4-youtube
vivant youtube
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://check.torproject.org/" $PKG
sleep 25
capture 5-pistage
vivant pistage
adb logcat -d > essai/logcat.txt
echo "----- Erreurs relevées -----"
grep -E "FATAL EXCEPTION|AndroidRuntime: |Process: $PKG" essai/logcat.txt | head -30
echo "----- Journal d'Uranus -----"
grep -E "UranusEssai|addons.xpi|GeckoConsole.*(ERROR|WARN)|TorService" essai/logcat.txt | cut -c1-300 | head -60
echo "----- Texte à l'écran -----"
timeout 25 adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && adb shell cat /sdcard/ui.xml | grep -oE 'text="[^"]+"' | head -40
exit $ECHEC
