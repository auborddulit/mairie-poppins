"""Convertit le dessin Arcticons (48 x 48, trait seul) en VectorDrawable Android.

À lancer depuis la racine du dépôt :
    python3 outils/svg_vers_vector.py branding/arcticons/mairie_poppins.svg \
        app/src/main/res/drawable/ic_trait.xml

L'icône de l'appli, elle, est fabriquée par outils/icones.py du kit graphisme.
"""
import sys, xml.etree.ElementTree as ET
NS = "{http://www.w3.org/2000/svg}"
src, dest_trait = sys.argv[1:3]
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
print(len(chemins), "tracés")
