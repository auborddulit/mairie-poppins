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
for th in k.THEMES:
    k.THEMES[th].update(PRUNE[th])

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
    s.add(t(216, 138, "Vérifier maintenant", 15, c.faded))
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
    s.rect(16, y, 380, 76, 16, c.soft)
    s.add(t(32, y + 28, "Appli non officielle", 15, c.softText, 500))
    s.add(t(32, y + 48, "Liée à aucune mairie ni communauté de communes.", 13, c.softText))
    s.add(t(32, y + 65, "Elle lit ce qu'elles publient : la source fait foi.", 13, c.softText))
    y = 340
    s.rect(16, y, 380, 112, 16, c.card)
    s.row(y, 56, "Version", value="0.1.12", chevron=False)
    s.sep(y + 56)
    s.row(y + 56, 56, "Quoi de neuf")
    y = 476
    s.section(y, "Ce que l'appli envoie sur Internet")
    s.rect(16, y + 12, 380, 56, 16, c.card)
    s.add(t(32, y + 46, "Rien : l'appli n'a pas accès à Internet.", 15, c.text))
    y = 556
    if not ouvert:
        s.rect(16, y, 380, 224, 16, c.card)
        s.row(y, 56, "Licence", value="AGPL-3.0")
        s.sep(y + 56)
        s.row(y + 56, 56, "Code source", value="GitHub")
        s.sep(y + 112)
        s.row(y + 112, 56, "Auteur", value="auborddulit", chevron=False)
        s.sep(y + 168)
        s.row(y + 168, 56, "Bibliothèques", value="6")
        s.add(t(206, 812, "Icône au trait dans le style Arcticons · CC BY-SA 4.0", 12, c.muted, 400, "middle"))
        s.add(t(206, 830, "Police Outfit · SIL Open Font License", 12, c.muted, 400, "middle"))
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


def main():
    os.makedirs(OUT, exist_ok=True)
    ecrans = [("05-accueil-vide", accueil_vide), ("06-accueil-menu", accueil_menu), ("07-reglages-etape1", reglages),
              ("08-a-propos", apropos), ("09-a-propos-bibliotheques", lambda th: apropos(th, True)),
              ("10-quoi-de-neuf", quoi_de_neuf)]
    for nom, fn in ecrans:
        for th in k.THEMES:
            open(f"{OUT}/{nom}-{th}.svg", "w").write(fn(th).svg())
    print("ok")


main()
