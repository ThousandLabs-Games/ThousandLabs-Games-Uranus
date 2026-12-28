#!/bin/sh
# Installe Uranus pour l'utilisateur courant (sans droits administrateur).
set -e
ICI="$(dirname "$(readlink -f "$0")")"
DEST="$HOME/.local/opt/uranus"
mkdir -p "$DEST" "$HOME/.local/bin" "$HOME/.local/share/applications" "$HOME/.local/share/icons/hicolor/scalable/apps"
cp -r "$ICI"/. "$DEST"/
chmod +x "$DEST/uranus"
ln -sf "$DEST/uranus" "$HOME/.local/bin/uranus"
cp "$DEST/uranus.svg" "$HOME/.local/share/icons/hicolor/scalable/apps/uranus.svg"
cat > "$HOME/.local/share/applications/uranus.desktop" <<FIN
[Desktop Entry]
Name=Uranus
GenericName=Navigateur web
Comment=Navigateur privé et sécurisé de Thousand Labs Games
Exec=$DEST/uranus %u
Icon=uranus
Terminal=false
Type=Application
Categories=Network;WebBrowser;
MimeType=text/html;x-scheme-handler/http;x-scheme-handler/https;
StartupWMClass=Uranus
Actions=prive;

[Desktop Action prive]
Name=Nouvel onglet privé
Exec=$DEST/uranus --private-window
FIN
update-desktop-database "$HOME/.local/share/applications" 2>/dev/null || true
echo "Uranus est installé. Lancez-le depuis le menu des applications ou avec la commande : uranus"
