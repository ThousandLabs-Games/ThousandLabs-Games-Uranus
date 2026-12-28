; Uranus pour Windows - installateur sans droits administrateur
; Les variables VERSION et SOURCE sont fournies par la compilation (makensis -D).
Unicode true
SetCompressor /SOLID lzma
RequestExecutionLevel user

!include "MUI2.nsh"

Name "Uranus"
OutFile "Uranus-Setup-${VERSION}.exe"
InstallDir "$LOCALAPPDATA\Programs\Uranus"
BrandingText "Thousand Labs Games"

!define MUI_ICON "uranus.ico"
!define MUI_UNICON "uranus.ico"
!define MUI_FINISHPAGE_RUN
!define MUI_FINISHPAGE_RUN_FUNCTION LancerUranus
!define MUI_FINISHPAGE_RUN_TEXT "Lancer Uranus"

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "French"

Function LancerUranus
  Exec `"$INSTDIR\firefox.exe" --profile "$APPDATA\Uranus\Profil"`
FunctionEnd

Section "Uranus"
  ; Cache de démarrage de l'ancienne version (sinon l'ancien nom peut rester affiché).
  RMDir /r "$APPDATA\Uranus\Profil\startupCache"
  RMDir /r "$LOCALAPPDATA\Uranus\Profil\startupCache"
  SetOutPath "$INSTDIR"
  File /r "${SOURCE}\*.*"
  File "uranus.ico"
  CreateDirectory "$APPDATA\Uranus\Profil\chrome"
  SetOutPath "$APPDATA\Uranus\Profil\chrome"
  File "userChrome.css"
  File "userContent.css"
  SetOutPath "$INSTDIR"
  CreateShortCut "$SMPROGRAMS\Uranus.lnk" "$INSTDIR\firefox.exe" '--profile "$APPDATA\Uranus\Profil"' "$INSTDIR\uranus.ico" 0
  CreateShortCut "$SMPROGRAMS\Uranus (onglet privé).lnk" "$INSTDIR\firefox.exe" '--profile "$APPDATA\Uranus\Profil" --private-window' "$INSTDIR\uranus.ico" 0
  CreateShortCut "$DESKTOP\Uranus.lnk" "$INSTDIR\firefox.exe" '--profile "$APPDATA\Uranus\Profil"' "$INSTDIR\uranus.ico" 0
  WriteUninstaller "$INSTDIR\Desinstaller-Uranus.exe"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "DisplayName" "Uranus"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "DisplayVersion" "${VERSION}"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "Publisher" "Thousand Labs Games"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "DisplayIcon" "$INSTDIR\uranus.ico"
  WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "UninstallString" '"$INSTDIR\Desinstaller-Uranus.exe"'
  WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "NoModify" 1
  WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus" "NoRepair" 1
SectionEnd

Section "Uninstall"
  Delete "$SMPROGRAMS\Uranus.lnk"
  Delete "$SMPROGRAMS\Uranus (onglet privé).lnk"
  Delete "$DESKTOP\Uranus.lnk"
  RMDir /r "$INSTDIR"
  DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\Uranus"
  ; Le profil (favoris, mots de passe) est conservé dans %APPDATA%\Uranus : à supprimer à la main si souhaité.
SectionEnd
