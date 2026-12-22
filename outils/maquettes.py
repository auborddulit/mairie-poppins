"""Maquettes de Mairie Poppins (412 x 915, clair et sombre, accent Prune).

S'appuie sur l'outil de maquettes du kit graphisme (kit-graphisme-app/outils/maquettes.py), sans le modifier.
À lancer depuis la racine du dépôt :
    python3 outils/maquettes.py                 -> docs/maquettes/*.svg
    python3 outils/maquettes.py --apercu DOSSIER -> mêmes SVG, avec la police Outfit du kit, pour en faire des images
"""
import os, sys

sys.dont_write_bytecode = True  # ne rien écrire dans le dossier du kit

RACINE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
sys.path.insert(0, os.path.join(RACINE, "kit-graphisme-app", "outils"))
_makedirs = os.makedirs
os.makedirs = lambda *a, **k: None  # l'outil du kit crée son dossier de sortie à l'import : pas ici
import maquettes as k  # noqa: E402
os.makedirs = _makedirs
from maquettes import t, W, H  # noqa: E402

APERCU = "--apercu" in sys.argv
OUT = sys.argv[sys.argv.index("--apercu") + 1] if APERCU else os.path.join(RACINE, "docs", "maquettes")
FONTS = os.path.abspath(os.path.join(RACINE, "kit-graphisme-app", "kit-base", "src", "main", "res", "font"))

PRUNE = {
    "clair": dict(accent="#6750A4", on="#FFFFFF", soft="#EDE7F6", softText="#4F378B"),
    "sombre": dict(accent="#D0BCFF", on="#21005D", soft="#2B2340", softText="#E0D2FF"),
}
# Rouge de sens (guide, § 3 ; Kit.couleurs.erreur) : ne change jamais avec l'accent.
ERREUR = {"clair": dict(err="#B3261E"), "sombre": dict(err="#F2B8B5")}
for th in k.THEMES:
    k.THEMES[th].update(PRUNE[th])
    k.THEMES[th].update(ERREUR[th])

MP = ('<rect x="5" y="21" width="28" height="15" rx="1.5"/>'
      '<path d="M9 26h16M9 30.5h11M10 36v7M28 36v7"/>'
      '<path d="M9.5 21c2.8-1.9 16.2-1.9 19 0"/>'
      '<path d="M13 20.2v-5.4c0-1.7 12-1.7 12 0v5.4M13 17.4h12"/>'
      '<circle cx="22" cy="15.2" r="1.2"/>'
      '<path d="M41.5 11.5a2.6 2.6 0 0 0-5.2 0M41.5 11.5v6.5"/>'
      '<path d="M41.5 18l2.6 4-1.4 16h-2.4l-1.4-16z"/>'
      '<path d="M39.8 26.5h3.4M41.5 38v4.5"/>')


class S(k.Screen):
    def mp(self, x, y, size, color, sw=1.0):
        s = size / 48
        self.add(f'<g transform="translate({x},{y}) scale({s})" fill="none" stroke="{color}" '
                 f'stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round">{MP}</g>')

    def dots(self, x, y, color):
        for dy in (-6, 0, 6):
            self.add(f'<circle cx="{x}" cy="{y + dy}" r="2" fill="{color}"/>')

    def svg(self):
        style = "" if not APERCU else ("<style>"
                 f"@font-face{{font-family:Outfit;font-weight:300;src:url(file://{FONTS}/kit_outfit_light.ttf)}}"
                 f"@font-face{{font-family:Outfit;font-weight:700;src:url(file://{FONTS}/kit_outfit_bold.ttf)}}"
                 "</style>")
        return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">{style}'
                f'<rect width="{W}" height="{H}" fill="{self.c.bg}"/>' + "".join(self.parts) + "</svg>")


def entete_accueil(s):
    c = s.c
    s.mp(20, 56, 40, c.text, 1.2)
    s.wordmark(70, 88, "Mairie ", "Poppins")
    s.dots(322, 78, c.text)
    s.rect(348, 56, 44, 44, 22, c.card)
    s.icon("gear", 358, 66, c.text)


def accueil_vide(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    # état vide, au centre
    s.mp(166, 300, 80, c.faded, 1.0)
    s.add(t(206, 420, "Pas encore d'annonce", 19, c.text, 500, "middle"))
    s.add(t(206, 448, "Les annonces de Fillols, de Catllar et du", 14, c.muted, 400, "middle"))
    s.add(t(206, 468, "Conflent Canigó s'afficheront ici.", 14, c.muted, 400, "middle"))
    s.add(t(206, 838, "Appli non officielle : la source fait foi.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s


def accueil_menu(th):
    s = accueil_vide(th); c = s.c
    # menu ⋮ ouvert : les deux actions arrivent à l'étape 2, grisées pour l'instant
    s.add(f'<rect x="196" y="96" width="200" height="112" rx="12" fill="{c.card}" stroke="{c.line}"/>')
    s.add(t(216, 138, "Actualiser", 15, c.faded))
    s.add(t(216, 186, "Tout marquer comme lu", 15, c.faded))
    return s


def reglages(th):
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("Réglages")
    y = 128
    s.section(y, "Apparence")
    s.rect(16, y + 12, 380, 234, 16, c.card)
    s.add(t(32, y + 44, "Thème", 16, c.text, 500))
    s.segmented(32, y + 56, 348, ["Système", "Clair", "Sombre"], 0)
    s.add(t(32, y + 118, "« Système » suit le mode clair ou sombre du téléphone.", 12.5, c.muted))
    s.add(t(32, y + 150, "Couleur d'accent", 16, c.text, 500))
    s.swatches(32, y + 182, 3)
    s.add(t(32, y + 232, "Prune", 12.5, c.muted))
    y = 396
    s.section(y, "Langue")
    s.rect(16, y + 12, 380, 92, 16, c.card)
    s.segmented(32, y + 24, 348, ["Système", "Français", "English"], 0)
    s.add(t(32, y + 88, "« Système » suit la langue du téléphone.", 12.5, c.muted))
    y = 520
    s.section(y, "L'appli")
    s.rect(16, y + 12, 380, 56, 16, c.card)
    s.row(y + 12, 56, "À propos")
    s.add(t(206, 622, "Mairie Poppins 0.1.12 · AGPL-3.0", 12, c.muted, 400, "middle"))
    s.navpill()
    return s


def apropos(th, ouvert=False):
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("À propos")
    s.mp(174, 108, 64, c.text, 1.0)
    s.add(f'<text x="206" y="206" font-family="Outfit" font-size="28" text-anchor="middle" xml:space="preserve">'
          f'<tspan font-weight="300" fill="{c.muted}">Mairie </tspan><tspan font-weight="700" fill="{c.accent}">Poppins</tspan></text>')
    s.add(t(206, 232, "Un panneau de sucre aide la nouvelle à passer.", 14.5, c.muted, 400, "middle", italic=True))
    # encadré « non officielle »
    y = 252
    s.rect(16, y, 380, 116, 16, c.soft)
    s.add(t(32, y + 28, "Appli non officielle", 15, c.softText, 500))
    s.add(t(32, y + 48, "Liée à aucune mairie ni communauté de communes.", 13, c.softText))
    s.add(t(32, y + 65, "Elle lit ce qu'elles publient : la source fait foi.", 13, c.softText))
    s.add(t(32, y + 86, "Alertes mises à jour 4 fois par jour : en cas d'urgence,", 13, c.softText))
    s.add(t(32, y + 103, "suis FR-Alert et les consignes de la préfecture.", 13, c.softText))
    y = 380
    s.rect(16, y, 380, 112, 16, c.card)
    s.row(y, 56, "Version", value="0.1.12", chevron=False)
    s.sep(y + 56)
    s.row(y + 56, 56, "Quoi de neuf")
    y = 516
    s.section(y, "Ce que l'appli envoie sur Internet")
    s.rect(16, y + 12, 380, 56, 16, c.card)
    s.add(t(32, y + 46, "Rien : l'appli n'a pas accès à Internet.", 15, c.text))
    y = 596
    if not ouvert:
        s.rect(16, y, 380, 224, 16, c.card)
        s.row(y, 56, "Licence", value="AGPL-3.0")
        s.sep(y + 56)
        s.row(y + 56, 56, "Code source", value="GitHub")
        s.sep(y + 112)
        s.row(y + 112, 56, "Auteur", value="auborddulit", chevron=False)
        s.sep(y + 168)
        s.row(y + 168, 56, "Bibliothèques", value="6")
        s.add(t(206, 852, "Icône au trait dans le style Arcticons · CC BY-SA 4.0", 12, c.muted, 400, "middle"))
        s.add(t(206, 870, "Police Outfit · SIL Open Font License", 12, c.muted, 400, "middle"))
    else:
        # vue après avoir touché « Bibliothèques » (la page défile)
        s.parts = []
        s.add(f'<rect width="{W}" height="{H}" fill="{c.bg}"/>')
        s.statusbar(); s.sub_header("À propos")
        y = 116
        s.rect(16, y, 380, 168, 16, c.card)
        s.row(y, 56, "Licence", value="AGPL-3.0")
        s.sep(y + 56)
        s.row(y + 56, 56, "Code source", value="GitHub")
        s.sep(y + 112)
        s.row(y + 112, 56, "Auteur", value="auborddulit", chevron=False)
        y = 300
        libs = [("Kit graphisme d'auborddulit", "MIT"), ("Jetpack Compose et Material 3", "Apache 2.0"),
                ("AndroidX Activity", "Apache 2.0"), ("AndroidX AppCompat", "Apache 2.0"),
                ("AndroidX Core", "Apache 2.0"), ("Kotlin et kotlinx.coroutines", "Apache 2.0")]
        h = 56 + len(libs) * 52
        s.rect(16, y, 380, h, 16, c.card)
        s.add(t(32, y + 33, "Bibliothèques", 16, c.text))
        s.add(t(352, y + 33, "6", 14, c.muted, 400, "end"))
        s.add(f'<g transform="translate(360,{y + 16}) rotate(90 12 12)" fill="none" stroke="{c.faded}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></g>')
        yy = y + 56
        for n, lic in libs:
            s.sep(yy)
            s.add(t(32, yy + 22, n, 15, c.text))
            s.add(t(32, yy + 41, lic, 13, c.muted))
            yy += 52
        s.add(t(206, yy + 30, "Icône au trait dans le style Arcticons · CC BY-SA 4.0", 12, c.muted, 400, "middle"))
        s.add(t(206, yy + 48, "Police Outfit · SIL Open Font License", 12, c.muted, 400, "middle"))
    s.navpill()
    return s


def quoi_de_neuf(th):
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("Quoi de neuf")
    y = 128
    s.section(y, "0.1 · 18 décembre 2026")
    lignes = ["Premier squelette de l'appli : accueil, réglages", "et À propos.", "",
              "Thème clair ou sombre, et couleur d'accent.", "",
              "Langue au choix : français ou anglais.", "",
              "Nouvelle icône : un panneau d'affichage coiffé", "d'un chapeau, et son parapluie."]
    s.rect(16, y + 12, 380, 206, 16, c.card)
    yy = y + 44
    puce = True
    for l in lignes:
        if l == "":
            puce = True; yy += 10; continue
        if puce:
            s.add(f'<circle cx="38" cy="{yy - 5}" r="2.5" fill="{c.accent}"/>')
            puce = False
        s.add(t(52, yy, l, 15, c.text))
        yy += 22
    s.navpill()
    return s


# ---------------------------------------------------------------- étape 2 : accueil avec les annonces
MAIRIE = ('<path d="M3.5 20.5h17M5.5 20.5V11h13v9.5M4 11l8-5 8 5"/>'
          '<path d="M9 20.5v-5.5M12 20.5v-5.5M15 20.5v-5.5"/><path d="M12 6V2.5l3 1-3 1"/>')
MONTAGNE = '<path d="M2.5 19.5l6.5-10 3.5 5 2.5-3.5 6.5 8.5z"/><path d="M7 12.6l2-3 1.5 2.2M13.6 12.5l1.4-1.5 1.6 2"/>'
IMAGE = '<rect x="3.5" y="5" width="17" height="14" rx="2"/><circle cx="9" cy="10" r="1.6"/><path d="M4 17l5-4.5 4 3.5 2.5-2 4.5 3.5"/>'
HORS_LIGNE = '<path d="M7 18h10.5a3.5 3.5 0 0 0 .6-6.95A5.5 5.5 0 0 0 7.6 9.2 4.4 4.4 0 0 0 7 18z"/><path d="M4 4l16 16"/>'
ALERTE = '<path d="M12 4l9 16H3z"/><path d="M12 10v4.5M12 17.2v.1"/>'
VAGUE = '<path d="M3 15c3-3 6 3 9 0s6 3 9 0"/><path d="M3 19.5c3-3 6 3 9 0s6 3 9 0"/><path d="M12 3v8M8.5 7.5L12 11l3.5-3.5"/>'
NUAGE = '<path d="M7 15h10.5a3.5 3.5 0 0 0 .3-7 5.5 5.5 0 0 0-10.6 1A3 3 0 0 0 7 15z"/><path d="M12.5 12.5l-2 4h3l-2 4"/>'
FLAMME = '<path d="M12 21c-3.9 0-6.5-2.6-6.5-6.2 0-3.4 2.4-5.4 3.6-8.3.9 1.6 1.2 2.9 1.1 4.2 1.7-1.3 2.9-3.6 2.7-7.2 3.2 2.3 5.6 6 5.6 10.6 0 4-2.7 6.9-6.5 6.9z"/><path d="M12 21c-1.7 0-2.8-1.2-2.8-2.8 0-1.8 1.6-2.7 2.3-4.3 1.6 1.2 3.3 2.5 3.3 4.4 0 1.6-1.1 2.7-2.8 2.7z"/>'


def dessin(s, chemins, x, y, color, size=24, sw=1.8):
    k = size / 24
    s.add(f'<g transform="translate({x},{y}) scale({k})" fill="none" stroke="{color}" stroke-width="{sw / k}" '
          f'stroke-linecap="round" stroke-linejoin="round">{chemins}</g>')


def puces(s, y, choisie=0, alertes=False, x0=16):
    """Les puces du Fil ; la dernière, « + Commune », ouvre « Communes et alertes » ([x0] négatif : rangée défilée)."""
    c = s.c
    x = x0
    liste = [("Tout", None)] + ([("Alertes", ALERTE)] if alertes else []) + [("Fillols", MAIRIE), ("Catllar", MAIRIE), ("Conflent Canigó", MONTAGNE)]
    for i, (nom, ic) in enumerate(liste):
        w = len(nom) * 8 + (40 if ic or i == choisie else 28) + 6
        if i == choisie:
            s.rect(x, y, w, 34, 10, c.soft)
            s.add(f'<path d="M{x + 14} {y + 17.5}l4 4 8-8" fill="none" stroke="{c.softText}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>')
            s.add(t(x + 32, y + 22, nom, 14, c.softText, 500))
        else:
            s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.faded, 1)
            if ic:
                dessin(s, ic, x + 10, y + 8, c.text, 18, 1.6)
            s.add(t(x + (34 if ic else 14), y + 22, nom, 14, c.text))
        x += w + 8
    # Une action, pas un filtre : en couleur d'accent.
    w = len("Commune") * 8 + 46
    s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.accent, 1)
    dessin(s, PLUS, x + 10, y + 8, c.accent, 18, 1.8)
    s.add(t(x + 34, y + 22, "Commune", 14, c.accent, 500))


def carte(s, y, source, date, titre, extrait=(), nouveau=False, vignette=False, mairie=True, icone=None, lue=False):
    c = s.c
    h = 64 + 21 * len(titre) + (10 + 19 * len(extrait) if extrait else 0) + 18
    if vignette:
        h = max(h, 138)
    s.rect(16, y, 380, h, 16, c.card)
    if mairie:
        s.add(f'<circle cx="50" cy="{y + 34}" r="18" fill="{c.soft}"/>')
        dessin(s, MAIRIE, 39, y + 23, c.softText, 22, 1.6)
    else:
        s.add(f'<circle cx="50" cy="{y + 34}" r="17.25" fill="none" stroke="{c.faded}" stroke-width="1.5"/>')
        dessin(s, icone or MONTAGNE, 39, y + 23, c.text, 22, 1.6)
    s.add(t(78, y + 30, source, 14, c.text, 500))
    s.add(t(78, y + 48, date, 13, c.muted))
    if nouveau:
        s.pill(306, y + 18, "Nouveau")
    yy = y + 80
    for l in titre:
        s.add(t(32, yy, l, 16, c.muted if lue else c.text, 500)); yy += 21
    if extrait:
        yy += 6
        for l in extrait:
            s.add(t(32, yy, l, 14, c.muted)); yy += 19
    if vignette:
        s.rect(312, y + 66, 68, 56, 10, c.bg)
        dessin(s, IMAGE, 334, y + 82, c.muted)
    return y + h + 12


def bandeau(s, y, icone, lignes, action="Réessayer", fort=False):
    c = s.c
    h = 30 + 19 * len(lignes)
    s.rect(16, y, 380, h, 16, c.soft if fort else c.card)
    texte = c.softText if fort else c.text
    dessin(s, icone, 32, y + h / 2 - 12, texte)
    yy = y + 25
    for i, l in enumerate(lignes):
        s.add(t(68, yy, l, 14 if i == 0 else 13, texte if i == 0 else (c.softText if fort else c.muted), 500 if i == 0 else 400)); yy += 19
    s.add(t(380, y + h / 2 + 5, action, 14, c.accent, 500, "end"))
    return y + h + 12


def accueil_annonces(th, etat="normal"):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118)
    y = 168
    if etat == "hors-ligne":
        y = bandeau(s, y, HORS_LIGNE, ["Pas de connexion", "Dernière mise à jour :", "aujourd'hui à 8 h 02."])
    if etat == "site":
        y = bandeau(s, y, ALERTE, ["Catllar : le site ne répond pas", "Dernière mise à jour :", "hier à 18 h 04."])
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col.", "Pensez à faire des réserves."], nouveau=etat == "normal")
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"],
              nouveau=etat == "normal", vignette=True, mairie=False)
    if etat == "normal":
        y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"],
                  ["Vin chaud et artisans du village."])
    y = carte(s, y, "CC Conflent Canigó", "15 déc.", ["Encombrants : inscriptions pour", "la collecte de janvier"],
              vignette=True, mairie=False)
    s.rect(0, 788, W, 127, 0, c.bg)
    pied = {"normal": "Mis à jour aujourd'hui à 12 h", "hors-ligne": "Mis à jour aujourd'hui à 8 h 02",
            "site": "Mis à jour aujourd'hui à 12 h"}[etat]
    s.add(t(206, 810, pied, 12.5, c.muted, 400, "middle"))
    s.add(t(206, 830, "Appli non officielle : la source fait foi.", 12.5, c.muted, 400, "middle"))
    s.navpill()
    return s


def premiere_verification(th, hors_ligne=False):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    if hors_ligne:
        dessin(s, HORS_LIGNE, 178, 300, c.faded, 56, 1.4)
        s.add(t(206, 400, "Pas de connexion", 19, c.text, 500, "middle"))
        s.add(t(206, 428, "Les annonces s'afficheront dès que le", 14, c.muted, 400, "middle"))
        s.add(t(206, 448, "téléphone sera connecté à Internet.", 14, c.muted, 400, "middle"))
        s.rect(131, 476, 150, 48, 16, None, c.line, 1)
        s.add(t(206, 506, "Réessayer", 15, c.text, 500, "middle"))
    else:
        s.add(f'<circle cx="206" cy="340" r="20" fill="none" stroke="{c.soft}" stroke-width="4"/>')
        s.add(f'<path d="M206 320a20 20 0 0 1 20 20" fill="none" stroke="{c.accent}" stroke-width="4" stroke-linecap="round"/>')
        s.add(t(206, 400, "Première mise à jour…", 19, c.text, 500, "middle"))
        s.add(t(206, 428, "L'appli lit les annonces de tes communes.", 14, c.muted, 400, "middle"))
    s.add(t(206, 838, "Appli non officielle : la source fait foi.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s


# ------------------------------------------------------------------ Étape 3 : écran Annonce
RETOUR = '<path d="M19 12H5M11 6l-6 6 6 6"/>'
PARTAGER = ('<circle cx="17" cy="5.5" r="2.3"/><circle cx="6.5" cy="12" r="2.3"/><circle cx="17" cy="18.5" r="2.3"/>'
            '<path d="M8.6 10.8l6.3-4M8.6 13.2l6.3 4"/>')
FICHIER = '<path d="M6 3h8l4 4v14H6z"/><path d="M14 3v4h4"/>'
CHEVRON = '<path d="M9 6l6 6-6 6"/>'


def roue(s, cx, cy, r=9, ep=2.5):
    c = s.c
    s.add(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="{c.soft}" stroke-width="{ep}"/>')
    s.add(f'<path d="M{cx} {cy - r}a{r} {r} 0 0 1 {r} {r}" fill="none" stroke="{c.accent}" stroke-width="{ep}" stroke-linecap="round"/>')


def entete_annonce(s):
    c = s.c
    dessin(s, RETOUR, 20, 64, c.text)
    s.add(t(60, 83, "Annonce", 21, c.text, 500))
    dessin(s, PARTAGER, 364, 64, c.text)


def tete_annonce(s, source, date, titre, mairie=True, chevron=False):
    c = s.c
    if mairie:
        s.add(f'<circle cx="38" cy="134" r="18" fill="{c.soft}"/>')
        dessin(s, MAIRIE, 27, 123, c.softText, 22, 1.6)
    else:
        s.add(f'<circle cx="38" cy="134" r="17.25" fill="none" stroke="{c.faded}" stroke-width="1.5"/>')
        dessin(s, MONTAGNE, 27, 123, c.text, 22, 1.6)
    s.add(t(66, 130, source, 14, c.text, 500))
    if chevron:
        dessin(s, CHEVRON, 66 + len(source) * 5.9 + 2, 117, c.faded, 18, 1.8)
    s.add(t(66, 148, date, 13, c.muted))
    y = 190
    for l in titre:
        s.add(t(20, y, l, 22, c.text, 500)); y += 29
    return y - 4


def paragraphes(s, y, lignes, couleur=None, taille=15.5, pas=23):
    c = s.c
    for l in lignes:
        if l:
            s.add(t(20, y, l, taille, couleur or c.text))
        y += pas
    return y


def piece_jointe(s, y, nom, etat=None):
    c = s.c
    s.add(t(26, y, "Pièce jointe", 13, c.muted, 500))
    y += 12
    s.rect(16, y, 380, 60, 16, c.card)
    dessin(s, FICHIER, 32, y + 18, c.text)
    if etat == "telechargement":
        s.add(t(68, y + 26, nom, 15.5, c.text))
        s.add(t(68, y + 45, "Téléchargement…", 13, c.muted))
        roue(s, 371, y + 30)
    else:
        s.add(t(68, y + 35, nom, 15.5, c.text))
        dessin(s, CHEVRON, 360, y + 18, c.faded)
    return y + 72


def bouton_principal(s, y=768, label="Voir sur le site d'origine"):
    c = s.c
    s.rect(16, y, 380, 56, 16, c.accent)
    s.add(t(206, y + 33, label, 16, c.on, 500, "middle"))


EXTERNE = '<path d="M14 5h5v5M19 5l-8 8M11 7H6v11h11v-5"/>'
AGRANDIR = '<path d="M14.5 4.5h5v5M19.5 4.5l-6 6M9.5 19.5h-5v-5M4.5 19.5l6-6"/>'


def lien_site(s, y, site="fillols.fr"):
    """Lot 6 : quand le texte entier est là, plus de gros bouton qui fait sortir de l'appli, un lien en fin d'écran."""
    c = s.c
    label = f"Voir sur {site}"
    s.add(t(20, y, label, 14.5, c.accent, 500))
    dessin(s, EXTERNE, 20 + len(label) * 5.5 + 6, y - 14, c.accent, 18, 1.8)
    return y + 24


FILLOLS_TITRE = ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"]
FILLOLS_EXTRAIT = ["Travaux sur le réseau, route du Col.", "Pensez à faire des réserves."]


def annonce_fillols(th, etat):
    s = S(th); c = s.c
    s.statusbar(); entete_annonce(s)
    y = tete_annonce(s, "Mairie de Fillols", "vendredi 18 décembre", FILLOLS_TITRE) + 30
    y = paragraphes(s, y, FILLOLS_EXTRAIT) + 12
    if etat == "chargement":
        roue(s, 32, y + 2)
        s.add(t(52, y + 7, "Lecture du texte entier sur fillols.fr…", 14, c.muted))
        lien_site(s, y + 50)
    elif etat == "entier":
        y = paragraphes(s, y + 0, ["L'eau sera coupée dans tout le village,", "du haut de la rue de l'Église jusqu'au",
                                   "lavoir. Elle peut être trouble au retour :", "laissez-la couler quelques minutes."]) + 14
        lien_site(s, y)
    elif etat == "hors-ligne":
        bandeau(s, y - 14, HORS_LIGNE, ["Pas de connexion", "Le texte entier se lit sur fillols.fr."])
    elif etat == "illisible":
        bandeau(s, y - 14, ALERTE, ["Texte entier introuvable", "La page de fillols.fr a peut-être", "changé. Elle reste lisible sur le site."], "")
    if etat in ("hors-ligne", "illisible"):
        bouton_principal(s)
    s.navpill()
    return s


def annonce_cc(th):
    s = S(th); c = s.c
    s.statusbar(); entete_annonce(s)
    y = tete_annonce(s, "CC Conflent Canigó", "jeudi 3 décembre", ["Calendriers de collecte des bacs", "individuels 2027"], mairie=False)
    s.rect(16, y + 14, 380, 176, 16, c.card)
    dessin(s, IMAGE, 182, y + 78, c.muted, 48, 1.4)
    y = paragraphes(s, y + 226, ["Vous bénéficiez de bacs de collecte", "individuels d'ordures ménagères et de tri",
                                 "sélectif ? Les calendriers de collecte 2027",
                                 "sont disponibles pour les quartiers", "concernés par la collecte individuelle.",
                                 "Des ajustements ont été apportés aux", "jours de collecte…"])
    s.add(t(20, y + 8, "La suite se lit sur le site de la CC.", 14, c.muted))
    bouton_principal(s)
    s.navpill()
    return s


def annonce_pdf(th, sans_lecteur=False):
    s = S(th); c = s.c
    s.statusbar(); entete_annonce(s)
    y = tete_annonce(s, "Mairie de Fillols", "samedi 12 décembre", ["Loto de l'association, samedi", "9 janvier à la salle des fêtes"]) + 30
    y = paragraphes(s, y, ["Le 09/01/2027.", "", "Ouverture des portes à 20 h. Nombreux lots,",
                           "buvette et pâtisseries maison. Les bénéfices", "financent la sortie des enfants au printemps."]) + 10
    y = piece_jointe(s, y, "Affiche loto (PDF)", None if sans_lecteur else "telechargement")
    lien_site(s, y + 20)
    s.navpill()
    if sans_lecteur:
        s.add(f'<rect width="{W}" height="{H}" fill="#000000" fill-opacity="0.32"/>')
        s.rect(40, 340, 332, 200, 28, c.card if th == "sombre" else c.bg)
        s.add(t(64, 390, "Aucune appli pour les PDF", 21, c.text, 500))
        for i, l in enumerate(["Ce téléphone n'a pas d'appli pour", "ouvrir les PDF. Le navigateur peut", "l'afficher."]):
            s.add(t(64, 424 + 21 * i, l, 14.5, c.muted))
        s.add(t(348, 512, "Ouvrir dans le navigateur", 14.5, c.accent, 500, "end"))
        s.add(t(156, 512, "Fermer", 14.5, c.accent, 500, "end"))
    return s


# ------------------------------------------------------------------ Lot 6 : l'affiche en grand, l'agenda complet
AGENDA_IC = '<rect x="4" y="5.5" width="16" height="14.5" rx="2"/><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4"/>'


def bloc_evenement(s, y, jour, mois, quand, ou):
    """En tête de l'écran d'un événement : le jour en clair, l'heure et le lieu si le flux les donne,
    et « Ajouter à mon agenda », qui passe la main à l'appli d'agenda du téléphone."""
    c = s.c
    s.rect(16, y, 380, 134, 16, c.card)
    s.rect(32, y + 16, 44, 48, 10, c.soft)
    s.add(t(54, y + 38, jour, 17, c.softText, 600, "middle"))
    s.add(t(54, y + 55, mois, 11.5, c.softText, 500, "middle"))
    s.add(t(90, y + 36, quand, 15.5, c.text, 500))
    s.add(t(90, y + 55, ou, 13, c.muted))
    pilule(s, 32, y + 78, "Ajouter à mon agenda", "plein", AGENDA_IC)
    return y + 134


def affiche(s, x, y, w, h, r=16, lignes=("RIFLA", "del curs de català"), petit=("26 desembre a les 15 hores", "Sala Pepa Bonafé · Fillols")):
    """Une affiche inventée, à la place de l'image de l'annonce."""
    c = s.c
    s.rect(x, y, w, h, r, c.soft)
    cx = x + w / 2
    e = w / 380
    s.add(t(cx, y + h * 0.38, lignes[0], 44 * e, c.softText, 600, "middle"))
    s.add(t(cx, y + h * 0.38 + 34 * e, lignes[1], 19 * e, c.softText, 500, "middle"))
    for i, l in enumerate(petit):
        s.add(t(cx, y + h * 0.38 + (72 + 20 * i) * e, l, 12.5 * e, c.softText, 400, "middle"))


def evenement(th, heure=False):
    """L'écran Annonce d'un événement (lot 6). Sans heure dans le flux, le jour seul ; l'image s'ouvre en grand."""
    s = S(th); c = s.c
    s.statusbar(); entete_annonce(s)
    y = tete_annonce(s, "Mairie de Fillols", "vendredi 18 décembre", ["Rifla del curs de català"]) + 2
    if heure:
        y = bloc_evenement(s, y, "26", "déc.", "Samedi 26 décembre, 15 h", "Salle Pepa Bonafé, Fillols") + 20
    else:
        y = bloc_evenement(s, y, "26", "déc.", "Samedi 26 décembre", "Fillols") + 20
    affiche(s, 16, y, 380, 214)
    s.add(f'<circle cx="368" cy="{y + 186}" r="18" fill="{c.card}" fill-opacity="0.92"/>')
    dessin(s, AGRANDIR, 358, y + 176, c.text, 20, 1.8)
    y = paragraphes(s, y + 214 + 34, ["Rifla del curs de català, 26 desembre a", "les 15 hores."]) + 14
    lien_site(s, y)
    s.navpill()
    return s


def image_en_grand(th, etat="nette"):
    """L'affiche en grand : un toucher sur l'image de l'annonce télécharge l'image d'origine (rien d'avance, comme
    les PDF) ; deux doigts pour agrandir. Sans réseau : l'image gardée, moins nette, et « Réessayer »."""
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Image")
    affiche(s, 16, 150, 380, 537, 4)
    if etat == "chargement":
        roue(s, 32, 722)
        s.add(t(52, 727, "Chargement de l'image d'origine…", 14, c.muted))
    elif etat == "hors-ligne":
        bandeau(s, 706, HORS_LIGNE, ["Pas de connexion", "C'est l'image gardée sur le téléphone,", "moins nette que celle du site."])
    else:
        s.add(t(206, 727, "Écarte deux doigts pour agrandir.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s


# ------------------------------------------------------------------ Étape 4 : sources suivies et écran d'une source
CLOCHE = '<path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z"/><path d="M10 20.5a2 2 0 0 0 4 0"/>'
CLOCHE_COUPEE = CLOCHE + '<path d="M4 4l16 16"/>'
HORLOGE = '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/>'
TELEPHONE = '<path d="M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a1 1 0 0 1-1 1A16 16 0 0 1 4 5a1 1 0 0 1 1-1z"/>'
COURRIEL = '<rect x="3.5" y="6" width="17" height="12" rx="2"/><path d="M4 7l8 6 8-6"/>'
LIEU = '<path d="M12 21s-6-5.5-6-11a6 6 0 0 1 12 0c0 5.5-6 11-6 11z"/><circle cx="12" cy="10" r="2.2"/>'


def cloche(s, cx, cy, active=True):
    c = s.c
    if active:
        s.add(f'<circle cx="{cx}" cy="{cy}" r="22" fill="{c.soft}"/>')
        dessin(s, CLOCHE, cx - 12, cy - 12, c.softText)
    else:
        s.add(f'<circle cx="{cx}" cy="{cy}" r="21.25" fill="none" stroke="{c.faded}" stroke-width="1.5"/>')
        dessin(s, CLOCHE_COUPEE, cx - 12, cy - 12, c.text)


def entete_titre(s, titre, cloche_active=None):
    c = s.c
    dessin(s, RETOUR, 20, 64, c.text)
    s.add(t(60, 83, titre, 21, c.text, 500))
    if cloche_active is not None:
        cloche(s, 364, 76, cloche_active)


PLUS = '<path d="M12 5.5v13M5.5 12h13"/>'
GLOBE = '<circle cx="12" cy="12" r="8.5"/><path d="M3.5 12h17M12 3.5c3 3.2 3 13.8 0 17M12 3.5c-3 3.2-3 13.8 0 17"/>'


def pilule(s, x, y, label, genre, ic=None, h=40):
    """Un bouton en pilule : « plein » (accent), « doux » (allumé) ou « contour » (éteint). Renvoie sa largeur."""
    c = s.c
    w = len(label) * 7.6 + (48 if ic else 32)
    if genre == "plein":
        s.rect(x, y, w, h, h / 2, c.accent); coul = c.on
    elif genre == "doux":
        s.rect(x, y, w, h, h / 2, c.soft); coul = c.softText
    else:
        s.rect(x + 0.5, y + 0.5, w - 1, h - 1, h / 2, None, c.faded, 1); coul = c.text
    tx = x + 16
    if ic:
        dessin(s, ic, x + 14, y + h / 2 - 9, coul, 18, 1.8); tx = x + 38
    s.add(t(tx, y + h / 2 + 5, label, 14, coul, 500))
    return w


def rangee_suivi(s, y, suivi=True, notifs=True):
    """En haut de l'écran d'une commune ou d'une alerte (lot 4) : « Suivre » d'abord, les notifications en option."""
    c = s.c
    if not suivi:
        w = pilule(s, 16, y, "Suivre", "plein", PLUS)
        s.add(t(16 + w + 14, y + 16, "Ses annonces dans ton Fil,", 12.5, c.muted))
        s.add(t(16 + w + 14, y + 33, "avec une notification à chaque nouvelle.", 12.5, c.muted))
    else:
        w = pilule(s, 16, y, "Dans ton Fil", "doux", COCHE)
        if notifs:
            pilule(s, 16 + w + 8, y, "Notifications", "doux", CLOCHE)
        else:
            pilule(s, 16 + w + 8, y, "Sans notifications", "contour", CLOCHE_COUPEE)


def avance(s, y, adresse):
    """« Avancé » : l'adresse du flux, réglage de dépannage, en bas de l'écran."""
    c = s.c
    s.section(y, "Avancé")
    y += 12
    s.rect(16, y, 380, 68, 16, c.card)
    s.add(t(32, y + 30, "Adresse du flux", 16, c.text))
    s.add(t(32, y + 50, adresse, 13, c.muted))
    dessin(s, CHEVRON, 360, y + 22, c.faded)
    return y + 68


def lignes_carte(s, y, lignes, h=64):
    """lignes : (icône, titre, sous-titre, action, chevron). Renvoie le bas de la carte."""
    c = s.c
    s.rect(16, y, 380, h * len(lignes), 16, c.card)
    for i, (ic, titre, sous, action, chevron) in enumerate(lignes):
        yy = y + i * h
        if i:
            s.sep(yy)
        x = 32
        if ic:
            dessin(s, ic, 32, yy + h / 2 - 12, c.text); x = 68
        if sous:
            s.add(t(x, yy + h / 2 - 3, titre, 16, c.text)); s.add(t(x, yy + h / 2 + 17, sous, 13, c.muted))
        else:
            s.add(t(x, yy + h / 2 + 5, titre, 16, c.text))
        if action:
            s.add(t(380, yy + h / 2 + 5, action, 15, c.accent, 500, "end"))
        if chevron:
            dessin(s, CHEVRON, 360, yy + h / 2 - 12, c.faded)
    return y + h * len(lignes)


def reglages_sources(th):
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("Réglages")
    y = 128
    s.section(y, "Sources suivies")
    y += 12
    s.rect(16, y, 380, 204, 16, c.card)
    for i, (ic, nom, site, on) in enumerate([(MAIRIE, "Mairie de Fillols", "fillols.fr", True),
                                              (MONTAGNE, "CC Conflent Canigó", "conflentcanigo.fr", True),
                                              (MAIRIE, "Mairie de Catllar", "catllar.fr", False)]):
        yy = y + 68 * i
        if i:
            s.sep(yy)
        dessin(s, ic, 32, yy + 22, c.text)
        s.add(t(68, yy + 31, nom, 16, c.text)); s.add(t(68, yy + 51, site, 13, c.muted))
        cloche(s, 356, yy + 34, on)
    s.add(t(26, y + 226, "La cloche : une notification par nouvelle annonce, ou rien.", 12.5, c.muted))
    s.add(t(26, y + 244, "Touche une source pour ses infos et ses réglages.", 12.5, c.muted))
    y = 420
    s.section(y, "Apparence")
    s.rect(16, y + 12, 380, 234, 16, c.card)
    s.add(t(32, y + 44, "Thème", 16, c.text, 500))
    s.segmented(32, y + 56, 348, ["Système", "Clair", "Sombre"], 0)
    s.add(t(32, y + 118, "« Système » suit le mode clair ou sombre du téléphone.", 12.5, c.muted))
    s.add(t(32, y + 150, "Couleur d'accent", 16, c.text, 500))
    s.swatches(32, y + 182, 3)
    s.add(t(32, y + 232, "Prune", 12.5, c.muted))
    y = 688
    s.section(y, "Langue")
    s.rect(16, y + 12, 380, 92, 16, c.card)
    s.segmented(32, y + 24, 348, ["Système", "Français", "English"], 0)
    s.add(t(32, y + 88, "« Système » suit la langue du téléphone.", 12.5, c.muted))
    s.section(828, "L'appli")
    s.rect(16, 840, 380, 56, 16, c.card)
    s.row(840, 56, "À propos")
    s.navpill()
    return s


INFOS_FILLOLS = [(HORLOGE, "Lundi et jeudi, 9 h – 12 h", None, None, False),
                 (TELEPHONE, "04 68 00 00 00", None, "Appeler", False),
                 (COURRIEL, "mairie@exemple.fr", None, "Écrire", False),
                 (LIEU, "1 place de la Mairie", None, "Carte", False)]
DOCUMENTS_FILLOLS = [(FICHIER, "Pv conseil municipal du 09 juin 2026", "PDF · Conseil municipal", None, True),
                     (FICHIER, "Affiche loto", "PDF · 12 déc.", None, True),
                     (FICHIER, "La Fulla n° 12", "PDF · Bulletin", None, True),
                     (None, "Voir les 56 documents", None, None, True)]
RUBRIQUES_FILLOLS = [("Les annonces", "coupures, travaux, fermetures, avis", True),
                     ("L'agenda", "fêtes, concerts, sorties", True),
                     ("Le conseil municipal", "convocations et procès-verbaux", True),
                     ("Les arrêtés et délibérations", "décisions officielles de la mairie", False),
                     ("Le bulletin", "La Fulla", True)]


def ecran_commune(th, nom, site, adresse, suivi=True, notifs=True, infos=INFOS_FILLOLS, documents=DOCUMENTS_FILLOLS,
                  rubriques=None, defile=0, mot=None):
    """Écran d'une commune (lot 4) : « Suivre » et les notifications en haut, puis ce qu'on vient chercher (infos
    pratiques, site officiel, documents), puis « Me prévenir pour » et « Avancé ». [defile] : la page remontée d'autant."""
    s = S(th); c = s.c
    y = 112 - defile
    rangee_suivi(s, y, suivi, notifs)
    y += 68
    s.section(y, "Infos pratiques")
    y += 12
    if infos:
        y = lignes_carte(s, y, infos, 52)
        s.add(t(26, y + 20, "Source : annuaire du service public · mis à jour le 14 déc.", 12.5, c.muted))
        y += 36
    else:
        y = bandeau(s, y, HORS_LIGNE, ["Pas de connexion", "Les infos pratiques viennent de", "l'annuaire du service public."])
    y = lignes_carte(s, y, [(GLOBE, "Voir le site officiel", site, None, True)], 64)
    y += 32
    if documents:
        s.section(y, "Documents publiés")
        y = lignes_carte(s, y + 12, documents, 60) + 32
    if rubriques and suivi:
        s.section(y, "Me prévenir pour")
        y += 12; h = 68
        s.rect(16, y, 380, h * len(rubriques), 16, c.card)
        if not notifs:
            s.add('<g opacity="0.38">')
        for i, (titre, sous, on) in enumerate(rubriques):
            yy = y + i * h
            if i:
                s.sep(yy)
            s.add(t(32, yy + 30, titre, 16, c.text)); s.add(t(32, yy + 50, sous, 13, c.muted))
            s.switch(328, yy + 18, on)
        if not notifs:
            s.add('</g>')
        y += h * len(rubriques)
        if notifs:
            aide = ["Rien n'est notifié pour ce qui était déjà publié.", "« Notifications », en haut, coupe tout d'un coup."]
        else:
            aide = ["Notifications coupées : pour les remettre, touche", "« Sans notifications », en haut de l'écran."]
        s.add(t(26, y + 22, aide[0], 12.5, c.muted)); s.add(t(26, y + 40, aide[1], 12.5, c.muted))
        y += 72
    avance(s, y, adresse)
    s.rect(0, 0, W, 104, 0, c.bg)
    s.statusbar(); entete_titre(s, nom)
    s.rect(0, 880, W, 35, 0, c.bg)
    if mot:
        mot_en_bas(s, *mot)
    s.navpill()
    return s


THEMES_CLAIR_ACCENT = k.THEMES["clair"].accent


def mot_en_bas(s, texte, action):
    """Le petit message de Material en bas de l'écran (« snackbar ») : fond inversé, une action à droite."""
    c = s.c
    s.rect(16, 812, 380, 52, 8, c.text)
    s.add(t(32, 843, texte, 14, c.bg))
    s.add(t(380, 843, action, 14, c.soft if s.th == "clair" else THEMES_CLAIR_ACCENT, 500, "end"))


def source_fillols(th):
    return ecran_commune(th, "Mairie de Fillols", "fillols.fr", "auborddulit.github.io/flux-conflent/fillols.xml", rubriques=RUBRIQUES_FILLOLS)


def source_pas_suivie(th):
    """Une commune qu'on ne suit pas encore : un seul bouton, qui dit ce qu'il fait."""
    return ecran_commune(th, "Mairie de Codalet", "codalet.fr", "auborddulit.github.io/flux-conflent/codalet.xml",
                         suivi=False, documents=None,
                         infos=[(HORLOGE, "Mardi et vendredi, 14 h – 17 h", None, None, False),
                                (TELEPHONE, "04 68 00 00 01", None, "Appeler", False),
                                (LIEU, "2 rue de l'Église", None, "Carte", False)])


def adresse_flux(th, etat="saisie"):
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Adresse du flux")
    s.add(t(26, 128, "Mairie de Fillols", 13, c.muted, 500))
    s.rect(16.5, 140.5, 379, 76, 12, None, c.accent if etat == "saisie" else c.faded, 2 if etat == "saisie" else 1)
    s.rect(28, 132, 120, 16, 0, c.bg)
    s.add(t(34, 145, "Adresse du flux", 12, c.accent if etat == "saisie" else c.muted, 500))
    adresse = ["https://exemple.fr/fillols.xml"] if etat != "echec" else ["https://exemple.fr/fillols"]
    for i, l in enumerate(adresse):
        s.add(t(32, 184 + 22 * i, l, 16, c.text))
    if etat == "saisie":
        s.rect(32 + 7.9 * len(adresse[-1]), 168, 2, 22, 0, c.accent)
    s.add(t(26, 240, "Un flux RSS ou Atom. L'appli le lit pour le tester", 12.5, c.muted))
    s.add(t(26, 258, "avant d'enregistrer l'adresse.", 12.5, c.muted))
    y = 288
    if etat == "echec":
        y = bandeau(s, y, ALERTE, ["Ce n'est pas un flux", "La page répond, mais ce n'est ni du RSS", "ni de l'Atom. Rien n'a été enregistré."], "")
    if etat == "test":
        s.rect(16, y, 380, 56, 16, c.accent)
        s.add(f'<circle cx="138" cy="{y + 28}" r="9" fill="none" stroke="{c.on}" stroke-opacity="0.4" stroke-width="2.5"/>')
        s.add(f'<path d="M138 {y + 19}a9 9 0 0 1 9 9" fill="none" stroke="{c.on}" stroke-width="2.5" stroke-linecap="round"/>')
        s.add(t(222, y + 33, "Test en cours…", 16, c.on, 500, "middle"))
    else:
        s.primary("Enregistrer et tester", y)
    s.rect(16.5, y + 68.5, 379, 51, 16, None, c.faded, 1)
    s.add(t(206, y + 99, "Rétablir l'adresse d'origine", 16, c.text, 500, "middle"))
    s.add(t(26, y + 146, "Adresse d'origine :", 12.5, c.muted))
    s.add(t(26, y + 164, "https://auborddulit.github.io/flux-conflent/fillols.xml", 12.5, c.muted))
    if etat == "reussi":
        s.rect(16, 808, 380, 52, 8, c.text)
        s.add(t(32, 839, "Adresse enregistrée : 14 annonces lues.", 14, c.bg))
    s.navpill()
    return s


def documents(th):
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Documents publiés")
    s.add(t(26, 128, "Mairie de Fillols · 56 documents", 13, c.muted, 500))
    docs = [("Affiche loto", "12 déc."), ("Pv conseil du 09 juin 2026", "18 déc."),
            ("Pv conseil du 21 avril 2026", "18 déc."), ("Pv conseil du 20 mars 2026", "18 déc."),
            ("Arrêté de circulation, fête du village", "18 déc."), ("La Fulla n° 31", "18 déc."),
            ("Pv conseil du 15 décembre 2025", "18 déc."), ("La Fulla n° 30", "18 déc."),
            ("Arrêté d'interdiction de brûlage", "18 déc."), ("Pv conseil du 26 septembre 2023", "18 déc."),
            ("La Fulla n° 29", "18 déc.")]
    lignes_carte(s, 140, [(FICHIER, n, "PDF · " + d, None, True) for n, d in docs], 64)
    s.rect(0, 860, W, 55, 0, c.bg)
    s.navpill()
    return s


def documents_nouveaux(th):
    """« Documents publiés » d'une commune, ouvert par la notification d'un document : il est en tête, marqué « Nouveau »."""
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Documents publiés")
    s.add(t(26, 128, "Mairie de Fillols · 57 documents", 13, c.muted, 500))
    s.section(160, "Nouveau · 2")
    y = lignes_documents(s, 172, [("La Fulla n° 32", "PDF · aujourd'hui", True),
                                  ("Pv conseil du 18 nov. 2025", "PDF · aujourd'hui", True)], 64)
    s.section(y + 28, "Tous les documents")
    docs = [("Affiche loto", "12 déc."), ("Pv conseil du 09 juin 2026", "18 nov."),
            ("Pv conseil du 21 avril 2026", "18 nov."), ("Pv conseil du 20 mars 2026", "18 nov."),
            ("Arrêté de circulation, fête du village", "18 nov."), ("La Fulla n° 31", "18 nov."),
            ("Pv conseil du 15 décembre 2025", "18 nov."), ("La Fulla n° 30", "18 nov.")]
    lignes_carte(s, y + 40, [(FICHIER, n, "PDF · " + d, None, True) for n, d in docs], 64)
    s.rect(0, 860, W, 55, 0, c.bg)
    s.navpill()
    return s


def annonce_disparue(th):
    """Une notification ou un lien mène à une annonce qui n'est plus sur le téléphone : on dit pourquoi, et on ramène au Fil."""
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Annonce")
    dessin(s, FICHIER, 182, 300, c.faded, 48, 1.6)
    s.add(t(206, 392, "Cette annonce n'est plus là", 18, c.text, 500, "middle"))
    s.add(t(206, 420, "Elle est trop ancienne,", 14, c.muted, 400, "middle"))
    s.add(t(206, 440, "ou elle a été retirée du site.", 14, c.muted, 400, "middle"))
    s.rect(32, 476, 348, 56, 16, c.accent)
    s.add(t(206, 510, "Revenir au Fil", 16, c.on, 500, "middle"))
    s.navpill()
    return s


def source_cc_sans_infos(th):
    return ecran_commune(th, "CC Conflent Canigó", "conflentcanigo.fr", "www.conflentcanigo.fr/blog-feed.xml",
                         notifs=False, infos=None, documents=None)


def accueil_aucune_source(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    dessin(s, MAIRIE, 178, 300, c.faded, 56, 1.4)
    s.add(t(206, 400, "Tu ne suis rien pour l'instant", 19, c.text, 500, "middle"))
    s.add(t(206, 428, "Choisis une commune ou une alerte à suivre.", 14, c.muted, 400, "middle"))
    s.rect(96, 456, 220, 52, 16, None, c.line, 1)
    s.add(t(206, 488, "Choisir une commune", 15, c.text, 500, "middle"))
    s.add(t(206, 838, "Appli non officielle : la source fait foi.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s



# ----- Étape 5 : notifications

def carte_autoriser(s, y):
    c = s.c
    s.rect(16, y, 380, 174, 16, c.card)
    s.add(f'<circle cx="50" cy="{y + 36}" r="18" fill="{c.soft}"/>')
    dessin(s, CLOCHE, 38, y + 24, c.softText)
    s.add(t(80, y + 32, "Une notification par", 15, c.text, 500))
    s.add(t(80, y + 51, "nouvelle annonce ?", 15, c.text, 500))
    s.add(t(32, y + 82, "L'appli regarde 4 fois par jour s'il y a du nouveau.", 13, c.muted))
    s.add(t(32, y + 100, "Les notifications se règlent dans Réglages,", 13, c.muted))
    s.add(t(32, y + 118, "commune par commune.", 13, c.muted))
    s.add(t(228, y + 154, "Non merci", 14, c.accent, 500, "middle"))
    s.rect(282, y + 132, 98, 36, 18, c.accent)
    s.add(t(331, y + 155, "Autoriser", 14, c.on, 500, "middle"))
    return y + 186


def accueil_autoriser(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118)
    y = carte_autoriser(s, 168)
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col.", "Pensez à faire des réserves."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"],
              nouveau=True, vignette=True, mairie=False)
    y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"],
              ["Vin chaud et artisans du village."])
    s.rect(0, 806, W, 109, 0, c.bg)
    s.add(t(206, 828, "Mis à jour aujourd'hui à 12 h", 12.5, c.muted, 400, "middle"))
    s.add(t(206, 848, "Appli non officielle : la source fait foi.", 12.5, c.muted, 400, "middle"))
    s.navpill()
    return s


def reglages_notifications(th, bloquees=False):
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("Réglages")
    y = 128
    s.section(y, "Communes et alertes")
    y += 12
    s.rect(16, y, 380, 68, 16, c.card)
    dessin(s, MAIRIE, 32, y + 22, c.text)
    s.add(t(68, y + 31, "Ce que tu suis", 16, c.text))
    s.add(t(68, y + 51, "Suivies : 3 · avec notifications : 2", 13, c.muted))
    dessin(s, CHEVRON, 360, y + 22, c.faded)
    s.add(t(26, y + 90, "Choisis ce que tu suis et ce qui te prévient.", 12.5, c.muted))
    y = 262
    s.section(y, "Notifications")
    y += 12
    if bloquees:
        y = bandeau(s, y, ALERTE, ["Notifications bloquées", "Le téléphone les bloque pour l'appli :", "rien ne peut te prévenir."], "Autoriser")
    s.rect(16, y, 380, 72, 16, c.card)
    dessin(s, HORLOGE, 32, y + 24, c.text)
    s.add(t(68, y + 31, "Mis à jour 4 fois par jour", 16, c.text))
    s.add(t(68, y + 51, "vers 8 h, 12 h, 18 h et 21 h", 13, c.muted))
    s.add(t(380, y + 41, "Actualiser", 15, c.accent, 500, "end"))
    s.add(t(26, y + 94, "Seulement avec du réseau. Dernière mise à jour :", 12.5, c.muted))
    s.add(t(26, y + 112, "aujourd'hui à 12 h.", 12.5, c.muted))
    y += 144
    s.section(y, "Apparence")
    s.rect(16, y + 12, 380, 234, 16, c.card)
    s.add(t(32, y + 44, "Thème", 16, c.text, 500))
    s.segmented(32, y + 56, 348, ["Système", "Clair", "Sombre"], 0)
    s.add(t(32, y + 118, "« Système » suit le mode clair ou sombre du téléphone.", 12.5, c.muted))
    s.add(t(32, y + 150, "Couleur d'accent", 16, c.text, 500))
    s.swatches(32, y + 182, 3)
    s.add(t(32, y + 232, "Prune", 12.5, c.muted))
    y += 276
    if y < 860:
        s.section(y, "Langue")
        s.rect(16, y + 12, 380, 92, 16, c.card)
        s.segmented(32, y + 24, 348, ["Système", "Français", "English"], 0)
    s.rect(0, 880, W, 35, 0, c.bg)
    s.navpill()
    return s


def sources(th):
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Communes et alertes")
    s.add(t(26, 124, "La cloche : une notification par nouvelle annonce.", 12.5, c.muted))
    s.add(t(26, 142, "Touche une source pour ses infos et son suivi.", 12.5, c.muted))
    groupes = [("Alertes", ALERTE, [("Vigilance météo", "Pas dans ton Fil", False, NUAGE), ("Feux de forêt", "Pas dans ton Fil", False, FLAMME),
                                    ("Crues de la Têt", "Pas dans ton Fil", False, VAGUE)]),
               ("Intercommunalité", MONTAGNE, [("CC Conflent Canigó", "Dans ton Fil", True)]),
               ("Mairies", MAIRIE, [("Catllar", "Dans ton Fil", False), ("Eus", "Pas dans ton Fil", False),
                                    ("Fillols", "Dans ton Fil", True), ("Prades", "Pas dans ton Fil", False),
                                    ("Ria-Sirach", "Pas dans ton Fil", False), ("Villefranche-de-Conflent", "Pas dans ton Fil", False)])]
    y = 172
    h = 60
    for titre, ic, lignes in groupes:
        s.section(y, titre)
        y += 12
        s.rect(16, y, 380, h * len(lignes), 16, c.card)
        for i, (nom, sous, on, *autre) in enumerate(lignes):
            yy = y + i * h
            if i:
                s.sep(yy)
            dessin(s, autre[0] if autre else ic, 32, yy + 18, c.text)
            s.add(t(68, yy + 27, nom, 16, c.text)); s.add(t(68, yy + 46, sous, 13, c.muted))
            s.add(f'<g transform="translate(0,{yy + 30 - 34}) translate(356,34) scale(0.9) translate(-356,-34)">')
            cloche(s, 356, 34, on)
            s.add('</g>')
        y += h * len(lignes) + 22
    s.rect(0, 880, W, 35, 0, c.bg)
    s.navpill()
    return s


def notification(s, y, titre, texte, entete=None, action=True, h=None, x=None):
    c = s.c
    x = x or (62 if entete else 32)
    lignes = len(texte)
    h = h or (58 + 19 * lignes + (40 if action else 0) + (30 if entete else 0))
    s.rect(12, y, 388, h, 22, c.card)
    yy = y + 16
    if entete:
        s.add(f'<circle cx="40" cy="{yy + 12}" r="13" fill="{c.accent}"/>')
        s.add(f'<g transform="translate(29,{yy + 1}) scale(0.46)" fill="none" stroke="{c.on}" stroke-width="3.6" stroke-linecap="round" stroke-linejoin="round">{MP}</g>')
        s.add(t(62, yy + 17, entete, 12.5, c.muted))
        yy += 36
    s.add(t(x, yy + 14, titre, 14.5, c.text, 500))
    yy += 34
    for l in texte:
        s.add(t(x, yy, l, 14, c.muted)); yy += 19
    if action:
        s.add(t(x, yy + 18, "Marquer comme lu", 14, c.accent, 500))
    return y + h + 4


def notifications(th):
    s = S(th); c = s.c
    s.rect(0, 0, W, H, 0, c.bg)
    s.statusbar()
    s.add(t(28, 92, "10:02", 44, c.text, 400))
    s.add(t(30, 122, "vendredi 18 décembre", 15, c.muted))
    y = 150
    y = notification(s, y, "Mairie de Fillols", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
                     entete="Mairie Poppins · Mairie de Fillols · maintenant")
    y = notification(s, y, "Mairie de Fillols", ["Loto du village, samedi 9 janvier"], x=62)
    y += 12
    y = notification(s, y, "CC Conflent Canigó", ["Médiathèque fermée pendant les fêtes,", "réouverture le 5 janvier"],
                     entete="Mairie Poppins · CC Conflent Canigó · 2 min")
    s.add(t(206, y + 34, "Toucher une notification ouvre l'annonce.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s

# ----- Étape 6 : crues de la Têt

# Couleurs des niveaux de vigilance (écart voulu avec le kit, qui n'a que le rouge de sens ; cahier § 5) : seul le
# contour du rond est en couleur, l'icône reste de la couleur du texte. Le niveau est toujours écrit en toutes lettres.
# Teintes plus soutenues en clair (un jaune vif ne se voit pas sur une carte claire), plus vives en sombre.
NIVEAUX = {"clair": dict(jaune="#D9A400", orange="#E8590C", rouge="#C62828"),
           "sombre": dict(jaune="#FFD600", orange="#FF7B00", rouge="#EF5350")}
for th in k.THEMES:
    k.THEMES[th].update(NIVEAUX[th])
RANG = {"rouge": 0, "orange": 1, "jaune": 2, None: 3}


def rond_niveau(s, ic, cx, cy, niveau, r=16):
    """Le rond d'une alerte : contour à la couleur du niveau (plus épais) ; sans niveau, un contour gris fin."""
    c = s.c
    if niveau:
        s.add(f'<circle cx="{cx}" cy="{cy}" r="{r - 1.25}" fill="none" stroke="{getattr(c, niveau)}" stroke-width="2.5"/>')
    else:
        s.add(f'<circle cx="{cx}" cy="{cy}" r="{r - 0.75}" fill="none" stroke="{c.faded}" stroke-width="1.5"/>')
    dessin(s, ic, cx - 10, cy - 10, c.text, 20)


def carte_alertes(s, y, lignes, a_jour="mis à jour à 18 h"):
    """« Alertes en cours » : une seule carte en tête du Fil, une ligne par alerte (chevron : ouvre l'écran de l'alerte),
    la plus forte en premier. Chaque ligne a son rond, au contour de la couleur du niveau. Orange ou rouge : la carte est bordée de
    cette couleur ; s'il n'y a que du jaune, pas de bord. À droite du titre, l'heure de la dernière mise à jour."""
    c = s.c; h = 60
    lignes = sorted(lignes, key=lambda l: RANG[l[3]])
    fort = lignes[0][3] in ("orange", "rouge")
    if fort:
        s.rect(16, y, 380, 40 + h * len(lignes), 16, c.card, getattr(c, lignes[0][3]), 2)
    else:
        s.rect(16, y, 380, 40 + h * len(lignes), 16, c.card)
    s.add(t(32, y + 26, "Alertes en cours", 13, c.text if fort else c.muted, 600))
    s.add(t(380, y + 26, a_jour, 12.5, c.muted, 400, "end"))
    yy = y + 36
    for i, (ic, titre, sous, niveau) in enumerate(lignes):
        if i:
            s.sep(yy)
        rond_niveau(s, ic, 48, yy + h / 2, niveau)
        s.add(t(76, yy + h / 2 - 3, titre, 15, c.text, 500)); s.add(t(76, yy + h / 2 + 16, sous, 13, c.muted))
        dessin(s, CHEVRON, 360, yy + h / 2 - 12, c.faded)
        yy += h
    return y + 40 + h * len(lignes) + 12


ALERTE_METEO = (NUAGE, "Vigilance jaune orages", "Demain · Météo-France", "jaune")
ALERTE_METEO_ROUGE = (NUAGE, "Vigilance rouge vent", "Aujourd'hui · Météo-France", "rouge")
ALERTE_FEUX = (FLAMME, "Massif du Conflent en orange", "Véhicules interdits sur les pistes · demain", "orange")
ALERTE_CRUES = (VAGUE, "Vigilance crues jaune sur la Têt", "Depuis aujourd'hui à 10 h · Vigicrues", "jaune")


def pied_accueil(s, heure="12 h"):
    c = s.c
    s.rect(0, 806, W, 109, 0, c.bg)
    s.add(t(206, 828, f"Mis à jour aujourd'hui à {heure}", 12.5, c.muted, 400, "middle"))
    s.add(t(206, 848, "Appli non officielle : la source fait foi.", 12.5, c.muted, 400, "middle"))
    s.navpill()


def accueil_alertes(th, lignes, hors_ligne=False):
    """Accueil avec la carte « Alertes en cours » ; « Tout » ne montre que les mairies et la CC."""
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, alertes=True)
    y = carte_alertes(s, 168, lignes, "mis à jour à 8 h 02" if hors_ligne else "mis à jour à 18 h")
    if hors_ligne:
        y = bandeau(s, y, HORS_LIGNE, ["Pas de connexion", "Dernière mise à jour :", "aujourd'hui à 8 h 02."])
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col.", "Pensez à faire des réserves."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"],
              nouveau=True, vignette=True, mairie=False)
    if len(lignes) == 1:
        y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"],
                  ["Vin chaud et artisans du village."])
    pied_accueil(s, "8 h 02" if hors_ligne else "18 h")
    return s


def accueil_filtre_alertes(th):
    """La puce « Alertes » choisie : la carte, puis les annonces des alertes."""
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, choisie=1, alertes=True)
    y = carte_alertes(s, 168, [ALERTE_FEUX, ALERTE_METEO_ROUGE])
    y = carte(s, y, "Vigilance météo", "Aujourd'hui, 16 h 47", ["Vigilance rouge vent · vendredi", "18 décembre"],
              ["Pyrénées-Orientales. Rouge de 14 h à minuit.", "Source : Météo-France, bulletin du 18/12…"],
              nouveau=True, mairie=False, icone=NUAGE)
    y = carte(s, y, "Feux de forêt", "Aujourd'hui, 17 h 47", ["Massif du Conflent : véhicules", "interdits sur les pistes demain"],
              ["Massif du Conflent, prévu le 19/12/2026.", "Risque élevé : véhicules à moteur interdits…"],
              nouveau=True, mairie=False, icone=FLAMME)
    pied_accueil(s, "18 h")
    return s


URGENCE = ["En cas d'urgence, suis FR-Alert et les consignes de la", "préfecture."]
A_JOUR = ["Mis à jour aujourd'hui à 12 h 02 (4 fois par jour)."] + URGENCE


def ecran_alerte(th, titre, cloche_active, en_cours, aides, liens, source, changements, adresse, fraicheur=None, forte=False):
    """Gabarit commun aux écrans d'alerte (crues, feux, météo) : En ce moment, précisions, liens et source,
    derniers changements, cette source. Le contour du rond est à la couleur du niveau (jaune, orange, rouge), sinon gris."""
    s = S(th); c = s.c
    fraicheur = fraicheur or A_JOUR
    s.statusbar(); entete_titre(s, titre)
    rangee_suivi(s, 112, True, cloche_active)
    d = 0
    if forte:
        # Alertes plus fortes : la phrase et le lien vers le réglage du téléphone, sous les deux pilules.
        s.add(t(26, 176, "Orange ou rouge : la notification s'affiche en haut de l'écran.", 12.5, c.muted))
        s.add(t(26, 200, "Régler dans le téléphone", 13.5, c.accent, 500))
        dessin(s, EXTERNE, 186, 187, c.accent, 16, 1.8)
        d = 52
    s.section(180 + d, "En ce moment")
    y = 192 + d
    hauteur = sum(76 + 18 * (len(d) - 1) for _, _, d, _ in en_cours)
    s.rect(16, y, 380, hauteur, 16, c.card)
    for i, (ic, ti, detail, niveau) in enumerate(en_cours):
        if i:
            s.sep(y)
        hl = 76 + 18 * (len(detail) - 1)
        rond_niveau(s, ic, 50, y + hl / 2, niveau, 18)
        s.add(t(80, y + 32, ti, 16, c.text, 500))
        for k, d in enumerate(detail):
            s.add(t(80, y + 51 + 18 * k, d, 13, c.muted))
        y += hl
    for lignes in list(aides) + [fraicheur]:
        for k, l in enumerate(lignes):
            s.add(t(26, y + 22 + 18 * k, l, 12.5, c.muted))
        y += 8 + 18 * len(lignes)
    y += 12
    y = lignes_carte(s, y, [(None, a, b, None, True) for a, b in liens], 64)
    for k, l in enumerate(source):
        s.add(t(26, y + 22 + 18 * k, l, 12.5, c.muted))
    y += 22 + 18 * len(source) + 18
    if changements:
        s.section(y, "Derniers changements")
        y = lignes_carte(s, y + 12, [(ic, a, b, None, True) for ic, a, b in changements], 60)
        y += 32
    avance(s, y, adresse)
    s.rect(0, 880, W, 35, 0, c.bg)
    s.navpill()
    return s


def source_crues(th, vigilance=True):
    return ecran_alerte(
        th, "Crues de la Têt", True,
        [(VAGUE, "Vigilance crues jaune", ["depuis aujourd'hui à 10 h"], "jaune") if vigilance else
         (VAGUE, "Pas de vigilance (vert)", ["retour au vert le 2 nov. à 16 h"], None),
         (VAGUE, "Hauteur à Marquixanes", ["1,42 m le 18/12 à 9 h 55" if vigilance else "0,31 m le 02/11 à 15 h 55"], None)],
        [], [("Voir sur Vigicrues", "vigicrues.gouv.fr")],
        ["Sources : © Vigicrues et Hub'Eau, Licence Ouverte."],
        ([(VAGUE, "Vigilance crues jaune", "Reçu aujourd'hui à 10 h 47")] if vigilance else []) +
        [(VAGUE, "Retour au vert", "Reçu le 2 nov. à 16 h 47"), (VAGUE, "Vigilance crues orange", "Reçu le 1 nov. à 10 h 47")],
        "auborddulit.github.io/flux-conflent/crues-tet.xml")


def source_feux(th, saison=True):
    if saison:
        en_cours = [(FLAMME, "Massif du Conflent en orange", ["Véhicules interdits sur les pistes · demain"], "orange"),
                    (FLAMME, "Danger de feux élevé", ["du 18 juil. au 19 juil. · Météo-France"], "orange")]
        aides = [["Risque élevé : véhicules à moteur interdits sur les", "pistes non revêtues du massif ; matériels pouvant",
                  "faire des étincelles de 6 h à 13 h seulement."]]
        changements = [(FLAMME, "Massif du Conflent en orange", "Pour le 18 juil. · reçu aujourd'hui à 17 h 47"),
                       (FLAMME, "Danger de feux élevé", "Pour le 18 juil. · reçu aujourd'hui à 17 h 47")]
    else:
        en_cours = [(FLAMME, "Rien à signaler", ["Ni danger élevé, ni massif fermé"], None)]
        aides = [["Hors saison, de mi-septembre à mai, les sources", "ne publient rien."]]
        changements = []
    return ecran_alerte(
        th, "Feux de forêt", True, en_cours, aides,
        [("Carte d'accès aux massifs", "risque-prevention-incendie.fr"), ("Météo des forêts", "meteofrance.com")],
        ["Sources : Météo-France et préfecture, Licence Ouverte."],
        changements, "auborddulit.github.io/flux-conflent/feux-66.xml")


def source_meteo(th, vigilance=True, inconnu=False, forte=False):
    """« Inconnu » : plus de 24 heures sans mise à jour réussie, l'appli n'écrit plus « Pas de vigilance »."""
    ancien = (NUAGE, "Vigilance jaune pluie-inondation", "Pour le 2 nov. · reçu le 1 nov. à 16 h 47")
    fraicheur = None
    if inconnu:
        en_cours = [(NUAGE, "Inconnu", ["Pas de mise à jour depuis hier à 18 h"], None)]
        changements = [ancien]
        fraicheur = URGENCE
    elif vigilance:
        en_cours = [(NUAGE, "Vigilance orange vent", ["Aujourd'hui · jaune de 6 h à 14 h, orange", "de 14 h à minuit"], "orange"),
                    (NUAGE, "Vigilance jaune vent", ["Demain · toute la journée"], "jaune"),
                    (NUAGE, "Vigilance jaune orages", ["Demain · de 15 h à 21 h 30"], "jaune")]
        changements = [(NUAGE, "Vigilance orange vent", "Pour le 18 déc. · reçu aujourd'hui à 16 h 47"),
                       (NUAGE, "Vigilance jaune orages", "Pour le 19 déc. · reçu aujourd'hui à 16 h 47"), ancien]
    else:
        en_cours = [(NUAGE, "Pas de vigilance", ["Ni aujourd'hui ni demain (vert)"], None)]
        changements = [ancien]
    return ecran_alerte(
        th, "Vigilance météo", True, en_cours, [], [("Voir sur Météo-France", "vigilance.meteofrance.fr")],
        ["Source : Météo-France, Licence Ouverte 2.0."],
        changements, "auborddulit.github.io/flux-conflent/vigilance-66.xml", fraicheur, forte)



# ----- Rubriques et notifications

def source_rubriques(th, cloche_active=True):
    """Le bas de l'écran de Fillols : les documents, « Me prévenir pour », « Avancé »."""
    return ecran_commune(th, "Mairie de Fillols", "fillols.fr", "auborddulit.github.io/flux-conflent/fillols.xml",
                         notifs=cloche_active, rubriques=RUBRIQUES_FILLOLS, defile=470)


def notifications_rubriques(th):
    s = S(th); c = s.c
    s.rect(0, 0, W, H, 0, c.bg)
    s.statusbar()
    s.add(t(28, 92, "18:04", 44, c.text, 400))
    s.add(t(30, 122, "vendredi 18 décembre", 15, c.muted))
    y = 150
    y = notification(s, y, "Conseil municipal", ["Pv conseil municipal du 15 décembre 2026"],
                     entete="Mairie Poppins · Mairie de Fillols · maintenant")
    y = notification(s, y, "L'agenda", ["Marché de Noël, dimanche 20 décembre"], x=62)
    y = notification(s, y, "Le bulletin", ["La Fulla n° 13"], x=62)
    s.add(t(206, y + 34, "Le titre dit la rubrique. Les arrêtés, coupés, ne préviennent pas.", 13, c.muted, 400, "middle"))
    s.navpill()
    return s


# ----- Onglets Fil, Agenda, Documents (guide du kit, § 6 : trois parties ou plus)

FIL = '<path d="M4 6.5h16M4 12h16M4 17.5h10"/>'
AGENDA = '<rect x="4" y="5.5" width="16" height="14.5" rx="2"/><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4"/>'


def onglets(s, actif, points=()):
    """Barre d'onglets du bas : une icône et un mot par onglet, l'onglet choisi sur une pastille.
    points : les onglets qui ont du nouveau depuis la dernière visite (un point d'accent sur l'icône)."""
    c = s.c
    s.rect(0, 812, W, 103, 0, c.card)
    for i, (ic, nom) in enumerate([(FIL, "Fil"), (AGENDA, "Agenda"), (FICHIER, "Documents")]):
        cx = 69 + i * 137
        if i == actif:
            s.rect(cx - 32, 826, 64, 32, 16, c.soft)
        dessin(s, ic, cx - 12, 830, c.softText if i == actif else c.text)
        if i in points:
            s.add(f'<circle cx="{cx + 13}" cy="832" r="5.5" fill="{c.accent}" stroke="{c.card}" stroke-width="2"/>')
        s.add(t(cx, 878, nom, 12.5, c.text, 600 if i == actif else 400, "middle"))
    s.navpill()


def titre_onglet(s, titre):
    """Agenda et Documents : le titre et la ⚙ (le nom de l'appli et le menu ⋮ restent sur le premier onglet)."""
    c = s.c
    s.add(t(20, 90, titre, 26, c.text, 500))
    s.rect(348, 56, 44, 44, 22, c.card)
    s.icon("gear", 358, 66, c.text)


def ligne_evenement(s, y, jour, mois, titre, sous, nouveau=False, chevron=False):
    c = s.c
    s.rect(32, y + 10, 44, 48, 10, c.soft)
    s.add(t(54, y + 32, jour, 17, c.softText, 600, "middle"))
    s.add(t(54, y + 49, mois, 11.5, c.softText, 500, "middle"))
    s.add(t(90, y + 30, titre, 15.5, c.text, 500))
    s.add(t(90, y + 49, sous, 13, c.muted))
    if nouveau:
        s.pill(278, y + 18, "Nouveau")
    if chevron or not nouveau:
        dessin(s, CHEVRON, 360, y + 22, c.faded)


def groupes_evenements(s, y, groupes, chevron=False):
    c = s.c
    for titre, lignes in groupes:
        s.section(y, titre)
        y += 12
        s.rect(16, y, 380, 68 * len(lignes), 16, c.card)
        for i, l in enumerate(lignes):
            if i:
                s.sep(y + 68 * i)
            ligne_evenement(s, y + 68 * i, *l, chevron=chevron)
        y += 68 * len(lignes) + 26
    return y


def fil_onglets(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, alertes=True)
    y = carte_alertes(s, 168, [ALERTE_METEO])
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"], mairie=False)
    y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"])
    s.rect(0, 800, W, 12, 0, c.bg)
    onglets(s, 0, points=(1, 2))
    return s


EVENEMENTS = [("Cette semaine", [("19", "déc.", "Concert de Noël à l'église", "Samedi 18 h · église, Fillols", True),
                                 ("20", "déc.", "Marché de Noël", "Dimanche · Prades", False)]),
              ("La semaine prochaine", [("26", "déc.", "Rifla del curs de català", "Samedi · Fillols", False)]),
              ("Plus tard", [("9", "janv.", "Vœux de l'équipe municipale", "Samedi · Fillols", False),
                             ("20", "janv.", "Conseil municipal", "Mercredi · Fillols · conseil municipal", False)])]


def agenda_onglet(th):
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Agenda")
    s.add(t(20, 118, "Les événements de tes communes, par date.", 13, c.muted))
    y = groupes_evenements(s, 148, EVENEMENTS)
    lignes_carte(s, y - 14, [(HORLOGE, "Voir les événements passés", "ceux des 3 derniers mois", None, True)], 64)
    onglets(s, 1, points=(2,))
    return s


def agenda_passes(th):
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Événements passés")
    s.add(t(26, 128, "Les 3 derniers mois, du plus récent au plus ancien.", 13, c.muted))
    groupes_evenements(s, 160, [("Décembre", [("15", "déc.", "Conseil municipal", "Mardi · Fillols · conseil municipal", False),
                                              ("6", "déc.", "Marché de Noël", "Dimanche · Fillols", False)]),
                                ("Novembre", [("11", "nov.", "Commémoration du 11 novembre", "Mercredi · Fillols", False)]),
                                ("Octobre", [("17", "oct.", "Journées nationales de l'architecture", "Samedi · Fillols", False),
                                             ("11", "oct.", "Vide-grenier", "Dimanche · Fillols", False)])])
    s.navpill()
    return s


def agenda_vide(th):
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Agenda")
    dessin(s, AGENDA, 182, 330, c.faded, 48, 1.6)
    s.add(t(206, 420, "Rien de prévu pour l'instant", 18, c.text, 500, "middle"))
    s.add(t(206, 448, "Les fêtes, sorties et séances du conseil", 14, c.muted, 400, "middle"))
    s.add(t(206, 468, "de tes communes viendront ici.", 14, c.muted, 400, "middle"))
    lignes_carte(s, 520, [(HORLOGE, "Voir les événements passés", "ceux des 3 derniers mois", None, True)], 64)
    onglets(s, 1)
    return s


def documents_onglet(th):
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Documents")
    s.add(t(20, 118, "Les documents de tes communes.", 13, c.muted))
    docs = [("Pv conseil municipal du 15 décembre", "Fillols · aujourd'hui"),
            ("La Fulla n° 32", "Fillols · aujourd'hui"),
            ("Arrêté de circulation, fête du village", "Fillols · aujourd'hui"),
            ("Programme des vacances de Noël", "CC Conflent Canigó · 12 déc."),
            ("Pv conseil municipal du 09 juin 2026", "Fillols · 18 nov."),
            ("Pv conseil municipal du 21 avril 2026", "Fillols · 18 nov."),
            ("La Fulla n° 31", "Fillols · 18 nov."),
            ("Pv conseil municipal du 20 mars 2026", "Fillols · 18 nov."),
            ("Fillols rapport sydeel 2024", "Fillols · 18 nov.")]
    y = lignes_carte(s, 140, [(FICHIER, n, d, None, True) for n, d in docs], 64)
    s.add(t(26, y + 22, "Un PDF se télécharge au toucher.", 12.5, c.muted))
    onglets(s, 2)
    return s


# ----- Onglet Documents : recherche, puces par type, années

LOUPE = '<circle cx="10.5" cy="10.5" r="6"/><path d="M15 15l5 5"/>'
EFFACER = '<path d="M7 7l10 10M17 7L7 17"/>'


def puces_types(s, y, choisie):
    c = s.c; x = 16
    for i, nom in enumerate(["Tous", "Conseil", "Actes", "Bulletins"]):
        w = len(nom) * 7.6 + 34
        if i == choisie:
            s.rect(x, y, w, 34, 10, c.soft)
            s.add(t(x + w / 2, y + 22, nom, 14, c.softText, 500, "middle"))
        else:
            s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.faded, 1)
            s.add(t(x + w / 2, y + 22, nom, 14, c.text, 400, "middle"))
        x += w + 8


def champ_recherche(s, y, texte=None):
    c = s.c
    s.rect(16, y, 380, 48, 24, c.card)
    dessin(s, LOUPE, 32, y + 12, c.muted)
    if texte:
        s.add(t(66, y + 30, texte, 15, c.text))
        dessin(s, EFFACER, 356, y + 12, c.muted)
    else:
        s.add(t(66, y + 30, "Chercher : budget, eau, cantine…", 15, c.muted))


def lignes_documents(s, y, lignes, h=60, lot8=False):
    """lignes : (titre, sous-titre, nouveau[, gardé]). « Nouveau » prend la place du chevron. Renvoie le bas de la carte.
    [lot8] : le chevron reste à côté de « Nouveau », et devient une coche quand le PDF est déjà sur le téléphone."""
    c = s.c
    s.rect(16, y, 380, h * len(lignes), 16, c.card)
    for i, l in enumerate(lignes):
        titre, sous, nouveau = l[:3]
        garde = len(l) > 3 and l[3]
        yy = y + i * h
        if i:
            s.sep(yy)
        dessin(s, FICHIER, 32, yy + h / 2 - 12, c.text)
        s.add(t(68, yy + h / 2 - 3, titre, 16, c.text)); s.add(t(68, yy + h / 2 + 17, sous, 13, c.muted))
        if lot8:
            if nouveau:
                s.pill(278, yy + h / 2 - 12, "Nouveau")
            dessin(s, COCHE if garde else CHEVRON, 360 if not garde else 358, yy + h / 2 - 12, c.accent if garde else c.faded, 24, 2.0 if garde else 1.8)
        elif nouveau:
            s.pill(290, yy + h / 2 - 14, "Nouveau")
        else:
            dessin(s, CHEVRON, 360, yy + h / 2 - 12, c.faded)
    return y + h * len(lignes)


def documents_annees(s, y, groupes, lot8=False):
    c = s.c
    for annee, lignes in groupes:
        s.section(y, annee)
        y = lignes_documents(s, y + 12, [(l[0], l[1], len(l) > 2 and l[2], len(l) > 3 and l[3]) for l in lignes], 60, lot8) + 28
    return y


def documents_complet(th, etat="type"):
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Documents")
    if etat == "type":
        champ_recherche(s, 112)
        puces_types(s, 172, 1)
        s.add(t(26, 232, "Conseil · 18 documents", 12.5, c.muted))
        y = documents_annees(s, 266, [
            ("2026", [("Pv conseil du 15 décembre 2026", "Fillols · 15 déc."),
                      ("Pv conseil du 09 juin 2026", "Fillols · 9 juin"),
                      ("Pv conseil du 21 avril 2026", "Fillols · 21 avril")]),
            ("2025", [("Pv conseil du 18 novembre 2025", "Fillols · 18 nov."),
                      ("Pv conseil du 23 septembre 2025", "Fillols · 23 sept.")]),
            ("Sans date", [("Ordre du jour du prochain conseil", "Fillols")])])
    elif etat == "nouveaux":
        champ_recherche(s, 112)
        puces_types(s, 172, 0)
        s.add(t(26, 232, "57 documents", 12.5, c.muted))
        y = documents_annees(s, 266, [
            ("Nouveau · 2", [("La Fulla n° 32", "Fillols", True),
                             ("Pv conseil du 18 nov. 2025", "Fillols · 18 nov. 2025", True)]),
            ("2026", [("Pv conseil du 15 décembre 2026", "Fillols · 15 déc."),
                      ("Programme des vacances de Noël", "CC Conflent Canigó · 12 déc."),
                      ("Pv conseil du 09 juin 2026", "Fillols · 9 juin"),
                      ("Pv conseil du 21 avril 2026", "Fillols · 21 avril")])])
        s.rect(0, 800, W, 12, 0, c.bg)
        y = None
    elif etat == "recherche":
        champ_recherche(s, 112, "fulla")
        puces_types(s, 172, 0)
        s.add(t(26, 232, "3 documents pour « fulla »", 12.5, c.muted))
        y = documents_annees(s, 266, [
            ("2026", [("La Fulla n° 32 · décembre 2026", "Fillols")]),
            ("Sans date", [("La Fulla n° 31", "Fillols"), ("La Fulla n° 30", "Fillols")])])
    else:
        champ_recherche(s, 112, "piscine")
        puces_types(s, 172, 0)
        dessin(s, LOUPE, 182, 300, c.faded, 48, 1.6)
        s.add(t(206, 390, "Aucun document pour « piscine »", 17, c.text, 500, "middle"))
        s.add(t(206, 416, "La recherche regarde les titres,", 14, c.muted, 400, "middle"))
        s.add(t(206, 436, "pas le contenu des PDF.", 14, c.muted, 400, "middle"))
        y = None
    if y:
        s.add(t(26, y - 6, "Un PDF se télécharge au toucher.", 12.5, c.muted))
    onglets(s, 2)
    return s


# ----- « Ta commune ? » et écran Sources (catalogue des flux)

COMMUNES = ["Arboussols", "Baillestavy", "Campôme", "Catllar", "Codalet", "Corneilla-de-Conflent", "Fillols",
            "Fontpédrouse", "Fuilla", "Joch", "Los Masos", "Marquixanes", "Nohèdes", "Nyer", "Oreilla", "Prades", "Py",
            "Ria-Sirach", "Villefranche-de-Conflent", "Vinça"]
COCHE = '<path d="M5 12.5l4.5 4.5L19 7.5"/>'


def champ(s, y, texte, aide):
    c = s.c
    s.rect(16, y, 380, 48, 24, c.card)
    dessin(s, LOUPE, 32, y + 12, c.muted)
    if texte:
        s.add(t(66, y + 30, texte, 15, c.text))
        s.add(f'<rect x="{68 + len(texte) * 7.6}" y="{y + 14}" width="1.6" height="20" fill="{c.accent}"/>')
        dessin(s, EFFACER, 356, y + 12, c.muted)
    else:
        s.add(t(66, y + 30, aide, 15, c.muted))


def ta_commune(th, recherche=None, hors_ligne=False, lot8=False):
    s = S(th); c = s.c
    s.statusbar()
    d = 0
    if lot8:
        # Lot 8 : l'écran dit ce qu'est l'appli ; rien n'est encore choisi.
        d = 14
        s.mp(186, 52, 40, c.text, 1.2)
        s.add(t(206, 130, "Ta commune ?", 24, c.text, 500, "middle"))
        s.add(t(206, 157, "Les annonces de ta mairie, de la CC Conflent Canigó", 13.5, c.muted, 400, "middle"))
        s.add(t(206, 176, "et les alertes, au même endroit. Tu peux choisir", 13.5, c.muted, 400, "middle"))
        s.add(t(206, 195, "plusieurs communes. Appli non officielle, sans compte.", 13.5, c.muted, 400, "middle"))
    else:
        s.mp(186, 60, 40, c.text, 1.2)
        s.add(t(206, 140, "Ta commune ?", 24, c.text, 500, "middle"))
        s.add(t(206, 168, "L'appli suivra sa mairie, la CC Conflent Canigó", 13.5, c.muted, 400, "middle"))
        s.add(t(206, 187, "et les alertes. Tu peux en choisir plusieurs.", 13.5, c.muted, 400, "middle"))
    champ(s, 208 + d, recherche, "Chercher une commune")
    choisies = set() if lot8 else {"Fillols", "Prades"}
    if hors_ligne:
        choisies = {"Fillols"}
        bandeau(s, 272, HORS_LIGNE, ["Pas de réseau", "La liste des communes est incomplète."])
        noms = ["Catllar", "Fillols"]
        y = 372
    elif recherche:
        noms = [n for n in COMMUNES if n.lower().startswith(recherche.lower())]
        s.add(t(26, 284, f"{len(noms)} communes", 13, c.muted))
        y = 296
    else:
        noms = COMMUNES[:9]
        y = 272 + d
    h = 52
    s.rect(16, y, 380, h * len(noms), 16, c.card)
    for i, n in enumerate(noms):
        yy = y + h * i
        if i:
            s.sep(yy, 32, 348)
        choisie = n in choisies
        s.add(t(32, yy + 32, n, 16, c.text, 500 if choisie else 400))
        if choisie:
            dessin(s, COCHE, 350, yy + 14, c.accent, 24, 2.2)
    s.rect(0, 712, W, 203, 0, c.bg)
    if lot8:
        s.add(t(206, 736, "Aucune commune choisie", 13.5, c.muted, 400, "middle"))
        s.add('<g opacity="0.38">'); s.primary("Suivre cette commune", 752); s.add('</g>')
    elif hors_ligne:
        s.add(t(206, 736, "Choisie : Fillols", 13.5, c.text, 500, "middle"))
        s.primary("Suivre cette commune", 752)
    else:
        s.add(t(206, 736, "Choisies : Fillols, Prades", 13.5, c.text, 500, "middle"))
        s.primary("Suivre ces 2 communes", 752)
    s.add(t(206, 846, "Passer pour l'instant", 15, c.accent, 500, "middle"))
    s.add(t(206, 872, "Tu pourras changer ce choix dans Réglages.", 12.5, c.muted, 400, "middle"))
    s.navpill()
    return s


def fil_sans_commune(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    y = 124
    s.rect(16, y, 380, 156, 16, c.card)
    s.add(f'<circle cx="50" cy="{y + 36}" r="18" fill="{c.soft}"/>')
    dessin(s, MAIRIE, 38, y + 24, c.softText)
    s.add(t(80, y + 32, "Aucune mairie suivie", 15, c.text, 500))
    s.add(t(80, y + 51, "pour l'instant", 15, c.text, 500))
    s.add(t(32, y + 82, "Choisis ta commune pour voir ici les annonces", 13, c.muted))
    s.add(t(32, y + 100, "de sa mairie.", 13, c.muted))
    s.rect(196, y + 114, 184, 36, 18, c.accent)
    s.add(t(288, y + 137, "Choisir une commune", 14, c.on, 500, "middle"))
    y = carte(s, y + 168, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"],
              ["Retour des horaires habituels le 5 janvier."], mairie=False)
    y = carte(s, y, "CC Conflent Canigó", "15 déc.", ["Collecte des sapins de Noël", "du 4 au 15 janvier"], mairie=False)
    s.add(t(206, 768, "Mis à jour aujourd'hui à 18 h", 12.5, c.muted, 400, "middle"))
    s.add(t(206, 788, "Appli non officielle : la source fait foi.", 12.5, c.muted, 400, "middle"))
    onglets(s, 0)
    return s


def ligne_source(s, yy, ic, nom, sous, suivi, h=60):
    """Une ligne de « Communes et alertes » (lot 4) : à droite, « Suivre », ou une coche si c'est déjà suivi ; les
    notifications se règlent sur l'écran de la commune. Un nom trop long ([nom] en liste) tient sur deux lignes."""
    c = s.c
    noms = nom if isinstance(nom, list) else [nom]
    hauteur_texte = 20 * len(noms) + (19 if sous else 0)
    haut = yy + (h - hauteur_texte) / 2
    dessin(s, ic, 32, yy + h / 2 - 12, c.text)
    for i, n in enumerate(noms):
        s.add(t(68, haut + 16 + 20 * i, n, 16, c.text))
    if sous:
        s.add(t(68, haut + 16 + 20 * len(noms) - 1, sous, 13, c.muted))
    milieu = yy + h / 2
    if suivi:
        s.add(f'<circle cx="358" cy="{milieu}" r="18" fill="{c.soft}"/>')
        dessin(s, COCHE, 348, milieu - 10, c.softText, 20, 2)
    else:
        w = len("Suivre") * 7.6 + 30
        s.rect(380 - w + 0.5, milieu - 17.5, w - 1, 35, 18, None, c.accent, 1)
        s.add(t(380 - w / 2, milieu + 5, "Suivre", 14, c.accent, 500, "middle"))


def groupes_sources(s, y, groupes, h=60):
    c = s.c
    for titre, lignes in groupes:
        s.section(y, titre)
        y += 12
        # Une ligne sans sous-titre est plus basse ; un nom sur deux lignes la fait grandir.
        hauteurs = [(h if l[2] else h - 8) + 20 * (len(l[1]) - 1 if isinstance(l[1], list) else 0) - (4 if isinstance(l[1], list) and not l[2] else 0) for l in lignes]
        s.rect(16, y, 380, sum(hauteurs), 16, c.card)
        yy = y
        for i, (l, hl) in enumerate(zip(lignes, hauteurs)):
            if i:
                s.sep(yy)
            ligne_source(s, yy, *l, h=hl)
            yy += hl
        y = yy + 22
    return y


TERRITOIRE = [(LIEU, ["Parc naturel régional", "des Pyrénées catalanes"], None, False),
              (LIEU, ["Office de tourisme", "Conflent Canigó"], None, False),
              (LIEU, ["Préfecture", "des Pyrénées-Orientales"], None, False),
              (LIEU, ["Département", "des Pyrénées-Orientales"], None, False)]
# « Ce que tu suis » en premier : alertes, communauté de communes et communes réunies, visibles dès l'ouverture.
SUIVIS = [(NUAGE, "Vigilance météo", "Avec notifications", True), (FLAMME, "Feux de forêt", "Avec notifications", True),
          (VAGUE, "Crues de la Têt", "Avec notifications", True), (MONTAGNE, "CC Conflent Canigó", "Avec notifications", True),
          (MAIRIE, "Fillols", "Avec notifications", True), (MAIRIE, "Prades", "Sans notifications", True)]
AUTRES = [(MAIRIE, n, None, False) for n in ["Arboussols", "Baillestavy", "Campôme", "Catllar", "Codalet", "Corneilla-de-Conflent"]]


def sources_communes(th, recherche=None, defile=False):
    s = S(th); c = s.c
    s.statusbar(); entete_titre(s, "Communes et alertes")
    if not defile:
        champ(s, 112, recherche, "Chercher une commune ou une alerte")
    if recherche:
        s.add(t(26, 190, "3 résultats", 13, c.muted))
        groupes_sources(s, 222, [("Ce que tu suis", [(MONTAGNE, "CC Conflent Canigó", "Avec notifications", True)]),
                                 ("Communes", [(MAIRIE, "Codalet", None, False),
                                               (MAIRIE, "Corneilla-de-Conflent", None, False)])])
    else:
        groupes_sources(s, 190 - (470 if defile else 0), [("Ce que tu suis", SUIVIS), ("Territoire", TERRITOIRE),
                                                          ("Autres communes · 20", AUTRES)])
        if defile:
            s.rect(0, 0, W, 104, 0, c.bg)
            s.statusbar(); entete_titre(s, "Communes et alertes")
    s.rect(0, 880, W, 35, 0, c.bg)
    s.navpill()
    return s


def fil_puce_commune(th):
    """Le Fil, puces défilées jusqu'au bout : la dernière, « + Commune », ouvre « Communes et alertes »."""
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, alertes=True, x0=-306)
    y = carte(s, 168, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"], mairie=False)
    y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"],
              ["Vin chaud et artisans du village."])
    s.add(t(206, 768, "Mis à jour aujourd'hui à 18 h", 12.5, c.muted, 400, "middle"))
    s.add(t(206, 788, "Appli non officielle : la source fait foi.", 12.5, c.muted, 400, "middle"))
    onglets(s, 0)
    return s


# ------------------------------------------------------------------ Lot 7 : tenir à 20 communes
BAS = '<path d="M6.5 9.5l5.5 5.5 5.5-5.5"/>'
HAUT = '<path d="M6.5 14.5l5.5-5.5 5.5 5.5"/>'


def puce_simple(s, x, y, nom, ic=None, choisie=False):
    c = s.c
    w = len(nom) * 8 + (40 if ic or choisie else 28) + 6
    if choisie:
        s.rect(x, y, w, 34, 10, c.soft)
        s.add(f'<path d="M{x + 14} {y + 17.5}l4 4 8-8" fill="none" stroke="{c.softText}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>')
        s.add(t(x + 32, y + 22, nom, 14, c.softText, 500))
    else:
        s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.faded, 1)
        if ic:
            dessin(s, ic, x + 10, y + 8, c.text, 18, 1.6)
        s.add(t(x + (34 if ic else 14), y + 22, nom, 14, c.text))
    return w


def puce_commune(s, x, y, choix=None, droite=False):
    """La puce « Commune » : un toucher ouvre la liste de tes communes ; le choix s'écrit dans la puce.
    [droite] : [x] est son bord droit."""
    c = s.c
    nom = choix or "Commune"
    w = len(nom) * 8.4 + 72
    if droite:
        x -= w
    if choix:
        s.rect(x, y, w, 34, 10, c.soft); coul = c.softText
    else:
        s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.faded, 1); coul = c.text
    dessin(s, MAIRIE, x + 10, y + 8, coul, 18, 1.6)
    s.add(t(x + 34, y + 22, nom, 14, coul, 500 if choix else 400))
    dessin(s, BAS, x + w - 28, y + 8, coul, 18, 1.8)
    return w


def puces_beaucoup(s, y, choix=None):
    """Le Fil quand on suit plus de 4 communes : « Tout · Alertes · Commune ▾ ». « Ajouter une commune » passe au
    bas de la liste que la puce ouvre (deux puces « Commune » côte à côte se confondraient)."""
    c = s.c
    x = 16
    x += puce_simple(s, x, y, "Tout", choisie=choix is None) + 8
    x += puce_simple(s, x, y, "Alertes", ALERTE) + 8
    puce_commune(s, x, y, choix)


def pied_fil(s, heure="12 h"):
    c = s.c
    s.rect(0, 800, W, 12, 0, c.bg)


def fil_beaucoup(th, choix=None):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces_beaucoup(s, 118, choix)
    y = 168
    if choix:
        y = carte(s, y, "Mairie de Prades", "Aujourd'hui, 9 h 40", ["Marché de Noël : rues fermées", "samedi 19 décembre"],
                  ["Stationnement interdit place de la", "République dès 6 h."], nouveau=True)
        y = carte(s, y, "Mairie de Prades", "16 déc.", ["Inscriptions au repas des aînés"], ["Jusqu'au 5 janvier, à l'accueil de la mairie."])
        y = carte(s, y, "Mairie de Prades", "12 déc.", ["Travaux avenue du Général-de-Gaulle"], ["Circulation alternée du 4 au 15 janvier."])
    else:
        y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
                  ["Travaux sur le réseau, route du Col."], nouveau=True)
        y = carte(s, y, "Mairie de Prades", "Aujourd'hui, 9 h 40", ["Marché de Noël : rues fermées", "samedi 19 décembre"], nouveau=True)
        y = carte(s, y, "Mairie de Vernet-les-Bains", "Hier", ["Thermes : reprise des cures", "le 1er février"])
        y = carte(s, y, "Mairie de Taurinya", "16 déc.", ["Ramassage des encombrants", "lundi 4 janvier"])
    pied_fil(s)
    onglets(s, 0)
    return s


SUIVIES_BEAUCOUP = [("Catllar", MAIRIE), ("Codalet", MAIRIE), ("Conflent Canigó", MONTAGNE), ("Fillols", MAIRIE), ("Prades", MAIRIE),
            ("Ria-Sirach", MAIRIE), ("Taurinya", MAIRIE), ("Vernet-les-Bains", MAIRIE)]


def choix_commune(th):
    """La liste ouverte par la puce « Commune » : « Toutes les communes », puis celles que tu suis, par ordre alphabétique."""
    s = fil_beaucoup(th); c = s.c
    s.add(f'<rect width="{W}" height="{H}" fill="#000000" fill-opacity="0.32"/>')
    haut = 262
    s.rect(0, haut, W, H - haut + 28, 28, c.card)
    s.rect(190, haut + 12, 32, 4, 2, c.faded)
    s.add(t(24, haut + 52, "Voir seulement", 17, c.text, 500))
    y = haut + 72
    lignes = [("Toutes les communes", None)] + SUIVIES_BEAUCOUP
    for i, (nom, ic) in enumerate(lignes):
        if ic:
            dessin(s, ic, 24, y + 15, c.text, 22, 1.6)
        s.add(t(60, y + 32, nom, 15.5, c.text, 500 if i == 0 else 400))
        if i == 0:
            dessin(s, COCHE, 364, y + 14, c.accent)
        y += 54
    s.sep(y + 2, 24, 364)
    dessin(s, PLUS, 24, y + 21, c.accent, 22, 1.8)
    s.add(t(60, y + 38, "Ajouter une commune", 15.5, c.accent, 500))
    s.navpill()
    return s


def agenda_commune(th):
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Agenda")
    s.add(t(20, 118, "Les événements de tes communes, par date.", 13, c.muted))
    puce_commune(s, 16, 134, "Prades")
    y = groupes_evenements(s, 196, [
        ("Cette semaine", [("19", "déc.", "Marché de Noël", "Samedi · Prades", True),
                           ("20", "déc.", "Concert de l'Avent", "Dimanche · église Saint-Pierre, Prades", False)]),
        ("Plus tard", [("9", "janv.", "Vœux de la municipalité", "Samedi · Prades", False),
                       ("14", "janv.", "Conseil municipal", "Jeudi · Prades · conseil municipal", False)])])
    lignes_carte(s, y - 14, [(HORLOGE, "Voir les événements passés", "ceux des 3 derniers mois", None, True)], 64)
    onglets(s, 1)
    return s


def documents_commune(th, choix=None):
    """L'onglet Documents avec la puce « Commune », à droite du nombre de documents : les puces des types restent toutes visibles."""
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Documents")
    champ_recherche(s, 112)
    puces_types(s, 172, 0)
    if choix:
        s.add(t(26, 243, "64 documents", 12.5, c.muted))
        puce_commune(s, 396, 222, choix, droite=True)
        documents_annees(s, 286, [
            ("2026", [("Conseil municipal du 10 déc. 2026", "Prades · 10 déc."),
                      ("Arrêté de circulation, marché de Noël", "Prades · 8 déc."),
                      ("Prades infos n° 48", "Prades"),
                      ("Conseil municipal du 15 oct. 2026", "Prades · 15 oct."),
                      ("Délibération : tarifs de la cantine", "Prades · 15 oct."),
                      ("Arrêté de voirie, rue du Palais", "Prades · 2 oct.")])])
    else:
        s.add(t(26, 243, "412 documents", 12.5, c.muted))
        puce_commune(s, 396, 222, None, droite=True)
        documents_annees(s, 286, [
            ("2026", [("Pv conseil du 15 décembre 2026", "Fillols · 15 déc."),
                      ("Conseil municipal du 10 déc. 2026", "Prades · 10 déc."),
                      ("Arrêté de circulation, marché de Noël", "Prades · 8 déc."),
                      ("Bulletin municipal de décembre", "Vernet-les-Bains"),
                      ("Délibérations du 3 décembre 2026", "Taurinya · 3 déc."),
                      ("Programme des vacances de Noël", "Conflent Canigó · 12 déc.")])])
    s.rect(0, 800, W, 12, 0, c.bg)
    onglets(s, 2)
    return s


def bandeau_muets(s, y, ouvert=False):
    """Un seul bandeau pour les sites qui ne répondent pas ; un toucher le déplie sur place."""
    c = s.c
    sites = [("Catllar", "Dernière mise à jour : hier à 18 h 04."),
             ("Prades", "Dernière mise à jour : aujourd'hui à 8 h 02."),
             ("Ria-Sirach", "Aucune annonce lue pour l'instant.")]
    h = 68 + (22 + 46 * len(sites) if ouvert else 0)
    s.rect(16, y, 380, h, 16, c.card)
    dessin(s, ALERTE, 32, y + 22, c.text)
    s.add(t(68, y + 30, "3 sites ne répondent pas", 14, c.text, 500))
    s.add(t(68, y + 49, "Catllar, Prades, Ria-Sirach", 13, c.muted))
    s.add(t(346, y + 39, "Réessayer", 14, c.accent, 500, "end"))
    dessin(s, HAUT if ouvert else BAS, 358, y + 22, c.faded)
    if ouvert:
        s.sep(y + 68)
        yy = y + 76
        for nom, quand in sites:
            s.add(t(68, yy + 20, nom, 14, c.text, 500))
            s.add(t(68, yy + 38, quand, 12.5, c.muted))
            yy += 46
    return y + h + 12


def fil_muets(th, ouvert=False):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces_beaucoup(s, 118)
    y = bandeau_muets(s, 168, ouvert)
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = carte(s, y, "Mairie de Vernet-les-Bains", "Hier", ["Thermes : reprise des cures", "le 1er février"])
    y = carte(s, y, "Mairie de Taurinya", "16 déc.", ["Ramassage des encombrants", "lundi 4 janvier"])
    y = carte(s, y, "Mairie de Codalet", "15 déc.", ["Vœux du maire samedi 9 janvier"])
    pied_fil(s)
    onglets(s, 0)
    return s


# ----- Lot 8 : finitions

def fil_lues(th):
    """Le titre d'une annonce déjà lue est un peu moins noir : ce qui reste à lire se repère d'un coup d'œil."""
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, alertes=True)
    y = carte(s, 168, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"],
              ["La boîte de retour reste ouverte."], mairie=False, lue=True)
    y = carte(s, y, "Mairie de Catllar", "Hier", ["Ramassage des encombrants,", "inscription avant vendredi"], nouveau=True)
    y = carte(s, y, "Mairie de Fillols", "16 déc.", ["Secrétariat fermé du 24 décembre", "au 2 janvier"],
              ["En cas d'urgence, appeler le maire."], lue=True)
    s.rect(0, 800, W, 12, 0, c.bg)
    onglets(s, 0)
    return s


def annonce_lot8(th):
    """Le nom de la mairie porte un chevron (il ouvre son écran) ; le texte passe de 15,5 à 16."""
    s = S(th); c = s.c
    s.statusbar(); entete_annonce(s)
    y = tete_annonce(s, "Mairie de Fillols", "vendredi 18 décembre", FILLOLS_TITRE, chevron=True) + 30
    y = paragraphes(s, y, ["Travaux sur le réseau, route du Col.", "Pensez à faire des réserves.", "",
                           "L'eau sera coupée dans tout le village,", "du haut de la rue de l'Église jusqu'au",
                           "lavoir. Elle peut être trouble au retour :", "laissez-la couler quelques minutes."], taille=16, pas=24) + 14
    lien_site(s, y)
    s.navpill()
    return s


def agenda_lot8(th):
    """« Nouveau » ne remplace plus le chevron : toutes les lignes ont l'air de se toucher."""
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Agenda")
    s.add(t(20, 118, "Les événements de tes communes, par date.", 13, c.muted))
    ev = [("Cette semaine", [("19", "déc.", "Concert de Noël", "Samedi · église, Fillols", True),
                             ("20", "déc.", "Marché de Noël", "Dimanche · Prades", False)]),
          ("La semaine prochaine", [("26", "déc.", "Rifla del curs de català", "Samedi · Fillols", True)]),
          ("Plus tard", [("9", "janv.", "Vœux de l'équipe municipale", "Samedi · Fillols", False),
                         ("20", "janv.", "Conseil municipal", "Mercredi · Fillols", False)])]
    y = groupes_evenements(s, 148, ev, chevron=True)
    lignes_carte(s, y - 14, [(HORLOGE, "Voir les événements passés", "ceux des 3 derniers mois", None, True)], 64)
    onglets(s, 1)
    return s


def documents_lot8(th):
    """Une coche à la place du chevron : le PDF est déjà sur le téléphone. La phrase d'aide monte en haut de la liste."""
    s = S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Documents")
    champ_recherche(s, 112)
    puces_types(s, 172, 0)
    s.add(t(26, 232, "57 documents", 12.5, c.muted))
    s.add(t(26, 256, "Un toucher télécharge le PDF. Coché : déjà téléchargé.", 12.5, c.muted))
    documents_annees(s, 290, [
        ("Nouveau · 2", [("La Fulla n° 32", "Fillols", True, True),
                         ("Pv conseil du 18 nov. 2025", "Fillols · 18 nov. 2025", True)]),
        ("2026", [("Pv conseil du 15 décembre 2026", "Fillols · 15 déc.", False, True),
                  ("Programme des vacances de Noël", "CC Conflent Canigó · 12 déc."),
                  ("Pv conseil du 09 juin 2026", "Fillols · 9 juin"),
                  ("Pv conseil du 21 avril 2026", "Fillols · 21 avril")])], lot8=True)
    s.rect(0, 800, W, 12, 0, c.bg)
    onglets(s, 2)
    return s


def commune_mot(th):
    """Notifications coupées : toucher un interrupteur grisé fait venir un mot en bas, avec « Allumer »."""
    return ecran_commune(th, "Mairie de Fillols", "fillols.fr", "auborddulit.github.io/flux-conflent/fillols.xml", notifs=False,
                         rubriques=RUBRIQUES_FILLOLS, defile=420, mot=("Notifications coupées pour Fillols.", "Allumer"))


# ----- Alertes plus fortes

def notification_forte(th):
    """Une vigilance orange ou rouge s'affiche en haut de l'écran dès qu'elle arrive, par-dessus ce qu'on regarde."""
    s = fil_onglets(th); c = s.c
    s.add(f'<rect x="0" y="0" width="{W}" height="{H}" fill="#000" opacity="{0.28 if th == "clair" else 0.45}"/>')
    s.rect(11, 43, 390, 166, 23, c.faded)
    notification(s, 44, "Vigilance météo", ["Vigilance orange vent", "Aujourd'hui, de 14 h à minuit"],
                 entete="Mairie Poppins · Vigilance météo · maintenant")
    return s


# ----- Mise à jour intégrée : une nouvelle version de l'appli

VERSION = '<path d="M12 4v10.5M7.5 10.5L12 15l4.5-4.5M5 19.5h14"/>'
NOUVEAUTES = [["Les événements de l'agenda ont leur heure,", "quand la mairie la donne."],
              ["Une nouvelle version de l'appli s'annonce", "dans ton Fil."],
              ["Correction : le PDF d'un arrêté s'ouvre du", "premier coup."]]


def carte_version(s, y):
    """Une carte de service du Fil, au gabarit de celle des notifications."""
    c = s.c
    s.rect(16, y, 380, 118, 16, c.card)
    s.add(f'<circle cx="50" cy="{y + 36}" r="18" fill="{c.soft}"/>')
    dessin(s, VERSION, 39, y + 25, c.softText, 22, 1.8)
    s.add(t(80, y + 32, "Nouvelle version de l'appli", 15, c.text, 500))
    s.add(t(80, y + 51, "0.1.64 · tu as la 0.1.62", 13, c.muted))
    s.add(t(262, y + 94, "Plus tard", 14, c.accent, 500, "middle"))
    s.rect(310, y + 71, 70, 36, 18, c.accent)
    s.add(t(345, y + 94, "Voir", 14, c.on, 500, "middle"))
    return y + 130


def fil_version(th):
    s = S(th); c = s.c
    s.statusbar(); entete_accueil(s)
    puces(s, 118, alertes=True)
    y = carte_alertes(s, 168, [ALERTE_METEO])
    y = carte_version(s, y)
    y = carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11 h 20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
              ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = carte(s, y, "CC Conflent Canigó", "Hier", ["Médiathèque fermée pendant les", "fêtes, réouverture le 5 janvier"], mairie=False)
    y = carte(s, y, "Mairie de Catllar", "16 déc.", ["Marché de Noël sur la place,", "dimanche 20 décembre"])
    s.rect(0, 800, W, 12, 0, c.bg)
    onglets(s, 0)
    return s


def nouvelle_version(th, etat="proposee"):
    """L'écran « Nouvelle version » : ce qui change, puis ce qu'on peut faire. Rien n'est téléchargé sans « Mettre à jour »."""
    s = S(th); c = s.c
    s.statusbar(); s.sub_header("Nouvelle version")
    s.mp(20, 118, 52, c.text, 1.1)
    s.add(t(88, 141, "Mairie Poppins 0.1.64", 18, c.text, 500))
    s.add(t(88, 162, "22 décembre · 2,4 Mo · tu as la 0.1.62", 13, c.muted))
    y = 208
    s.section(y, "Ce qui change")
    y += 12
    h = 24 + sum(22 * len(n) + 10 for n in NOUVEAUTES)
    s.rect(16, y, 380, h, 16, c.card)
    yy = y + 32
    for n in NOUVEAUTES:
        s.add(f'<circle cx="38" cy="{yy - 5}" r="2.5" fill="{c.accent}"/>')
        for l in n:
            s.add(t(52, yy, l, 15, c.text)); yy += 22
        yy += 10
    y += h + 24
    if etat == "proposee":
        s.add(t(26, y, "L'appli se télécharge sur GitHub, puis elle est contrôlée", 12.5, c.muted))
        s.add(t(26, y + 18, "avant l'installation. Tes communes et tes réglages restent.", 12.5, c.muted))
        bouton_principal(s, 724, "Mettre à jour")
        s.rect(16, 792, 184, 48, 16, None, c.line, 1)
        s.add(t(108, 821, "Plus tard", 14.5, c.text, 500, "middle"))
        s.rect(212, 792, 184, 48, 16, None, c.line, 1)
        s.add(t(304, 821, "Ignorer cette version", 14.5, c.text, 500, "middle"))
    elif etat == "telechargement":
        s.rect(16, y, 380, 86, 16, c.card)
        s.add(t(32, y + 32, "Téléchargement…", 15.5, c.text, 500))
        s.add(t(380, y + 32, "1,1 sur 2,4 Mo", 13, c.muted, 400, "end"))
        s.rect(32, y + 54, 348, 6, 3, c.line)
        s.rect(32, y + 54, 160, 6, 3, c.accent)
        s.add(t(26, y + 110, "À la fin, l'appli se ferme pour s'installer :", 12.5, c.muted))
        s.add(t(26, y + 128, "rouvre-la ensuite.", 12.5, c.muted))
        s.rect(16, 784, 380, 56, 16, None, c.line, 1)
        s.add(t(206, 817, "Annuler", 16, c.text, 500, "middle"))
    elif etat == "autorisation":
        s.rect(16, y, 380, 128, 16, c.soft)
        s.add(t(32, y + 32, "Android a besoin de ton accord", 15, c.softText, 500))
        s.add(t(32, y + 58, "Dans l'écran qui s'ouvre, autorise Mairie Poppins à", 13.5, c.softText))
        s.add(t(32, y + 77, "installer des applis, puis reviens ici.", 13.5, c.softText))
        s.add(t(32, y + 104, "Elle ne s'en sert que pour se mettre à jour.", 13.5, c.softText))
        bouton_principal(s, 724, "Ouvrir les réglages du téléphone")
        s.rect(16, 792, 380, 48, 16, None, c.line, 1)
        s.add(t(206, 821, "Plus tard", 14.5, c.text, 500, "middle"))
    elif etat == "refusee":
        s.rect(16, y, 380, 108, 16, c.card)
        dessin(s, ALERTE, 32, y + 18, c.err)
        s.add(t(68, y + 35, "Installation arrêtée", 15, c.text, 500))
        s.add(t(68, y + 60, "Le fichier reçu n'est pas celui attendu.", 13.5, c.muted))
        s.add(t(68, y + 79, "Il est effacé, et ton appli n'a pas changé.", 13.5, c.muted))
        bouton_principal(s, 724, "Réessayer")
        s.rect(16, 792, 380, 48, 16, None, c.line, 1)
        s.add(t(206, 821, "Plus tard", 14.5, c.text, 500, "middle"))
    s.navpill()
    return s


def reglages_version(th, obtainium=False):
    """Le bas de Réglages (la page a défilé) : la section « L'appli » avec ses mises à jour."""
    s = S(th); c = s.c
    y = 122
    s.section(y, "Apparence")
    s.rect(16, y + 12, 380, 234, 16, c.card)
    s.add(t(32, y + 44, "Thème", 16, c.text, 500))
    s.segmented(32, y + 56, 348, ["Système", "Clair", "Sombre"], 0)
    s.add(t(32, y + 118, "« Système » suit le mode clair ou sombre du téléphone.", 12.5, c.muted))
    s.add(t(32, y + 150, "Couleur d'accent", 16, c.text, 500))
    s.swatches(32, y + 182, 3)
    s.add(t(32, y + 232, "Prune", 12.5, c.muted))
    y = 394
    s.section(y, "Langue")
    s.rect(16, y + 12, 380, 92, 16, c.card)
    s.segmented(32, y + 24, 348, ["Système", "Français", "English"], 0)
    s.add(t(32, y + 88, "« Système » suit la langue du téléphone.", 12.5, c.muted))
    y = 526
    s.section(y, "L'appli")
    y += 12
    s.rect(16, y, 380, 200, 16, c.card)
    s.add(t(32, y + 32, "Mise à jour de l'appli", 16, c.text))
    s.add(t(32, y + 52, "Pas encore cherchée" if obtainium else "Tu as la dernière version", 13, c.muted))
    s.add(t(380, y + 42, "Rechercher", 15, c.accent, 500, "end"))
    s.sep(y + 72)
    s.add(t(32, y + 104, "Recherche automatique", 16, c.text))
    s.add(t(32, y + 124, "À l'ouverture, une fois par jour au plus", 13, c.muted))
    s.switch(328, y + 92, not obtainium)
    s.sep(y + 144)
    s.row(y + 144, 56, "À propos")
    y += 222
    aide = (["Installée avec Obtainium, qui s'occupe déjà des mises à jour."] if obtainium
            else ["Les nouvelles versions viennent de GitHub. Rien n'est", "téléchargé sans ton accord."])
    for l in aide:
        s.add(t(26, y, l, 12.5, c.muted)); y += 18
    s.add(t(206, 838, "Mairie Poppins 0.1.62 · AGPL-3.0", 12, c.muted, 400, "middle"))
    s.rect(0, 0, W, 108, 0, c.bg)
    s.statusbar(); s.sub_header("Réglages")
    s.navpill()
    return s


# ----- L'accompagnement de la première ouverture (99 à 103)

def tete_depart(s, etape, ic, titre, textes, retour=True):
    """Le haut d'une étape : où on en est (trois traits), une icône, une question, une phrase."""
    c = s.c
    s.statusbar()
    if retour:
        s.icon("back", 20, 50, c.text)
    for i in range(3):
        s.rect(146 + i * 42, 60, 36, 4, 2, c.accent if i < etape else c.line)
    s.add(t(388, 67, f"{etape} sur 3", 12.5, c.muted, 400, "end"))
    if ic is None:
        s.mp(182, 88, 48, c.text, 1.1)
    else:
        s.add(f'<circle cx="206" cy="112" r="26" fill="{c.soft}"/>')
        dessin(s, ic, 192, 98, c.softText, 28)
    s.add(t(206, 172, titre, 24, c.text, 500, "middle"))
    for i, l in enumerate(textes):
        s.add(t(206, 199 + i * 19, l, 13.5, c.muted, 400, "middle"))


def pied_depart(s, principal, second=None, aide=None):
    c = s.c
    s.primary(principal, 752)
    if second:
        s.add(t(206, 846, second, 15, c.accent, 500, "middle"))
    if aide:
        s.add(t(206, 872, aide, 12.5, c.muted, 400, "middle"))
    s.navpill()


def depart_commune(th):
    s = S(th); c = s.c
    tete_depart(s, 1, None, "Ta commune ?", ["Les annonces de ta mairie, de la CC Conflent Canigó", "et les alertes, au même endroit. Tu peux choisir",
                                              "plusieurs communes. Appli non officielle, sans compte."], retour=False)
    champ(s, 256, None, "Chercher une commune")
    y, h = 328, 52
    noms = COMMUNES[:7]
    s.rect(16, y, 380, h * len(noms), 16, c.card)
    for i, n in enumerate(noms):
        yy = y + h * i
        if i:
            s.sep(yy, 32, 348)
        s.add(t(32, yy + 32, n, 16, c.text, 500 if n == "Fillols" else 400))
        if n == "Fillols":
            dessin(s, COCHE, 350, yy + 14, c.accent, 24, 2.2)
    s.rect(0, 704, W, 211, 0, c.bg)
    s.add(t(206, 734, "Choisie : Fillols", 13.5, c.text, 500, "middle"))
    pied_depart(s, "Continuer", "Passer pour l'instant", "Tu pourras changer ces choix dans Réglages.")
    return s


ALERTES_DEPART = [(NUAGE, "Vigilance météo", ["Vent, orages, neige… dans le département"], True),
                  (VAGUE, "Crues de la Têt", ["Vigilance et hauteur d'eau à Marquixanes"], True),
                  (FLAMME, "Feux de forêt", ["L'été : danger du jour et accès au massif", "du Conflent"], False)]


def depart_alertes(th):
    s = S(th); c = s.c
    tete_depart(s, 2, ALERTE, "Quelles alertes ?", ["Elles s'affichent en haut du Fil dès qu'il se passe", "quelque chose. Éteins celles qui ne te servent pas."])
    y0 = y = 248
    hauteurs = [76, 76, 92]
    s.rect(16, y0, 380, sum(hauteurs), 16, c.card)
    for (ic, nom, sous, oui), h in zip(ALERTES_DEPART, hauteurs):
        if y > y0:
            s.sep(y)
        dessin(s, ic, 32, y + h / 2 - 12, c.text)
        base = y + h / 2 - 5 - (len(sous) - 1) * 8
        s.add(t(72, base, nom, 16, c.text))
        for i, l in enumerate(sous):
            s.add(t(72, base + 20 + i * 17, l, 12.5, c.muted))
        s.switch(332, y + h / 2 - 16, oui)
        y += h
    y += 26
    for l in ["L'appli regarde 4 fois par jour : elle ne remplace pas", "FR-Alert ni les consignes de la préfecture."]:
        s.add(t(26, y, l, 12.5, c.muted)); y += 18
    pied_depart(s, "Continuer")
    return s


def depart_notifications(th, deja=False):
    s = S(th); c = s.c
    tete_depart(s, 3, CLOCHE, "Te prévenir ?", ["Une notification pour chaque nouvelle annonce", "et chaque alerte, même quand l'appli est fermée."])
    lignes = [(HORLOGE, "Quatre fois par jour", "Vers 8 h, 12 h, 18 h et 21 h, avec du réseau"),
              (MAIRIE, "Commune par commune", "Tu peux en couper une dans Réglages"),
              (CLOCHE_COUPEE, "Rien pour les anciennes annonces", "Seulement ce qui arrive à partir de maintenant")]
    y, h = 248, 72
    s.rect(16, y, 380, h * 3, 16, c.card)
    for i, (ic, titre, sous) in enumerate(lignes):
        yy = y + h * i
        if i:
            s.sep(yy)
        dessin(s, ic, 32, yy + 24, c.text)
        s.add(t(72, yy + 31, titre, 16, c.text))
        s.add(t(72, yy + 51, sous, 12.5, c.muted))
    if deja:
        s.rect(16, y + h * 3 + 16, 380, 52, 16, c.soft)
        dessin(s, COCHE, 32, y + h * 3 + 30, c.softText, 24, 2.2)
        s.add(t(68, y + h * 3 + 47, "Les notifications sont déjà autorisées.", 14, c.softText, 500))
        pied_depart(s, "Terminer")
    else:
        pied_depart(s, "Autoriser les notifications", "Pas maintenant", "Android te demandera de confirmer.")
    return s


def reglages_depart(th):
    """Le bas de Réglages : la ligne qui rouvre l'accompagnement."""
    s = S(th); c = s.c
    y = 122
    s.section(y, "Langue")
    s.rect(16, y + 12, 380, 92, 16, c.card)
    s.segmented(32, y + 24, 348, ["Système", "Français", "English"], 0)
    s.add(t(32, y + 88, "« Système » suit la langue du téléphone.", 12.5, c.muted))
    y = 254
    s.section(y, "L'appli")
    y += 12
    s.rect(16, y, 380, 272, 16, c.card)
    s.add(t(32, y + 32, "Mise à jour de l'appli", 16, c.text))
    s.add(t(32, y + 52, "Tu as la dernière version", 13, c.muted))
    s.add(t(380, y + 42, "Rechercher", 15, c.accent, 500, "end"))
    s.sep(y + 72)
    s.add(t(32, y + 104, "Recherche automatique", 16, c.text))
    s.add(t(32, y + 124, "À l'ouverture, une fois par jour au plus", 13, c.muted))
    s.switch(328, y + 92)
    s.sep(y + 144)
    s.row(y + 144, 72, "Revoir les premiers réglages", "Commune, alertes, notifications")
    s.sep(y + 216)
    s.row(y + 216, 56, "À propos")
    y += 294
    for l in ["Les nouvelles versions viennent de GitHub. Rien n'est", "téléchargé sans ton accord."]:
        s.add(t(26, y, l, 12.5, c.muted)); y += 18
    s.add(t(206, y + 16, "Mairie Poppins 0.1.64 · AGPL-3.0", 12, c.muted, 400, "middle"))
    s.statusbar(); s.sub_header("Réglages")
    s.navpill()
    return s


def main():
    os.makedirs(OUT, exist_ok=True)
    ecrans = [("05-accueil-vide", accueil_vide), ("06-accueil-menu", accueil_menu), ("07-reglages-etape1", reglages),
              ("08-a-propos", apropos), ("09-a-propos-bibliotheques", lambda th: apropos(th, True)),
              ("10-quoi-de-neuf", quoi_de_neuf),
              ("11-accueil-annonces", accueil_annonces),
              ("12-accueil-hors-ligne", lambda th: accueil_annonces(th, "hors-ligne")),
              ("13-accueil-site-muet", lambda th: accueil_annonces(th, "site")),
              ("14-premiere-verification", premiere_verification),
              ("15-premiere-hors-ligne", lambda th: premiere_verification(th, True)),
              ("16-annonce-chargement", lambda th: annonce_fillols(th, "chargement")),
              ("17-annonce-hors-ligne", lambda th: annonce_fillols(th, "hors-ligne")),
              ("18-annonce-illisible", lambda th: annonce_fillols(th, "illisible")),
              ("19-annonce-cc-debut", annonce_cc),
              ("20-annonce-pdf", annonce_pdf),
              ("21-annonce-sans-lecteur-pdf", lambda th: annonce_pdf(th, True)),
              ("22-reglages-sources", reglages_sources),
              ("23-source", source_fillols),
              ("24-adresse-flux", adresse_flux),
              ("25-adresse-flux-echec", lambda th: adresse_flux(th, "echec")),
              ("26-adresse-flux-reussi", lambda th: adresse_flux(th, "reussi")),
              ("27-documents", documents),
              ("28-source-sans-infos", source_cc_sans_infos),
              ("29-accueil-aucune-source", accueil_aucune_source),
              ("30-accueil-autoriser-notifications", accueil_autoriser),
              ("31-reglages-notifications", reglages_notifications),
              ("32-reglages-notifications-bloquees", lambda th: reglages_notifications(th, True)),
              ("33-notifications", notifications),
              ("34-sources", sources),
              ("35-accueil-crues", lambda th: accueil_alertes(th, [ALERTE_CRUES])),
              ("36-source-crues", source_crues),
              ("37-source-crues-vert", lambda th: source_crues(th, False)),
              ("38-accueil-feux", lambda th: accueil_alertes(th, [ALERTE_FEUX])),
              ("39-source-feux", source_feux),
              ("40-source-feux-hors-saison", lambda th: source_feux(th, False)),
              ("41-accueil-meteo", lambda th: accueil_alertes(th, [ALERTE_METEO])),
              ("42-source-meteo", source_meteo),
              ("43-source-meteo-vert", lambda th: source_meteo(th, False)),
              ("64-source-meteo-inconnu", lambda th: source_meteo(th, inconnu=True)),
              ("44-accueil-alertes", lambda th: accueil_alertes(th, [ALERTE_FEUX, ALERTE_METEO, ALERTE_CRUES], hors_ligne=True)),
              ("45-accueil-filtre-alertes", accueil_filtre_alertes),
              ("46-source-rubriques", source_rubriques),
              ("47-source-rubriques-cloche-coupee", lambda th: source_rubriques(th, False)),
              ("48-notifications-rubriques", notifications_rubriques),
              ("49-fil", fil_onglets),
              ("50-agenda", agenda_onglet),
              ("51-agenda-passes", agenda_passes),
              ("52-agenda-vide", agenda_vide),
              ("53-documents-onglet", documents_onglet),
              ("54-documents-type", documents_complet),
              ("55-documents-recherche", lambda th: documents_complet(th, "recherche")),
              ("56-documents-aucun", lambda th: documents_complet(th, "aucun")),
              ("57-ta-commune", ta_commune),
              ("58-ta-commune-recherche", lambda th: ta_commune(th, "vi")),
              ("59-fil-sans-commune", fil_sans_commune),
              ("60-sources-communes", sources_communes),
              ("61-sources-recherche", lambda th: sources_communes(th, "co")),
              ("62-sources-communes-defile", lambda th: sources_communes(th, defile=True)),
              ("63-ta-commune-hors-ligne", lambda th: ta_commune(th, hors_ligne=True)),
              ("65-fil-puce-commune", fil_puce_commune),
              ("66-source-pas-suivie", source_pas_suivie),
              ("67-documents-nouveaux", documents_nouveaux),
              ("68-annonce-disparue", annonce_disparue),
              ("69-documents-onglet-nouveaux", lambda th: documents_complet(th, "nouveaux")),
              ("70-evenement", evenement),
              ("71-evenement-heure", lambda th: evenement(th, True)),
              ("72-image-en-grand", image_en_grand),
              ("73-image-chargement", lambda th: image_en_grand(th, "chargement")),
              ("74-image-hors-ligne", lambda th: image_en_grand(th, "hors-ligne")),
              ("75-annonce-texte-entier", lambda th: annonce_fillols(th, "entier")),
              ("76-fil-puce-commune", fil_beaucoup),
              ("77-choix-commune", choix_commune),
              ("78-fil-une-commune", lambda th: fil_beaucoup(th, "Prades")),
              ("79-agenda-commune", agenda_commune),
              ("80-documents-puce-commune", documents_commune),
              ("81-documents-une-commune", lambda th: documents_commune(th, "Prades")),
              ("82-fil-sites-muets", fil_muets),
              ("83-fil-sites-muets-deplie", lambda th: fil_muets(th, True)),
              ("84-fil-annonces-lues", fil_lues), ("85-annonce-chevron", annonce_lot8),
              ("86-agenda-nouveau-chevron", agenda_lot8), ("87-documents-pdf-garde", documents_lot8),
              ("88-ta-commune-accueil", lambda th: ta_commune(th, lot8=True)),
              ("89-commune-notifications-coupees", commune_mot),
              ("90-alerte-notification-forte", lambda th: source_meteo(th, forte=True)),
              ("91-notification-en-haut", notification_forte),
              ("92-fil-nouvelle-version", fil_version),
              ("93-nouvelle-version", nouvelle_version),
              ("94-nouvelle-version-telechargement", lambda th: nouvelle_version(th, "telechargement")),
              ("95-nouvelle-version-autorisation", lambda th: nouvelle_version(th, "autorisation")),
              ("96-nouvelle-version-refusee", lambda th: nouvelle_version(th, "refusee")),
              ("97-reglages-version", reglages_version),
              ("98-reglages-version-obtainium", lambda th: reglages_version(th, True)),
              ("99-depart-commune", depart_commune),
              ("100-depart-alertes", depart_alertes),
              ("101-depart-notifications", depart_notifications),
              ("102-reglages-revoir", reglages_depart),
              ("103-depart-notifications-deja", lambda th: depart_notifications(th, True))]
    for nom, fn in ecrans:
        for th in k.THEMES:
            open(f"{OUT}/{nom}-{th}.svg", "w").write(fn(th).svg())
    print("ok")


if __name__ == "__main__":
    main()
