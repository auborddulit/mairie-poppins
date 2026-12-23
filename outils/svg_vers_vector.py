"""Convertit le dessin Arcticons (48 x 48, trait seul) en VectorDrawable Android.

À lancer depuis la racine du dépôt :
    python3 outils/svg_vers_vector.py branding/arcticons/mairie_poppins.svg \
        app/src/main/res/drawable/ic_trait.xml app/src/main/res/drawable/ic_launcher_premier_plan.xml
"""
import sys, xml.etree.ElementTree as ET
NS = "{http://www.w3.org/2000/svg}"
src, dest_trait, dest_lanceur = sys.argv[1:4]
racine = ET.parse(src).getroot()
chemins = []
for el in racine:
    tag = el.tag.replace(NS, "")
    a = el.attrib
    if tag == "path":
        chemins.append(a["d"])
    elif tag == "rect":
        x, y, w, h = (float(a[k]) for k in ("x", "y", "width", "height"))
        r = float(a.get("rx", 0))
        f = lambda v: ("%g" % v)
        chemins.append(f"M{f(x+r)},{f(y)}h{f(w-2*r)}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(r)}v{f(h-2*r)}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(r)}"
                       f"h{f(-(w-2*r))}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(-r)}v{f(-(h-2*r))}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(-r)}z")
    elif tag == "circle":
        cx, cy, r = (float(a[k]) for k in ("cx", "cy", "r"))
        f = lambda v: ("%g" % v)
        chemins.append(f"M{f(cx-r)},{f(cy)}a{f(r)},{f(r)} 0 1 0 {f(2*r)},0a{f(r)},{f(r)} 0 1 0 {f(-2*r)},0z")
    else:
        raise SystemExit("forme non prise en charge : " + tag)
sw = racine.get("stroke-width", "1")
def paths(indent):
    return "\n".join(f'{indent}<path\n{indent}    android:pathData="{d}"\n{indent}    android:strokeColor="@android:color/white"\n'
                     f'{indent}    android:strokeWidth="{sw}"\n{indent}    android:strokeLineCap="round"\n{indent}    android:strokeLineJoin="round" />'
                     for d in chemins)
entete = "<!-- Fabriqué depuis branding/arcticons/mairie_poppins.svg (CC BY-SA 4.0). Changer le SVG, puis refaire ce fichier. -->\n"
open(dest_trait, "w").write(
    '<?xml version="1.0" encoding="utf-8"?>\n' + entete +
    '<!-- Icône au trait de l\'en-tête : elle prend la couleur du texte (tint). -->\n'
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="48dp"\n    android:height="48dp"\n'
    '    android:viewportWidth="48"\n    android:viewportHeight="48">\n' + paths("    ") + "\n</vector>\n")
# Icône du lanceur : 108 x 108, dessin agrandi 1,40 fois et centré dans la zone sûre (cercle de 66, que ne coupe
# aucune forme d'icône). Le point le plus loin du centre, la pointe du parapluie (41,5 ; 42,5), est à 23,7 du centre
# du dessin : 23,7 x 1,40 = 33,2, juste au bord. Au-delà, un lanceur peut la rogner (choix du 2026-12-23 : 1,25 paraissait petit).
echelle, cx, cy = 1.40, 24.5, 26.0
tx, ty = 54 - cx * echelle, 54 - cy * echelle
open(dest_lanceur, "w").write(
    '<?xml version="1.0" encoding="utf-8"?>\n' + entete +
    '<!-- Premier plan et calque monochrome de l\'icône adaptative. -->\n'
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="108dp"\n    android:height="108dp"\n'
    '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
    f'    <group\n        android:scaleX="{echelle}"\n        android:scaleY="{echelle}"\n        android:translateX="{tx:g}"\n        android:translateY="{ty:g}">\n'
    + paths("        ") + "\n    </group>\n</vector>\n")
print(len(chemins), "tracés")
