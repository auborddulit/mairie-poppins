"""Maquettes des propositions de docs/analyse-navigation.md (pas encore validées).

    python3 -I outils/propositions.py            # écrit docs/propositions/*.svg
    python3 -I outils/propositions.py --apercu DOSSIER

Elles réutilisent les dessins de outils/maquettes.py. Une proposition validée passe ensuite dans maquettes.py.
"""
import importlib.util, os, sys
sys.dont_write_bytecode = True
ICI = os.path.dirname(os.path.abspath(__file__))
# outils/maquettes.py importe lui-même le « maquettes » du kit : on le charge sous un autre nom.
_spec = importlib.util.spec_from_file_location("maquettes_appli", os.path.join(ICI, "maquettes.py"))
m = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(m)

t, W = m.t, m.W
OUT = sys.argv[sys.argv.index("--apercu") + 1] if "--apercu" in sys.argv else os.path.join(ICI, "..", "docs", "propositions")

FIL = '<path d="M4 6.5h16M4 12h16M4 17.5h10"/>'
AGENDA = '<rect x="4" y="5.5" width="16" height="14.5" rx="2"/><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4"/>'
DOCS = m.FICHIER
LOUPE = '<circle cx="10.5" cy="10.5" r="6"/><path d="M15 15l5 5"/>'


def onglets(s, actif):
    """Barre d'onglets du bas (guide § 6 : 3 parties ou plus), une icône et un mot par onglet."""
    c = s.c
    s.rect(0, 812, W, 103, 0, c.card)
    for i, (ic, nom) in enumerate([(FIL, "Fil"), (AGENDA, "Agenda"), (DOCS, "Documents")]):
        cx = 69 + i * 137
        if i == actif:
            s.rect(cx - 32, 826, 64, 32, 16, c.soft)
        m.dessin(s, ic, cx - 12, 830, c.softText if i == actif else c.text)
        s.add(t(cx, 878, nom, 12.5, c.text, 600 if i == actif else 400, "middle"))
    s.navpill()


def titre_onglet(s, titre):
    c = s.c
    s.add(t(20, 90, titre, 26, c.text, 500))
    s.rect(348, 56, 44, 44, 22, c.card)
    s.icon("gear", 358, 66, c.text)


def puces_simples(s, y, noms, choisie=0):
    c = s.c; x = 16
    for i, nom in enumerate(noms):
        w = len(nom) * 8 + 34
        if i == choisie:
            s.rect(x, y, w, 34, 10, c.soft)
            s.add(t(x + w / 2, y + 22, nom, 14, c.softText, 500, "middle"))
        else:
            s.rect(x + 0.5, y + 0.5, w - 1, 33, 10, None, c.faded, 1)
            s.add(t(x + w / 2, y + 22, nom, 14, c.text, 400, "middle"))
        x += w + 8


def fil(th):
    s = m.S(th); c = s.c
    s.statusbar(); m.entete_accueil(s)
    puces_simples(s, 118, ["Tout", "Fillols", "CC Conflent Canigó", "Alertes"])
    y = m.carte_alertes(s, 168, [m.ALERTE_METEO])
    y = m.carte(s, y, "Mairie de Fillols", "Aujourd'hui, 11:20", ["Coupure d'eau mardi 22 décembre,", "de 9 h à 12 h"],
                ["Travaux sur le réseau, route du Col."], nouveau=True)
    y = m.carte(s, y, "CC Conflent Canigó", "Hier", ["Achats groupés de bois et de", "granulés pour l'hiver"], nouveau=True, mairie=False)
    # Ce qui n'est pas une annonce : résumé en une carte, qui mène aux onglets
    s.section(y + 8, "Aussi cette semaine")
    y = m.lignes_carte(s, y + 20, [(AGENDA, "3 événements à l'agenda", "Fillols, Prades et Catllar", None, True),
                                   (DOCS, "5 nouveaux documents", "Compte rendu du conseil du 15 déc. et 4 autres", None, True)], 64)
    onglets(s, 0)
    return s


def ligne_evenement(s, y, jour, mois, titre, ou):
    c = s.c
    s.rect(32, y + 10, 44, 48, 10, c.soft)
    s.add(t(54, y + 32, jour, 17, c.softText, 600, "middle"))
    s.add(t(54, y + 49, mois, 11.5, c.softText, 500, "middle"))
    s.add(t(90, y + 30, titre, 15.5, c.text, 500))
    s.add(t(90, y + 49, ou, 13, c.muted))
    m.dessin(s, m.CHEVRON, 360, y + 22, c.faded)


def agenda(th):
    s = m.S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Agenda")
    puces_simples(s, 118, ["Mes communes", "Tout le Conflent"])
    y = 172
    groupes = [("Cette semaine", [("19", "déc.", "Marché de Noël", "Catllar · place de la Mairie"),
                                  ("20", "déc.", "Concert de la chorale", "Prades · église Saint-Pierre")]),
               ("La semaine prochaine", [("26", "déc.", "Rifla del curs de català", "Fillols · salle des fêtes"),
                                         ("27", "déc.", "Balade nature au Canigó", "Fillols · Parc naturel")]),
               ("Plus tard", [("9", "janv.", "Loto de l'association", "Fillols · salle des fêtes")])]
    for titre, lignes in groupes:
        s.section(y, titre)
        y += 12
        s.rect(16, y, 380, 68 * len(lignes), 16, c.card)
        for i, l in enumerate(lignes):
            if i:
                s.sep(y + 68 * i)
            ligne_evenement(s, y + 68 * i, *l)
        y += 68 * len(lignes) + 26
    s.add(t(26, y - 4, "Rangé par date de l'événement. Ce qui est passé", 12.5, c.muted))
    s.add(t(26, y + 14, "disparaît de lui-même.", 12.5, c.muted))
    onglets(s, 1)
    return s


def documents(th):
    s = m.S(th); c = s.c
    s.statusbar(); titre_onglet(s, "Documents")
    s.rect(16, 116, 380, 48, 24, c.card)
    m.dessin(s, LOUPE, 32, 128, c.muted)
    s.add(t(66, 146, "Chercher : budget, eau, cantine…", 15, c.muted))
    puces_simples(s, 176, ["Tous", "Conseil", "Délibérations", "Arrêtés", "Bulletins"], 1)
    s.add(t(26, 236, "Fillols et CC Conflent Canigó · 5 documents", 12.5, c.muted))
    y = 262
    for annee, lignes in [("2026", [("Compte rendu du conseil du 15 décembre", "Fillols · nouveau"),
                                    ("Procès-verbal du conseil communautaire", "CC Conflent Canigó · 19 nov."),
                                    ("Compte rendu du conseil du 6 octobre", "Fillols · 9 oct.")]),
                          ("2025", [("Compte rendu du conseil du 11 décembre", "Fillols"),
                                    ("Procès-verbal du conseil du 8 avril", "Fillols")])]:
        s.section(y, annee)
        y = m.lignes_carte(s, y + 12, [(DOCS, a, b, None, True) for a, b in lignes], 60) + 28
    s.add(t(26, y - 6, "Un PDF ne se télécharge qu'au toucher.", 12.5, c.muted))
    onglets(s, 2)
    return s


def interrupteur(s, y, titre, sous, on):
    c = s.c
    s.add(t(32, y + 30, titre, 16, c.text))
    if sous:
        s.add(t(32, y + 50, sous, 13, c.muted))
    s.switch(328, y + 18, on)


def source_prevenir(th):
    s = m.S(th); c = s.c
    s.statusbar(); m.entete_titre(s, "Mairie de Fillols", True)
    s.section(128, "Me prévenir pour")
    y = 140
    lignes = [("Les annonces", "coupures, travaux, fermetures, avis", True),
              ("L'agenda", "la veille de chaque événement", False),
              ("Le conseil municipal", "ordres du jour et comptes rendus", True),
              ("Les arrêtés et délibérations", None, False),
              ("Le bulletin La Fulla", None, True)]
    s.rect(16, y, 380, 72 * len(lignes), 16, c.card)
    for i, (a, b, on) in enumerate(lignes):
        if i:
            s.sep(y + 72 * i)
        interrupteur(s, y + 72 * i + (0 if b else 10), a, b, on)
    y += 72 * len(lignes)
    s.add(t(26, y + 22, "La cloche en haut coupe tout d'un coup. Les alertes", 12.5, c.muted))
    s.add(t(26, y + 40, "se règlent sur leur propre écran.", 12.5, c.muted))
    y += 64
    s.section(y, "Sur l'accueil")
    y += 12
    s.rect(16, y, 380, 72, 16, c.card)
    interrupteur(s, y, "Ses annonces dans le Fil", "son agenda et ses documents restent à part", True)
    y += 96
    s.section(y, "Infos pratiques")
    y = m.lignes_carte(s, y + 12, [(m.HORLOGE, "Lundi et jeudi, 9 h – 12 h", None, None, False),
                                   (m.TELEPHONE, "04 68 00 00 00", None, "Appeler", False)], 56)
    s.rect(0, 880, W, 35, 0, c.bg); s.navpill()
    return s


def premier_lancement(th):
    s = m.S(th); c = s.c
    s.statusbar()
    s.mp(186, 64, 40, c.text, 1.2)
    s.add(t(206, 148, "Ta commune ?", 24, c.text, 500, "middle"))
    s.add(t(206, 176, "L'appli suivra ta mairie, la CC Conflent Canigó", 13.5, c.muted, 400, "middle"))
    s.add(t(206, 195, "et les alertes du département.", 13.5, c.muted, 400, "middle"))
    s.rect(16, 220, 380, 48, 24, c.card)
    m.dessin(s, LOUPE, 32, 232, c.muted)
    s.add(t(66, 250, "Chercher une commune", 15, c.muted))
    noms = ["Arboussols", "Baillestavy", "Campôme", "Catllar", "Codalet", "Corneilla-de-Conflent", "Eus", "Fillols", "Fuilla"]
    y = 284
    s.rect(16, y, 380, 52 * len(noms), 16, c.card)
    for i, n in enumerate(noms):
        if i:
            s.sep(y + 52 * i)
        choisie = n == "Fillols"
        s.add(t(32, y + 52 * i + 32, n, 16, c.text, 500 if choisie else 400))
        if choisie:
            s.add(f'<path d="M352 {y + 52 * i + 26}l6 6 12-12" fill="none" stroke="{c.accent}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>')
    s.add(t(206, 788, "Tu pourras en suivre d'autres dans Réglages.", 12.5, c.muted, 400, "middle"))
    s.primary("Continuer", 808)
    s.navpill()
    return s


ECRANS = [("p1-fil", fil), ("p2-agenda", agenda), ("p3-documents", documents),
          ("p4-source-me-prevenir", source_prevenir), ("p5-premier-lancement", premier_lancement)]

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for nom, fn in ECRANS:
        for th in ("clair", "sombre"):
            open(f"{OUT}/{nom}-{th}.svg", "w").write(fn(th).svg())
    print("ok")
