// Ouvre le site (dossier web/) dans Chromium comme s'il était publié : les adresses de auborddulit.github.io sont servies
// d'ici, et rien ne sort de la machine. Données inventées.
const fs = require("node:fs");
const path = require("node:path");
const { chromium } = require("playwright");

const RACINE = path.join(__dirname, "..", "web");
const SITE = "https://auborddulit.github.io/mairie-poppins/";
const FLUX = "https://auborddulit.github.io/flux-conflent/";
const TYPES = { ".html": "text/html", ".js": "text/javascript", ".css": "text/css", ".png": "image/png", ".ttf": "font/ttf", ".webmanifest": "application/manifest+json", ".txt": "text/plain" };

/** Mardi 22 décembre 2026, 12 h au Conflent. */
const MAINTENANT = Date.parse("2026-12-22T12:00:00+01:00");

const ouvrirNavigateur = () => chromium.launch(process.env.NAVIGATEUR ? { channel: process.env.NAVIGATEUR } : {});

const echapper = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;");

/** Un flux à la forme de ceux de flux-conflent. */
function flux(entrees, majLe = MAINTENANT - 3600_000) {
  const items = entrees.map((e) => `<item><title>${echapper(e.titre)}</title>${e.lien === undefined ? "<link>https://www.exemple.fr/page</link>" : `<link>${echapper(e.lien)}</link>`}
    <guid isPermaLink="false">${echapper(e.id)}</guid><pubDate>${new Date(e.date || MAINTENANT - 86400_000).toUTCString()}</pubDate>
    <category>Divers</category><category domain="rubrique">${e.rubrique || "annonces"}</category>${e.type ? `<category domain="type">${e.type}</category>` : ""}
    ${e.texte ? `<description>${echapper(e.texte)}</description>` : ""}${e.debut ? `<ev:startdate>${e.debut}</ev:startdate>` : ""}
    ${e.fin ? `<ev:enddate>${e.fin}</ev:enddate>` : ""}${e.lieu ? `<ev:location>${echapper(e.lieu)}</ev:location>` : ""}</item>`).join("");
  return `<?xml version="1.0" encoding="UTF-8"?><rss xmlns:ev="http://purl.org/rss/1.0/modules/event/" version="2.0"><channel>
    <title>Essai</title><link>https://www.exemple.fr/</link><lastBuildDate>${new Date(majLe).toUTCString()}</lastBuildDate>${items}</channel></rss>`;
}

const fabrique = (nom, rubriques) => ({ adresse: FLUX + nom, rubriques, fabrique: true });
const CATALOGUE = {
  version: 1,
  sources: [
    { id: "vigilance-66", nom: "Vigilance météo", nom_court: "Météo", genre: "alerte", alerte: "meteo", site: "https://vigilance.meteofrance.fr/", flux: [fabrique("vigilance-66.xml", ["alertes"])] },
    { id: "crues-tet", nom: "Crues de la Têt", nom_court: "Crues", genre: "alerte", alerte: "crues", site: "https://www.vigicrues.gouv.fr/", flux: [fabrique("crues-tet.xml", ["alertes"])] },
    { id: "feux-66", nom: "Feux de forêt", nom_court: "Feux", genre: "alerte", alerte: "feux", site: "https://meteofrance.com/", flux: [fabrique("feux-66.xml", ["alertes"])] },
    { id: "cc", nom: "Communauté de communes Conflent Canigó", nom_court: "CC Conflent Canigó", genre: "intercommunalite", site: "https://www.conflentcanigo.fr/",
      flux: [{ adresse: "https://www.conflentcanigo.fr/blog-feed.xml", rubriques: ["annonces"], fabrique: false, copie: FLUX + "cc-copie.xml" }] },
    { id: "fillols", nom: "Mairie de Fillols", nom_court: "Fillols", genre: "mairie", site: "https://www.fillols.fr/",
      flux: [fabrique("fillols.xml", ["agenda", "annonces"]), fabrique("fillols-documents.xml", ["documents"])] },
    { id: "nohedes", nom: "Mairie de Nohèdes", nom_court: "Nohèdes", genre: "mairie", site: "https://www.nohedes.fr/", flux: [fabrique("nohedes.xml", ["agenda"])] },
    { id: "py", nom: "Mairie de Py", nom_court: "Py", genre: "mairie", site: "https://www.py66.fr/", flux: [fabrique("py-documents.xml", ["documents"])] },
    // Un vrai flux sans copie : le site ne doit pas aller le lire.
    { id: "ailleurs", nom: "Mairie d'Ailleurs", nom_court: "Ailleurs", genre: "mairie", site: "https://ailleurs.fr/", flux: [{ adresse: "https://ailleurs.fr/feed/", rubriques: ["annonces"], fabrique: false }] },
    { id: "parc", nom: "Parc", nom_court: "Parc", genre: "territoire", site: "https://parc.fr/", flux: [fabrique("parc.xml", ["annonces"])] },
  ],
};

const FLUX_VIDES = Object.fromEntries(["vigilance-66", "crues-tet", "feux-66", "cc-copie", "fillols", "nohedes"].map((n) => [n + ".xml", flux([])]));

/**
 * Une page prête. `fichiers` : nom → contenu, ou null pour une erreur 404 (modifiable pendant l'essai) ;
 * `demandes` garde toutes les adresses demandées, `erreurs` celles de la page.
 */
async function ouvrir(navigateur, { fichiers = {}, communes = ["fillols"], langue = "fr-FR", largeur = 412, hauteur = 915, sombre = false, echelle = 1, vue = "" } = {}) {
  const contexte = await navigateur.newContext({
    viewport: { width: largeur, height: hauteur }, locale: langue, colorScheme: sombre ? "dark" : "light", deviceScaleFactor: echelle, timezoneId: "America/New_York",
  });
  const servis = { "catalogue.json": JSON.stringify(CATALOGUE), ...FLUX_VIDES, ...fichiers };
  const demandes = [];
  const erreurs = [];
  await contexte.route("**/*", (route) => {
    const adresse = route.request().url().split(/[?#]/)[0];
    demandes.push(adresse);
    if (adresse.startsWith(FLUX)) {
      const contenu = servis[adresse.slice(FLUX.length)];
      return contenu == null ? route.fulfill({ status: 404, body: "" }) : route.fulfill({ status: 200, contentType: "application/xml; charset=utf-8", body: contenu });
    }
    if (adresse.startsWith(SITE)) {
      const fichier = path.join(RACINE, adresse.slice(SITE.length) || "index.html");
      if (fs.existsSync(fichier)) return route.fulfill({ status: 200, contentType: TYPES[path.extname(fichier)], body: fs.readFileSync(fichier) });
    }
    return route.fulfill({ status: 404, body: "" });
  });
  const page = await contexte.newPage();
  page.on("pageerror", (e) => erreurs.push(String(e)));
  await page.clock.setFixedTime(MAINTENANT);
  if (communes) {
    await page.addInitScript((c) => { if (!localStorage.getItem("mairiepoppins.communes")) localStorage.setItem("mairiepoppins.communes", JSON.stringify(c)); }, communes);
  }
  await page.goto(SITE + vue);
  await page.waitForSelector("main:not([aria-busy=true]):not([role=status]), main .lien-bouton");
  return { page, contexte, servis, demandes, erreurs };
}

module.exports = { ouvrirNavigateur, ouvrir, flux, CATALOGUE, MAINTENANT, SITE, FLUX };
