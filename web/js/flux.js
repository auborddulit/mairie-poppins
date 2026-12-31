// Lecture du catalogue et des flux de flux-conflent (docs/demandes-flux-conflent.md), et rangement de leurs entrées.
import { FLUX } from "./adresses.js";
import { jourDe, jourValide } from "./dates.js";

const EV = "http://purl.org/rss/1.0/modules/event/";
const GENRES = ["alerte", "intercommunalite", "mairie", "territoire"];
export const TRENTE_JOURS = 30 * 24 * 3600 * 1000;

/** Sans accents ni majuscules, pour chercher. */
export const simplifier = (texte) => texte.normalize("NFD").replace(/\p{M}+/gu, "").toLowerCase();

/** « vil con » trouve « Villefranche-de-Conflent » : chaque mot tapé est le début d'un mot du nom. */
export function nomTrouve(nom, recherche) {
  const mots = simplifier(nom).split(/[^a-z0-9]+/);
  return simplifier(recherche).split(/[^a-z0-9]+/).filter(Boolean).every((r) => mots.some((m) => m.startsWith(r)));
}

/**
 * Les sources du catalogue, avec les seuls flux que le site peut lire : ceux de flux-conflent. Un vrai flux est lu par
 * sa `copie`, un flux fabriqué par son `adresse`, rien d'autre. `flux` ne garde pas ceux qui n'ont que des documents.
 */
export function lireCatalogue(json) {
  if (!json || json.version !== 1 || !Array.isArray(json.sources)) throw new Error("Catalogue illisible");
  const sources = [];
  for (const s of json.sources) {
    if (!/^[a-z0-9-]+$/.test(s.id || "") || !GENRES.includes(s.genre) || typeof s.nom !== "string") continue;
    const flux = (s.flux || [])
      .filter((f) => Array.isArray(f.rubriques) && f.rubriques.some((r) => r !== "documents"))
      .map((f) => ({ adresse: f.copie || (f.fabrique ? f.adresse : ""), rubriques: f.rubriques }))
      .filter((f) => typeof f.adresse === "string" && f.adresse.startsWith(FLUX));
    sources.push({
      id: s.id, nom: s.nom, nomCourt: s.nom_court || s.nom, genre: s.genre, alerte: s.alerte || null,
      site: lienSur(s.site), flux, documentsSeulement: flux.length === 0,
    });
  }
  return sources;
}

/** Une adresse web (http ou https), sinon null : jamais de « javascript: » venu d'un flux. */
export function lienSur(texte) {
  try {
    const u = new URL((texte || "").trim());
    return u.protocol === "https:" || u.protocol === "http:" ? u.href : null;
  } catch {
    return null;
  }
}

/** « Le 26/12/2026. » en tête du texte des flux fabriqués : la date est déjà montrée ailleurs. */
export const sansDateEnTete = (texte) => texte.replace(/^\s*(Le \d\d\/\d\d\/\d{4}|Du \d\d\/\d\d\/\d{4} au \d\d\/\d\d\/\d{4})\.\s*/, "");

const texteDe = (element) => (element ? element.textContent.replace(/\s+/g, " ").trim() : "");

/** « 2026-12-20T18:00:00+01:00 » → jour et heure ; l'heure n'est jamais devinée ailleurs. */
function jourEtHeure(texte) {
  const jour = texte.slice(0, 10);
  if (!jourValide(jour)) return { jour: null, heure: null };
  const h = /^T([01]\d|2[0-3]):([0-5]\d)/.exec(texte.slice(10));
  return { jour, heure: h ? `${h[1]}:${h[2]}` : null };
}

/** Un flux RSS lu : l'heure où la fabrique l'a refait, et ses entrées. Lève une erreur si ce n'en est pas un. */
export function lireFlux(texte, source, rubriques, analyseur = new DOMParser()) {
  const doc = analyseur.parseFromString(texte, "application/xml");
  const canal = doc.getElementsByTagName("channel")[0];
  if (!canal || doc.getElementsByTagName("parsererror").length) throw new Error("Ce n'est pas un flux");
  const directs = (parent, nom) => [...parent.children].filter((e) => e.nodeName === nom);
  const entrees = [];
  for (const item of directs(canal, "item")) {
    const un = (nom) => texteDe(directs(item, nom)[0]);
    const ev = (nom) => texteDe(item.getElementsByTagNameNS(EV, nom)[0]);
    const domaine = (d) => texteDe(directs(item, "category").find((c) => c.getAttribute("domain") === d)) || null;
    const lien = lienSur(un("link"));
    const guid = un("guid") || lien;
    const titre = un("title");
    if (!guid || !titre) continue;
    const debut = jourEtHeure(ev("startdate"));
    const fin = jourEtHeure(ev("enddate"));
    const finJour = debut.jour && fin.jour && fin.jour >= debut.jour ? fin.jour : debut.jour;
    entrees.push({
      id: guid, source: source.id, titre, lien, date: Date.parse(un("pubDate")) || 0,
      extrait: sansDateEnTete(un("description")), texte: un("description"),
      rubrique: domaine("rubrique") || rubriques[0], type: domaine("type"),
      debut: debut.jour, heure: debut.heure, fin: finJour, lieu: ev("location") || null,
    });
  }
  return { majLe: Date.parse(texteDe(directs(canal, "lastBuildDate")[0])) || null, entrees };
}

/** Dans l'Agenda : la rubrique agenda, si le flux donne le jour. Sans jour, l'entrée reste dans le Fil. */
export const estEvenement = (e) => e.rubrique === "agenda" && e.debut !== null;

/**
 * Le Fil : ni les événements, ni les documents, ni les alertes ; la plus récente d'abord. « Tout » s'arrête à
 * 30 jours ; une commune choisie montre aussi ses annonces plus anciennes.
 */
export function auFil(entrees, filtre, maintenant) {
  return entrees
    .filter((e) => !estEvenement(e) && (e.rubrique === "annonces" || e.rubrique === "agenda"))
    .filter((e) => (filtre ? e.source === filtre : maintenant - e.date <= TRENTE_JOURS))
    .sort((a, b) => b.date - a.date);
}

/** L'agenda : ce qui n'est pas fini, par date, en trois groupes comme dans l'appli. */
export function agenda(entrees, filtre, maintenant, dimanche, plusSept) {
  const aujourdhui = jourDe(maintenant);
  const groupes = { cette_semaine: [], semaine_prochaine: [], plus_tard: [] };
  const jour = (e) => (e.debut > aujourdhui ? e.debut : aujourdhui);
  entrees
    .filter((e) => estEvenement(e) && e.fin >= aujourdhui && (!filtre || e.source === filtre))
    .sort((a, b) => jour(a).localeCompare(jour(b)) || (a.heure || "").localeCompare(b.heure || "") || a.titre.localeCompare(b.titre))
    .forEach((e) => {
      const j = jour(e);
      groupes[j <= dimanche ? "cette_semaine" : j <= plusSept ? "semaine_prochaine" : "plus_tard"].push(e);
    });
  return groupes;
}

/** Le lieu d'un événement, suivi de la commune sauf s'il la nomme déjà : « église, Fillols ». */
export function lieuDe(e, source) {
  if (!e.lieu) return source.nomCourt;
  if (source.genre !== "mairie" || simplifier(e.lieu).includes(simplifier(source.nomCourt))) return e.lieu;
  return `${e.lieu}, ${source.nomCourt}`;
}
