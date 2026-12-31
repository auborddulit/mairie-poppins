// Les alertes, avec les mêmes règles que l'appli (flux/Meteo.kt, Crues.kt, Feux.kt, Niveau.kt).
// Un niveau : 1 jaune, 2 orange, 3 rouge.
import { heure, heureDe, jourDe, jourEtMois, jourValide, plusJours } from "./dates.js";

const COULEURS = { vert: 0, jaune: 1, orange: 2, rouge: 3 };
/** Au-delà, on ne dit plus « pas de vigilance » mais « inconnu ». */
export const DELAI_INCONNU = 24 * 3600 * 1000;

const LIENS = {
  meteo: "https://vigilance.meteofrance.fr/fr/pyrenees-orientales",
  crues: "https://www.vigicrues.gouv.fr/territoire/21",
  feux: "https://meteofrance.com/meteo-des-forets",
};

const jourColle = (t) => `${t.slice(0, 4)}-${t.slice(4, 6)}-${t.slice(6, 8)}`;
const jourFrancais = (t) => t.split("/").reverse().join("-");

/** guid « vigilance-66-<AAAA-MM-JJ>-<phénomène>-<couleur> » : une ligne par jour et par couleur, la plus forte d'abord. */
export function meteo(entrees, aujourdhui, t) {
  const demain = plusJours(aujourdhui, 1);
  const forts = new Map(); // jour et phénomène → la couleur la plus forte
  for (const e of entrees) {
    const m = /-(\d{4}-\d\d-\d\d)-([1-9])-(jaune|orange|rouge)$/.exec(e.id);
    if (!m || (m[1] !== aujourdhui && m[1] !== demain)) continue;
    const cle = m[1] + m[2];
    const niveau = COULEURS[m[3]];
    if (!forts.has(cle) || forts.get(cle).niveau < niveau) forts.set(cle, { jour: m[1], phenomene: m[2], niveau, lien: e.lien });
  }
  const lignes = new Map();
  for (const f of [...forts.values()].sort((a, b) => a.phenomene - b.phenomene)) {
    const cle = f.jour + f.niveau;
    if (!lignes.has(cle)) lignes.set(cle, { ...f, phenomenes: [] });
    lignes.get(cle).phenomenes.push(t("phenomene_" + f.phenomene));
  }
  return [...lignes.values()].sort((a, b) => b.niveau - a.niveau || a.jour.localeCompare(b.jour)).map((l) => ({
    icone: "nuage", niveau: l.niveau, lien: l.lien || LIENS.meteo,
    titre: t("meteo_titre", t("couleur_" + l.niveau), l.phenomenes.join(", ")),
    detail: t("meteo_source", t(l.jour === aujourdhui ? "aujourdhui" : "demain")),
  }));
}

/** guid « crues-tet-<couleur>-<AAAAMMJJhhmm, heure de Paris> » : le changement le plus récent. */
export function crues(entrees, aujourdhui, t, langue) {
  const changements = [];
  for (const e of entrees) {
    const m = /-(vert|jaune|orange|rouge)-(\d{12})$/.exec(e.id);
    if (m && jourValide(jourColle(m[2]))) changements.push({ niveau: COULEURS[m[1]], quand: m[2], lien: e.lien });
  }
  const dernier = changements.sort((a, b) => b.quand.localeCompare(a.quand))[0];
  if (!dernier || dernier.niveau === 0) return [];
  const { quand, niveau, lien } = dernier;
  return [{
    icone: "vague", niveau, lien: lien || LIENS.crues, titre: t("crues_" + niveau),
    detail: t("crues_depuis", jourEtMois(jourColle(quand), langue, aujourdhui), heure(`${quand.slice(8, 10)}:${quand.slice(10, 12)}`, langue)),
  }];
}

/** guid « feux-66-<danger|massif>-<niveau>-<AAAAMMJJ> », période dans le texte : le massif, et le danger élevé ou plus. */
export function feux(entrees, aujourdhui, t, langue) {
  const demain = plusJours(aujourdhui, 1);
  const series = {};
  for (const e of entrees) {
    const m = /(?:^|-)(danger|massif)-(\d)-(\d{8})$/.exec(e.id);
    if (!m) continue;
    let debut = jourColle(m[3]);
    let fin = debut;
    const p = /(?:^|\s)(?:du (\d\d\/\d\d\/\d{4}) au|le) (\d\d\/\d\d\/\d{4})/.exec(e.texte);
    if (p && jourValide(jourFrancais(p[2])) && (!p[1] || jourValide(jourFrancais(p[1])))) {
      fin = jourFrancais(p[2]);
      debut = p[1] ? jourFrancais(p[1]) : fin;
    }
    if (!jourValide(debut) || debut > demain || fin < aujourdhui) continue;
    const f = { serie: m[1], force: Number(m[2]), debut, fin, lien: e.lien };
    const avant = series[f.serie];
    if (!avant || f.force > avant.force || (f.force === avant.force && f.debut < avant.debut)) series[f.serie] = f;
  }
  const quand = (f) => {
    if (f.debut > aujourdhui) {
      return f.fin <= demain ? t("periode_demain") : t("periode_du_au", jourEtMois(f.debut, langue, aujourdhui), jourEtMois(f.fin, langue, aujourdhui));
    }
    if (f.fin === aujourdhui) return t("periode_aujourdhui");
    return f.fin === demain ? t("periode_jusqua_demain") : t("periode_jusquau", jourEtMois(f.fin, langue, aujourdhui));
  };
  const lignes = [];
  const { massif, danger } = series;
  if (massif && massif.force >= 2) {
    const rouge = massif.force >= 3;
    lignes.push({
      icone: "flamme", niveau: rouge ? 3 : 2, lien: massif.lien || LIENS.feux, titre: t(rouge ? "feux_massif_3" : "feux_massif_2"),
      detail: t(rouge ? "feux_interdit" : "feux_vehicules", quand(massif)),
    });
  }
  if (danger && danger.force >= 3) {
    const tresEleve = danger.force >= 4;
    lignes.push({
      icone: "flamme", niveau: tresEleve ? 3 : 2, lien: danger.lien || LIENS.feux, titre: t(tresEleve ? "feux_danger_4" : "feux_danger_3"),
      detail: t("meteo_source", majuscule(quand(danger))),
    });
  }
  return lignes;
}

const majuscule = (s) => s.charAt(0).toUpperCase() + s.slice(1);

const LECTEURS = { meteo, crues, feux };
const ICONES = { meteo: "nuage", crues: "vague", feux: "flamme" };
const RIEN = { meteo: ["meteo_rien", "meteo_rien_detail"], crues: ["crues_0", "crues_rien_detail"], feux: ["feux_rien", "feux_rien_detail"] };

/**
 * Où en est chaque alerte. `lus` : ce qu'on a lu de chaque source ({ majLe, entrees }), absent si la lecture a échoué.
 * Sans nouvelles depuis plus de 24 heures, une alerte est « inconnue » : on ne dit jamais que tout va bien sans le savoir.
 */
export function etatDesAlertes(sources, lus, maintenant, t, langue) {
  const aujourdhui = jourDe(maintenant);
  const enCours = [];
  const calmes = [];
  const inconnues = [];
  const heures = [];
  for (const s of sources.filter((x) => x.genre === "alerte" && LECTEURS[x.alerte])) {
    const lu = lus[s.id];
    const majLe = lu ? lu.majLe : null;
    const lignes = lu ? LECTEURS[s.alerte](lu.entrees, aujourdhui, t, langue) : [];
    enCours.push(...lignes);
    if (majLe) heures.push(majLe);
    if (!majLe || maintenant - majLe > DELAI_INCONNU) {
      inconnues.push({
        icone: ICONES[s.alerte], niveau: 0, lien: LIENS[s.alerte], titre: t("inconnu", t(s.alerte)),
        detail: majLe ? t("inconnu_depuis", jourEtMois(jourDe(majLe), langue, aujourdhui), heure(heureDe(majLe), langue)) : t("inconnu_jamais"),
      });
    } else if (!lignes.length) {
      calmes.push({ icone: ICONES[s.alerte], niveau: 0, lien: LIENS[s.alerte], titre: t(RIEN[s.alerte][0]), detail: t(RIEN[s.alerte][1]) });
    }
  }
  enCours.sort((a, b) => b.niveau - a.niveau);
  return { enCours, inconnues, calmes, majLe: heures.length ? Math.min(...heures) : null };
}
