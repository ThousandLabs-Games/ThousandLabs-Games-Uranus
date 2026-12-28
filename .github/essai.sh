#!/bin/bash
# Essai automatique d'Uranus sur l'émulateur (appelé par essai.yml).
set -u
mkdir -p essai
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)
PKG=com.thousandlabs.uranus
capture() { timeout 20 adb exec-out screencap -p > "essai/$1.png"; echo "Capture : $1"; }
# Touche l'élément dont le texte ou la description correspond (expression régulière).
toucher() {
  timeout 25 adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || { echo "Écran illisible ($1)"; return 0; }
  local b; b=$(adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -E "(text|content-desc)=\"$1\"" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+')
  if [ -z "$b" ]; then echo "Introuvable : $1"; return 0; fi
  set -- $b; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 4
}
# Recopie une capture réduite dans le journal (les pièces jointes ne sont pas lisibles partout).
journal_image() {
  local f="essai/$1.png" o="essai/$1.jpg"
  if command -v convert > /dev/null; then convert "$f" -resize 540x -quality 70 "$o"; elif command -v ffmpeg > /dev/null; then ffmpeg -loglevel error -y -i "$f" -vf scale=540:-1 -q:v 5 "$o"; else o="$f"; fi
  echo "IMAGE-DEBUT $1"; base64 -w 6000 "$o"; echo "IMAGE-FIN $1"
}
vue() { capture "$1"; journal_image "$1"; }
# Comme toucher, en faisant défiler l'écran jusqu'à trouver l'élément.
toucher_defiler() {
  for i in 1 2 3 4 5; do
    timeout 25 adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
    if adb shell cat /sdcard/ui.xml | tr '>' '\n' | grep -qE "(text|content-desc)=\"$1\""; then toucher "$1"; return 0; fi
    adb shell input swipe 540 1500 540 800 600; sleep 2
    echo "Défilement $i : $(adb shell dumpsys window | grep -m1 mCurrentFocus | tr -s ' ')"
  done
  echo "Introuvable après défilement : $1"
}
vivant() { if adb shell pidof $PKG > /dev/null; then echo "Uranus fonctionne"; else echo "PLANTAGE : Uranus ne fonctionne plus ($1)"; ECHEC=1; fi; }
ECHEC=0
adb shell wm size 1080x2400; adb shell wm density 440
adb install -r -g "$APK" || exit 1
adb logcat -c
adb shell am start -n $PKG/.MainActivity
sleep 70
capture 1-accueil
timeout 25 adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 && echo "Accueil : $(adb shell cat /sdcard/ui.xml | grep -oE 'text=\"[^\"]+\"' | head -15 | tr '\n' ' ')"
vivant accueil
journal_image 1-accueil
toucher "Menu"; vue 6-menu; adb shell input keyevent 4; sleep 3
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://duckduckgo.com/?q=planete+uranus" $PKG
sleep 25
capture 2-recherche
journal_image 2-recherche
toucher "Protection"; vue 7-bouclier; adb shell input keyevent 4; sleep 3
toucher "[0-9]+"; vue 8-onglets; adb shell input keyevent 4; sleep 3
toucher "Menu"; vue 12-menu-page; toucher "Réglages"; vue 9-reglages
toucher_defiler "Thème"; vue 13-themes
toucher "Braise"; sleep 2; vue 14-theme-braise
toucher_defiler "Lagon"; sleep 2; vue 15-theme-lagon
adb shell input swipe 540 700 540 2000 300; sleep 1; adb shell input swipe 540 700 540 2000 300; sleep 1
toucher "Uranus"; sleep 2
adb shell input keyevent 4; sleep 3
toucher_defiler "Icône de l.application"; vue 11-icones
adb shell input keyevent 4; sleep 2; adb shell input keyevent 4; sleep 3
toucher "Accueil"; sleep 3; vue 16-accueil-apres
vivant recherche
timeout 30 adb shell am start -a android.intent.action.VIEW -d "https://d3ward.github.io/toolz/adblock" $PKG
sleep 45
capture 3-test-bloqueur
journal_image 3-test-bloqueur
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
