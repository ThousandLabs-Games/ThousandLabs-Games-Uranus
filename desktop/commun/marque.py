#!/usr/bin/env python3
"""Remplace le nom et les icônes de Firefox par ceux d'Uranus dans un Firefox ESR décompressé.

Usage : marque.py DOSSIER_FIREFOX ICONE.svg
Agit sur les archives internes (omni.ja) : fichiers de marque (brand.ftl, brand.properties),
logos et icônes du dossier « branding » ; puis sur les icônes de fenêtre posées sur le disque.
"""
import os
import re
import struct
import subprocess
import sys
import tempfile
import zipfile

DOSSIER, SVG = sys.argv[1], sys.argv[2]
SVG_TEXTE = open(SVG, encoding="utf-8").read()
MOT = (
    '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 180 44" width="180" height="44">'
    '<text x="0" y="34" font-family="Segoe UI, Ubuntu, Cantarell, sans-serif" font-size="38" '
    'font-weight="600" letter-spacing="1" fill="context-fill">Uranus</text></svg>'
)
_cache = {}


def png(l, h):
    """Icône d'Uranus en PNG à la taille demandée (centrée si le format n'est pas carré)."""
    if (l, h) not in _cache:
        c = min(l, h)
        with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as f:
            sortie = f.name
        subprocess.run(["rsvg-convert", "-w", str(c), "-h", str(c), "-o", sortie, SVG], check=True)
        if (l, h) != (c, c):
            subprocess.run(["convert", sortie, "-background", "none", "-gravity", "center", "-extent", f"{l}x{h}", sortie], check=True)
        _cache[(l, h)] = open(sortie, "rb").read()
        os.remove(sortie)
    return _cache[(l, h)]


def taille_png(donnees):
    if donnees[:8] != b"\x89PNG\r\n\x1a\n":
        return None
    return struct.unpack(">II", donnees[16:24])


def marque_ftl(t):
    lignes = []
    for ligne in t.splitlines(keepends=True):
        m = re.match(r"(\s*-(brand-[\w-]+|trademark-info)\s*=\s*)(.*)", ligne)
        if m and m.group(2) == "trademark-info":
            ligne = m.group(1) + "Uranus, par Thousand Labs, repose sur Firefox ESR de Mozilla.\n"
        elif m:
            ligne = m.group(1) + m.group(3).replace("Mozilla Firefox", "Uranus").replace("Firefox", "Uranus") + "\n"
        lignes.append(ligne)
    return "".join(lignes)


def marque_properties(t):
    sortie = []
    for ligne in t.splitlines(keepends=True):
        if ligne.lstrip().startswith("#") or "=" not in ligne:
            sortie.append(ligne)
            continue
        cle, valeur = ligne.split("=", 1)
        if cle.strip() == "trademarkInfo":
            valeur = " \n"
        else:
            valeur = valeur.replace("Mozilla Firefox", "Uranus").replace("Firefox", "Uranus")
        sortie.append(cle + "=" + valeur)
    return "".join(sortie)


def traiter(nom, donnees):
    """Renvoie le contenu modifié, ou None si le fichier ne change pas."""
    bas = nom.lower()
    if bas.endswith("branding/brand.ftl"):
        return marque_ftl(donnees.decode("utf-8")).encode("utf-8")
    if bas.endswith("branding/brand.properties"):
        return marque_properties(donnees.decode("utf-8")).encode("utf-8")
    if "/branding/" in "/" + bas and "/locale/" not in bas and "/localization/" not in bas:
        base = os.path.basename(bas)
        if base.endswith(".png"):
            t = taille_png(donnees)
            return png(*t) if t else None
        if base.endswith(".svg"):
            if "wordmark" in base:
                return MOT.encode("utf-8")
            return SVG_TEXTE.encode("utf-8") if "logo" in base else None
    return None


def refaire_archive(chemin):
    """Les omni.ja de Mozilla ont un format zip « optimisé » que Python ne lit pas : unzip les accepte."""
    with tempfile.TemporaryDirectory() as tmp:
        r = subprocess.run(["unzip", "-qq", "-o", chemin, "-d", tmp], capture_output=True)
        if r.returncode not in (0, 1, 2):
            sys.exit(f"Archive illisible : {chemin} ({r.stderr.decode(errors='ignore')[:200]})")
        changes = []
        fichiers = []
        for racine, _, noms in os.walk(tmp):
            for n in noms:
                complet = os.path.join(racine, n)
                relatif = os.path.relpath(complet, tmp).replace(os.sep, "/")
                donnees = open(complet, "rb").read()
                neuf = traiter(relatif, donnees)
                if neuf is not None and neuf != donnees:
                    changes.append(relatif)
                    donnees = neuf
                fichiers.append((relatif, donnees))
        if not changes:
            return []
        with zipfile.ZipFile(chemin + ".neuf", "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
            for relatif, donnees in sorted(fichiers):
                mode = zipfile.ZIP_STORED if relatif.endswith((".png", ".jpg", ".ico", ".webp")) else zipfile.ZIP_DEFLATED
                z.writestr(zipfile.ZipInfo(relatif, date_time=(2020, 1, 1, 0, 0, 0)), donnees, compress_type=mode)
        os.replace(chemin + ".neuf", chemin)
        return changes


total = []
for racine, _, fichiers in os.walk(DOSSIER):
    for f in fichiers:
        chemin = os.path.join(racine, f)
        relatif = os.path.relpath(chemin, DOSSIER).replace(os.sep, "/")
        if f == "omni.ja":
            changes = refaire_archive(chemin)
            total += [relatif + "!" + c for c in changes]
        elif relatif.startswith("browser/chrome/icons/default/") and f.endswith(".png"):
            t = taille_png(open(chemin, "rb").read())
            if t:
                open(chemin, "wb").write(png(*t))
                total.append(relatif)

for c in total:
    print("Marque Uranus :", c)
noms = [c for c in total if c.endswith(("brand.ftl", "brand.properties"))]
if not noms:
    sys.exit("Aucun fichier de marque trouvé : la présentation de Firefox a changé.")
print(f"{len(total)} fichiers modifiés, dont {len(noms)} fichiers de nom.")
