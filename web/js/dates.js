// Les dates du site : toujours à l'heure du Conflent, où que soit le navigateur. Un jour est écrit « AAAA-MM-JJ ».
const FUSEAU = "Europe/Paris";
const LOCALES = { fr: "fr-FR", en: "en-GB" };

const morceaux = new Intl.DateTimeFormat("en-GB", {
  timeZone: FUSEAU, year: "numeric", month: "2-digit", day: "2-digit", hour: "2-digit", minute: "2-digit", hourCycle: "h23",
});

function lire(ms) {
  const m = {};
  for (const p of morceaux.formatToParts(new Date(ms))) m[p.type] = p.value;
  return m;
}

/** Le jour d'un instant, au Conflent. */
export function jourDe(ms) {
  const m = lire(ms);
  return `${m.year}-${m.month}-${m.day}`;
}

/** L'heure d'un instant, au Conflent : « 18:05 ». */
export function heureDe(ms) {
  const m = lire(ms);
  return `${m.hour}:${m.minute}`;
}

const midi = (jour) => new Date(jour + "T12:00:00Z");

/** Un jour qui existe : ni « 2026-02-31 », ni un texte quelconque. */
export function jourValide(jour) {
  if (!/^\d{4}-\d\d-\d\d$/.test(jour || "")) return false;
  const d = midi(jour);
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === jour;
}

export function plusJours(jour, n) {
  const d = midi(jour);
  d.setUTCDate(d.getUTCDate() + n);
  return d.toISOString().slice(0, 10);
}

/** Le dimanche qui finit la semaine de ce jour. */
export function dimancheDe(jour) {
  return plusJours(jour, (7 - midi(jour).getUTCDay()) % 7);
}

/** « 18:05 » → « 18 h 05 », « 18:00 » → « 18 h » ; en anglais, « 18:05 ». */
export function heure(hhmm, langue) {
  if (langue !== "fr") return hhmm;
  const [h, m] = hhmm.split(":");
  return `${Number(h)}\u00A0h` + (m === "00" ? "" : `\u00A0${m}`);
}

function ecrire(jour, langue, options) {
  return new Intl.DateTimeFormat(LOCALES[langue], { timeZone: "UTC", ...options }).format(midi(jour));
}

/** « 15 déc. », ou « 15 déc. 2025 » pour une autre année que celle d'aujourd'hui. */
export function jourEtMois(jour, langue, aujourdhui) {
  const autreAnnee = jour.slice(0, 4) !== aujourdhui.slice(0, 4);
  return ecrire(jour, langue, { day: "numeric", month: "short", ...(autreAnnee ? { year: "numeric" } : {}) });
}

export const mois = (jour, langue) => ecrire(jour, langue, { month: "short" });

/** « Samedi » */
export function jourDeSemaine(jour, langue) {
  const nom = ecrire(jour, langue, { weekday: "long" });
  return nom.charAt(0).toUpperCase() + nom.slice(1);
}
