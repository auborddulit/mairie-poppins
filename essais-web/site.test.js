// Les essais de la version web. À lancer depuis la racine du dépôt : node --test essais-web/site.test.js
const { test, before, after } = require("node:test");
const assert = require("node:assert/strict");
const { ouvrirNavigateur, ouvrir, flux, MAINTENANT, SITE, FLUX } = require("./outils.js");

const JOUR = 86400_000;
let navigateur;
before(async () => { navigateur = await ouvrirNavigateur(); });
after(() => navigateur.close());

/** Un essai : ouvre la page, vérifie qu'elle n'a pas fait d'erreur, la ferme. */
function essai(nom, options, suite) {
  test(nom, async () => {
    const o = await ouvrir(navigateur, options);
    try {
      await suite(o.page, o);
      assert.deepEqual(o.erreurs, []);
    } finally {
      await o.contexte.close();
    }
  });
}

const textes = (page, selecteur) => page.locator(selecteur).evaluateAll((l) => l.filter((e) => e.offsetParent !== null).map((e) => e.innerText.replace(/\u00A0/g, " ").replace(/\s+/g, " ").trim()));
const titres = (page) => textes(page, ".cote-fil h3");
const alertes = (page) => textes(page, ".alerte .large");
const attendreLecture = (page) => page.waitForSelector("main[aria-busy=false]");

test("les deux langues ont les mêmes textes et les mêmes valeurs à remplir", async () => {
  const { TEXTES } = await import("../web/js/textes.js");
  const trous = (s) => (s.match(/\{\d\}/g) || []).sort().join();
  assert.deepEqual(Object.keys(TEXTES.fr), Object.keys(TEXTES.en));
  for (const nom of Object.keys(TEXTES.fr)) assert.equal(trous(TEXTES.fr[nom]), trous(TEXTES.en[nom]), nom);
  for (const [nom, s] of Object.entries(TEXTES.fr)) assert.doesNotMatch(s, / [:?!;»]|« /, `espace insécable : ${nom}`);
});

// --- Première visite ---

essai("à la première visite, on choisit ses communes, et le choix est gardé", { communes: null }, async (page, { demandes }) => {
  assert.equal(await page.locator("h1").innerText(), "Ta commune\u00A0?");
  assert.deepEqual(await textes(page, ".commune .large"), ["Ailleurs Seulement des documents, pas encore sur ce site", "Fillols", "Nohèdes", "Py Seulement des documents, pas encore sur ce site"]);
  assert.ok(!demandes.includes(FLUX + "fillols.xml"), "rien n'est lu avant le choix");
  await page.getByRole("searchbox").fill("nohed");
  assert.deepEqual(await textes(page, ".commune .large"), ["Nohèdes"]);
  await page.getByText("Nohèdes", { exact: true }).click();
  await page.getByRole("searchbox").fill("");
  await page.getByText("Fillols", { exact: true }).click();
  assert.deepEqual(await textes(page, ".valider [role=status]"), ["Choisies : Fillols, Nohèdes"]);
  await page.getByRole("button", { name: "Voir les annonces" }).click();
  await attendreLecture(page);
  assert.deepEqual(await textes(page, ".puce"), ["Tout", "Alertes", "Fillols", "Nohèdes", "CC Conflent Canigó"]);
  await page.reload();
  await attendreLecture(page);
  assert.equal(await page.locator(".puce").count(), 5);
});

essai("le cadre d'une commune se voit au clavier, pas au toucher", { communes: null }, async (page) => {
  const cadre = (nom) => page.locator(".commune", { hasText: nom }).evaluate((e) => getComputedStyle(e).outlineStyle);
  await page.getByText("Fillols", { exact: true }).click();
  assert.equal(await cadre("Fillols"), "none");
  await page.keyboard.press("Tab");
  assert.equal(await cadre("Nohèdes"), "solid");
});

essai("sans commune choisie, le site montre la CC et les alertes", { communes: null, fichiers: { "cc-copie.xml": flux([{ id: "c1", titre: "Déchèterie" }]) } }, async (page) => {
  await page.getByRole("button", { name: "Voir les annonces" }).click();
  await attendreLecture(page);
  assert.deepEqual(await titres(page), ["Déchèterie"]);
});

// --- Lecture ---

essai("le site ne lit que les flux de flux-conflent, jamais un document ni un autre site", { communes: ["fillols", "ailleurs", "py"] }, async (page, { demandes }) => {
  const flux_ = demandes.filter((d) => !d.startsWith(SITE)).map((d) => d.replace(FLUX, "")).sort();
  assert.deepEqual(flux_, ["catalogue.json", "cc-copie.xml", "crues-tet.xml", "feux-66.xml", "fillols.xml", "vigilance-66.xml"]);
});

essai("ce qui vient d'un flux reste du texte, et seul un lien http est ouvert", {
  fichiers: { "fillols.xml": flux([{ id: "x", titre: "<img src=x onerror=alert(1)>", texte: "<b>gras</b>", lien: "javascript:alert(1)" }]) },
}, async (page) => {
  assert.deepEqual(await titres(page), ["<img src=x onerror=alert(1)>"]);
  assert.equal(await page.locator(".cote-fil article img, .cote-fil article b, .cote-fil article a").count(), 0);
});

essai("un flux en panne n'empêche pas de voir les autres, et le site le dit", {
  fichiers: { "fillols.xml": null, "cc-copie.xml": flux([{ id: "c1", titre: "Déchèterie" }]) },
}, async (page, { servis }) => {
  assert.deepEqual(await titres(page), ["Déchèterie"]);
  assert.match((await textes(page, ".cadre > [role=status]"))[0], /^Pas de nouvelles de : Fillols\./);
  servis["fillols.xml"] = flux([{ id: "f1", titre: "Coupure d'eau" }]);
  await page.getByRole("button", { name: "Réessayer" }).click();
  await page.waitForSelector("text=Coupure d'eau");
  assert.equal(await page.locator(".cadre > [role=status]").count(), 0);
});

essai("sans réseau, le site le dit et propose de réessayer", { fichiers: { "catalogue.json": null } }, async (page, { servis }) => {
  assert.match((await textes(page, "main"))[0], /^Pas de connexion/);
  servis["catalogue.json"] = JSON.stringify(require("./outils.js").CATALOGUE);
  await page.getByRole("button", { name: "Réessayer" }).click();
  await page.waitForSelector(".puce");
});

// --- Fil ---

essai("le Fil : trente jours pour « Tout », tout pour une commune, sans événement ni document", {
  fichiers: {
    "fillols.xml": flux([
      { id: "vieille", titre: "Vieille annonce", date: MAINTENANT - 45 * JOUR },
      { id: "hier", titre: "Annonce d'hier", date: MAINTENANT - JOUR, texte: "Du 21/12/2026 au 24/12/2026. Bureau fermé." },
      { id: "ev", titre: "Loto", rubrique: "agenda", debut: "2026-12-26" },
      { id: "sansjour", titre: "Fête sans date", rubrique: "agenda", date: MAINTENANT - 2 * JOUR },
      { id: "doc", titre: "Compte rendu", rubrique: "documents" },
    ]),
    "cc-copie.xml": flux([{ id: "c1", titre: "Déchèterie", date: MAINTENANT - 3600_000 }]),
  },
}, async (page) => {
  assert.deepEqual(await titres(page), ["Déchèterie", "Annonce d'hier", "Fête sans date"]);
  assert.deepEqual(await textes(page, "article .second"), ["Aujourd'hui", "Hier", "20 déc."]);
  assert.deepEqual(await textes(page, ".extrait"), ["Bureau fermé."]);
  await page.getByRole("button", { name: "Fillols" }).click();
  assert.deepEqual(await titres(page), ["Annonce d'hier", "Fête sans date", "Vieille annonce"]);
  assert.equal(await page.getByRole("button", { name: "Fillols" }).getAttribute("aria-pressed"), "true");
});

essai("une annonce s'ouvre sur le site d'origine, dans un nouvel onglet", { fichiers: { "fillols.xml": flux([{ id: "a", titre: "A", lien: "https://www.fillols.fr/a" }]) } }, async (page) => {
  const lien = page.locator("article a");
  assert.equal(await lien.getAttribute("href"), "https://www.fillols.fr/a");
  assert.equal(await lien.getAttribute("target"), "_blank");
  assert.match(await lien.innerText(), /Lire sur www\.fillols\.fr/);
});

essai("une commune qui ne publie que des documents le dit, avec un lien vers son site", { communes: ["py"] }, async (page) => {
  await page.getByRole("button", { name: "Py" }).click();
  assert.match((await textes(page, ".cote-fil .message"))[0], /^Mairie de Py ne publie que des documents/);
  assert.equal(await page.locator(".cote-fil .message a").getAttribute("href"), "https://www.py66.fr/");
});

essai("« Nouveau » : ce qui est arrivé depuis la visite d'avant, pas à la première", { fichiers: { "fillols.xml": flux([{ id: "a", titre: "A" }]) } }, async (page, { servis }) => {
  assert.deepEqual(await textes(page, ".pastille"), []);
  servis["fillols.xml"] = flux([{ id: "a", titre: "A" }, { id: "b", titre: "B", date: MAINTENANT }]);
  await page.clock.setFixedTime(MAINTENANT + 2 * 3600_000);
  await page.reload();
  await attendreLecture(page);
  assert.deepEqual(await textes(page, "article:has(.pastille) h3"), ["B"]);
  await page.clock.setFixedTime(MAINTENANT + 2 * 3600_000 + 60_000); // une page rechargée tout de suite : même visite
  await page.reload();
  await attendreLecture(page);
  assert.deepEqual(await textes(page, "article:has(.pastille) h3"), ["B"]);
  await page.clock.setFixedTime(MAINTENANT + 4 * 3600_000);
  await page.reload();
  await attendreLecture(page);
  assert.deepEqual(await textes(page, ".pastille"), []);
});

// --- Agenda ---

essai("l'Agenda : par date, à l'heure du flux, avec le lieu, sans les événements finis", {
  vue: "#agenda", communes: ["fillols", "nohedes"],
  fichiers: {
    "fillols.xml": flux([
      { id: "1", titre: "Conseil municipal", rubrique: "agenda", type: "conseil", debut: "2026-12-15" },
      { id: "2", titre: "Loto", rubrique: "agenda", debut: "2026-12-26T15:00:00+01:00", lieu: "salle des fêtes" },
      { id: "3", titre: "Exposition", rubrique: "agenda", debut: "2026-12-10", fin: "2027-01-03", lieu: "église de Fillols" },
      { id: "4", titre: "Séance du conseil", rubrique: "agenda", type: "conseil", debut: "2026-12-29" },
      { id: "5", titre: "Carnaval", rubrique: "agenda", debut: "2027-02-14" },
      { id: "6", titre: "Date impossible", rubrique: "agenda", debut: "2026-02-31" },
    ]),
    "nohedes.xml": flux([{ id: "n", titre: "Messe", rubrique: "agenda", debut: "2026-12-24T18:30:00+01:00" }]),
  },
}, async (page) => {
  assert.deepEqual(await textes(page, ".cote-agenda .groupe"), ["Cette semaine", "La semaine prochaine", "Plus tard"]);
  assert.deepEqual(await textes(page, ".evenement .large"), [
    "Exposition jusqu'au 3 janv. 2027 · église de Fillols", "Messe Jeudi 18 h 30 · Nohèdes", "Loto Samedi 15 h · salle des fêtes, Fillols",
    "Séance du conseil Mardi · Fillols · conseil municipal", "Carnaval Dimanche · Fillols",
  ]);
  assert.deepEqual(await textes(page, ".pave"), ["22 déc.", "24 déc.", "26 déc.", "29 déc.", "14 févr."]);
});

// --- Alertes ---

essai("alertes : la plus forte d'abord, les phénomènes de même couleur ensemble, seulement aujourd'hui et demain", {
  fichiers: {
    "vigilance-66.xml": flux([
      { id: "vigilance-66-2026-12-22-1-jaune", titre: "vent" }, { id: "vigilance-66-2026-12-22-8-jaune", titre: "avalanches" },
      { id: "vigilance-66-2026-12-23-1-orange", titre: "vent" }, { id: "vigilance-66-2026-12-23-1-jaune", titre: "vent" },
      { id: "vigilance-66-2026-12-21-3-rouge", titre: "orages" }, { id: "vigilance-66-2026-12-24-3-rouge", titre: "orages" },
    ]),
    "crues-tet.xml": flux([{ id: "crues-tet-jaune-202612212315", titre: "c" }, { id: "crues-tet-vert-202612200900", titre: "c" }]),
    "feux-66.xml": flux([
      { id: "feux-66-massif-3-20261222", titre: "m", texte: "Accès au massif, prévu du 22/12/2026 au 23/12/2026." },
      { id: "feux-66-danger-2-20261222", titre: "d", texte: "Danger prévu le 22/12/2026." },
    ]),
  },
}, async (page) => {
  assert.deepEqual(await alertes(page), [
    "Massif du Conflent en rouge Accès interdit à tous · jusqu'à demain", "Vigilance orange vent Demain · Météo-France",
    "Vigilance jaune vent, avalanches Aujourd'hui · Météo-France", "Vigilance crues jaune sur la Têt Depuis le 21 déc. à 23 h 15 · Vigicrues",
  ]);
  assert.equal(await page.locator(".bloc-alertes .carte.niveau-3").count(), 1);
  assert.deepEqual(await textes(page, ".alertes-tete .second"), ["mis à jour à 11 h"]);
});

essai("crues : le dernier changement compte, le retour au vert efface l'alerte", {
  fichiers: { "crues-tet.xml": flux([{ id: "crues-tet-rouge-202612200900", titre: "c" }, { id: "crues-tet-vert-202612211200", titre: "c" }]) },
}, async (page) => {
  assert.deepEqual(await alertes(page), []);
  await page.getByRole("button", { name: "Alertes" }).click();
  assert.deepEqual((await alertes(page)).map((a) => a.split(" ").slice(0, 3).join(" ")), ["Pas de vigilance", "Pas de vigilance", "Feux de forêt"]);
  assert.match((await textes(page, ".cote-fil .carte > p"))[0], /FR-Alert/);
});

essai("une alerte sans nouvelles est « inconnue », jamais « pas de vigilance »", {
  fichiers: { "vigilance-66.xml": null, "crues-tet.xml": flux([], MAINTENANT - 30 * 3600_000), "feux-66.xml": "<html>panne</html>" },
}, async (page) => {
  const attendu = ["Vigilance météo : inconnu Impossible de lire cette alerte", "Crues de la Têt : inconnu Pas de mise à jour depuis le 21 déc. à 6 h", "Feux de forêt : inconnu Impossible de lire cette alerte"];
  assert.deepEqual(await alertes(page), attendu);
  await page.getByRole("button", { name: "Alertes" }).click();
  assert.deepEqual(await alertes(page), attendu);
});

// --- Écrans ---

essai("sur un ordinateur, le Fil, les alertes et l'Agenda sont ensemble", {
  largeur: 1280, hauteur: 900, fichiers: { "fillols.xml": flux([{ id: "a", titre: "A" }, { id: "e", titre: "Loto", rubrique: "agenda", debut: "2026-12-26" }]) },
}, async (page) => {
  assert.deepEqual(await titres(page), ["A"]);
  assert.equal((await textes(page, ".evenement")).length, 1);
  assert.equal(await page.locator(".onglets").isVisible(), false);
  assert.deepEqual(await textes(page, "a[href*='#installer']"), ["Sur Android, l'appli te prévient Le site, lui, n'envoie pas de notifications."]);
  assert.deepEqual(await textes(page, ".alertes-tete h2"), ["Aucune alerte en cours"]);
});

essai("en anglais pour un navigateur qui n'est pas en français", {
  langue: "en-GB", vue: "#agenda", fichiers: { "fillols.xml": flux([{ id: "e", titre: "Loto", rubrique: "agenda", debut: "2026-12-26T15:00:00+01:00" }]) },
}, async (page) => {
  assert.equal(await page.locator("html").getAttribute("lang"), "en");
  assert.deepEqual(await textes(page, ".evenement .large"), ["Loto Saturday 15:00 · Fillols"]);
});

for (const largeur of [320, 412, 768, 1024]) {
  essai(`rien ne dépasse sur le côté à ${largeur} points de large`, {
    largeur, fichiers: { "fillols.xml": flux([{ id: "a", titre: "Anticonstitutionnellement".repeat(4), lien: "https://www.un-tres-long-nom-de-site-de-mairie-du-conflent.fr/" }]) },
  }, async (page) => {
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
  });
}
