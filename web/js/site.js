// L'écran : le choix des communes, le Fil, les alertes et l'Agenda. Tout texte venu d'un flux est posé comme du texte
// (textContent), jamais comme du HTML.
import { CATALOGUE, CODE, INSTALLER } from "./adresses.js";
import { etatDesAlertes } from "./alertes.js";
import { dimancheDe, heure, heureDe, jourDe, jourDeSemaine, jourEtMois, mois, plusJours } from "./dates.js";
import { agenda, auFil, lieuDe, lireCatalogue, lireFlux, nomTrouve } from "./flux.js";
import { icone } from "./icones.js";
import { Memoire } from "./memoire.js";
import { langueDe, traducteur } from "./textes.js";

const DELAI_RESEAU = 20_000;
/** Un site qui n'a pas répondu à la fabrique depuis deux jours : on le dit. */
const SANS_NOUVELLES = 48 * 3600 * 1000;
/** De retour sur la page après ce temps, elle se relit toute seule. */
const RELIRE_APRES = 10 * 60 * 1000;
const ALERTES = "alertes";

const langue = langueDe(navigator.languages || [navigator.language]);
const t = traducteur(langue);
const racine = document.getElementById("site");
const ordinateur = matchMedia("(min-width: 900px)");
let rangement;
try {
  rangement = localStorage;
} catch {
  rangement = null; // le navigateur l'interdit : rien n'est gardé
}
const memoire = new Memoire(rangement);

const etat = { sources: null, lus: {}, echecs: new Set(), charge: false, luLe: 0, filtre: null };

// --- Petits outils -----------------------------------------------------------------------------------------------

function el(balise, proprietes = {}, ...enfants) {
  const e = document.createElement(balise);
  for (const [nom, valeur] of Object.entries(proprietes)) {
    if (valeur === null || valeur === undefined || valeur === false) continue;
    if (nom.startsWith("on")) e.addEventListener(nom.slice(2), valeur);
    else e.setAttribute(nom, valeur === true ? "" : valeur);
  }
  e.append(...enfants.flat(Infinity).filter((x) => x !== null && x !== undefined && x !== false));
  return e;
}

/** Un lien vers un autre site : dans un nouvel onglet, et dit aux lecteurs d'écran. */
function versAilleurs(adresse, classes, ...enfants) {
  return el("a", { href: adresse, class: classes, target: "_blank", rel: "noopener noreferrer" }, ...enfants, el("span", { class: "lecteur" }, ` (${t("autre_site")})`));
}

const source = (id) => etat.sources.find((s) => s.id === id);

/** Ce que le site montre : les alertes, la CC et les communes choisies. */
function sourcesMontrees() {
  const choix = memoire.communes() || [];
  return etat.sources.filter((s) => s.genre === "alerte" || s.genre === "intercommunalite" || (s.genre === "mairie" && choix.includes(s.id)));
}

const enOrdre = (sources) => [...sources].sort((a, b) => a.nomCourt.localeCompare(b.nomCourt, "fr"));

// --- Lecture -----------------------------------------------------------------------------------------------------

async function telecharger(adresse) {
  const arret = new AbortController();
  const minuterie = setTimeout(() => arret.abort(), DELAI_RESEAU);
  try {
    const reponse = await fetch(adresse, { cache: "no-cache", signal: arret.signal });
    if (!reponse.ok) throw new Error(`${adresse} : ${reponse.status}`);
    return await reponse.text();
  } finally {
    clearTimeout(minuterie);
  }
}

/** Tous les flux d'une source, réunis ; si l'un d'eux manque, la source entière garde ce qu'on avait. */
async function lireSource(s) {
  const lus = await Promise.all(s.flux.map(async (f) => lireFlux(await telecharger(f.adresse), s, f.rubriques)));
  const vues = new Set();
  const heures = lus.map((l) => l.majLe);
  return {
    majLe: heures.length && heures.every(Boolean) ? Math.min(...heures) : null,
    entrees: lus.flatMap((l) => l.entrees).filter((e) => !vues.has(e.id) && vues.add(e.id)),
  };
}

let lecture = 0;

async function charger() {
  const numero = ++lecture;
  etat.charge = true;
  afficher();
  try {
    etat.sources = lireCatalogue(JSON.parse(await telecharger(CATALOGUE)));
  } catch (erreur) {
    console.warn(erreur);
    if (numero !== lecture) return;
    if (etat.sources) sourcesMontrees().forEach((s) => etat.echecs.add(s.id));
    etat.charge = false;
    afficher();
    return;
  }
  if (memoire.communes() !== null) {
    const montrees = sourcesMontrees();
    const resultats = await Promise.allSettled(montrees.map(lireSource));
    if (numero !== lecture) return; // une autre lecture a commencé entre-temps
    const vus = {};
    resultats.forEach((r, i) => {
      const { id } = montrees[i];
      if (r.status === "fulfilled") {
        etat.lus[id] = r.value;
        etat.echecs.delete(id);
        vus[id] = r.value.entrees;
      } else {
        console.warn(r.reason);
        etat.echecs.add(id);
      }
    });
    etat.luLe = Date.now();
    memoire.noter(vus, etat.luLe);
  }
  if (numero !== lecture) return;
  etat.charge = false;
  afficher();
}

// --- Morceaux d'écran --------------------------------------------------------------------------------------------

const nomDeLAppli = () => el("h1", { class: "nom large" }, "Mairie ", el("b", {}, "Poppins"));

const reglage = () => el("a", { href: "#communes", class: "reglage", "data-cle": "reglage", "aria-label": t("tes_communes") }, icone("reglages"), el("span", {}, t("tes_communes")));

function entete(vue) {
  if (vue === "agenda" && !ordinateur.matches) {
    return el("header", {},
      el("div", { class: "rangee tete" }, el("h1", { class: "titre-onglet large" }, t("agenda")), reglage()),
      el("p", { class: "second" }, t("agenda_intro")));
  }
  return el("header", { class: "rangee tete" }, icone("logo", "logo"), nomDeLAppli(), reglage());
}

function puces(sources) {
  const puce = (valeur, nom, dessin) => {
    const active = etat.filtre === valeur;
    return el("button", {
      type: "button", class: "puce", "aria-pressed": String(active), "data-cle": "puce-" + valeur,
      onclick: () => {
        etat.filtre = valeur;
        afficher();
      },
    }, active ? icone("coche", "petite") : dessin && icone(dessin, "petite"), nom);
  };
  const mairies = enOrdre(sources.filter((s) => s.genre === "mairie"));
  const cc = sources.filter((s) => s.genre === "intercommunalite");
  return el("div", { class: "puces", role: "group", "aria-label": t("filtres") },
    puce(null, t("tout")), puce(ALERTES, t("alertes"), "triangle"),
    mairies.map((s) => puce(s.id, s.nomCourt, "mairie")), cc.map((s) => puce(s.id, s.nomCourt, "montagne")));
}

function dateDeCarte(ms, maintenant) {
  const jour = jourDe(ms);
  const aujourdhui = jourDe(maintenant);
  if (jour >= aujourdhui) return t("aujourdhui");
  return jour === plusJours(aujourdhui, -1) ? t("hier") : jourEtMois(jour, langue, aujourdhui);
}

function carteAnnonce(e, maintenant) {
  const s = source(e.source);
  const mairie = s.genre === "mairie";
  return el("article", { class: "carte" },
    el("div", { class: "rangee" },
      el("div", { class: mairie ? "rond" : "rond neutre" }, icone(mairie ? "mairie" : "montagne")),
      el("div", { class: "large source" }, s.genre === "intercommunalite" ? s.nomCourt : s.nom, el("div", { class: "second" }, dateDeCarte(e.date, maintenant))),
      memoire.estNouveau(e) && el("span", { class: "pastille" }, t("nouveau"))),
    el("h3", { lang: "fr" }, e.titre),
    e.extrait && el("p", { class: "extrait", lang: "fr" }, e.extrait),
    e.lien && versAilleurs(e.lien, "lire", el("span", {}, t("lire_sur", new URL(e.lien).host)), icone("dehors")));
}

const message = (titre, texte, ...suite) => el("div", { class: "carte message" }, titre && el("h2", {}, titre), texte && el("p", {}, texte), ...suite);

const reessayer = () => el("button", { type: "button", class: "lien-bouton", "data-cle": "reessayer", onclick: charger }, t("reessayer"));

function ligneAlerte(a) {
  return versAilleurs(a.lien, "rangee alerte",
    el("div", { class: `contour niveau-${a.niveau}` }, icone(a.icone)),
    el("div", { class: "large" }, a.titre, el("div", { class: "second" }, a.detail)), icone("dehors", "petite dehors"));
}

/** « Alertes en cours » ; `complete` : aussi ce qui va bien, et le rappel de FR-Alert (la puce « Alertes »). */
function carteAlertes(alertes, maintenant, complete) {
  const { enCours, inconnues, calmes, majLe } = alertes;
  const lignes = [...enCours, ...inconnues, ...(complete ? calmes : [])];
  const force = enCours.length ? enCours[0].niveau : 0;
  const aujourdhui = jourDe(maintenant);
  const maj = majLe && (jourDe(majLe) === aujourdhui
    ? t("alertes_maj", heure(heureDe(majLe), langue))
    : t("alertes_maj_jour", jourEtMois(jourDe(majLe), langue, aujourdhui), heure(heureDe(majLe), langue)));
  return el("section", { class: `carte niveau-${force}` + (lignes.length ? "" : " calme-ordinateur") },
    el("div", { class: "rangee alertes-tete" }, el("h2", {}, t(enCours.length || inconnues.length ? "alertes_en_cours" : "alertes_aucune")), maj && el("span", { class: "second" }, maj)),
    lignes.map(ligneAlerte),
    complete && el("p", { class: "second" }, t("alerte_urgence")));
}

function leFil(entrees, sources, alertes, maintenant) {
  if (etat.filtre === ALERTES) return [carteAlertes(alertes, maintenant, true)];
  const choisie = etat.filtre && source(etat.filtre);
  if (choisie && choisie.documentsSeulement) {
    return [message(null, t("documents_seulement", choisie.nom), choisie.site && versAilleurs(choisie.site, "lire", el("span", {}, t("lire_sur", new URL(choisie.site).host)), icone("dehors")))];
  }
  const annonces = auFil(entrees, etat.filtre, maintenant);
  if (annonces.length) return annonces.map((e) => carteAnnonce(e, maintenant));
  if (etat.charge) return [message(null, t("chargement"))];
  const attendues = sources.filter((s) => s.genre !== "alerte" && (!choisie || s.id === choisie.id));
  if (attendues.every((s) => etat.echecs.has(s.id))) return [message(t("hors_ligne_titre"), t("hors_ligne_texte"), reessayer())];
  return [choisie ? message(t("fil_commune_vide_titre"), t("fil_commune_vide_texte", choisie.nomCourt)) : message(t("fil_vide_titre"), t("fil_vide_texte"))];
}

function ligneEvenement(e, aujourdhui) {
  const s = source(e.source);
  const jour = e.debut > aujourdhui ? e.debut : aujourdhui;
  const quand = e.fin > e.debut
    ? t("jusquau", jourEtMois(e.fin, langue, aujourdhui))
    : jourDeSemaine(e.debut, langue) + (e.heure ? ` ${heure(e.heure, langue)}` : "");
  const contenu = [
    el("div", { class: "pave" }, el("b", {}, String(Number(jour.slice(8)))), mois(jour, langue)),
    el("div", { class: "large" }, el("span", { lang: "fr" }, e.titre),
      el("div", { class: "second" }, [quand, lieuDe(e, s), e.type === "conseil" && t("conseil")].filter(Boolean).join(" · "))),
    memoire.estNouveau(e) && el("span", { class: "pastille" }, t("nouveau")),
  ];
  return e.lien ? versAilleurs(e.lien, "rangee evenement", ...contenu, icone("dehors", "petite dehors")) : el("div", { class: "rangee evenement" }, contenu);
}

function lAgenda(entrees, maintenant) {
  const aujourdhui = jourDe(maintenant);
  const dimanche = dimancheDe(aujourdhui);
  const filtre = ordinateur.matches && etat.filtre !== ALERTES ? etat.filtre : null; // sur un téléphone, les puces sont sur le Fil
  const groupes = Object.entries(agenda(entrees, filtre, maintenant, dimanche, plusJours(dimanche, 7))).filter(([, liste]) => liste.length);
  if (!groupes.length) return [etat.charge ? message(null, t("chargement")) : message(t("agenda_vide_titre"), t("agenda_vide_texte"))];
  return groupes.map(([nom, liste]) => [
    el("h3", { class: "groupe" }, t(nom)),
    el("div", { class: "carte liste" }, liste.map((e) => ligneEvenement(e, aujourdhui))),
  ]);
}

const carteAndroid = (classe) => el("a", { href: INSTALLER, class: `carte rangee ${classe}`, target: "_blank", rel: "noopener noreferrer" },
  icone("telephone"), el("div", { class: "large source" }, t("android_titre"), el("div", { class: "second" }, t("android_texte"))), icone("chevron", "dehors"));

function bandeau(sources, maintenant) {
  const muettes = sources.filter((s) => s.genre !== "alerte" && !s.documentsSeulement &&
    (etat.echecs.has(s.id) || (etat.lus[s.id] && etat.lus[s.id].majLe && maintenant - etat.lus[s.id].majLe > SANS_NOUVELLES)));
  if (etat.charge || !muettes.length || !Object.keys(etat.lus).length) return null;
  return el("div", { class: "carte rangee", role: "status" }, el("p", { class: "large source" }, t("sans_nouvelles", muettes.map((s) => s.nomCourt).join(", "))), reessayer());
}

function pied(maintenant) {
  // La fabrique refait tous les flux ensemble : la mise à jour la plus récente est celle de son dernier passage.
  const heures = Object.values(etat.lus).map((l) => l.majLe).filter(Boolean);
  let maj = null;
  if (heures.length) {
    const ms = Math.max(...heures);
    const jour = jourDe(ms);
    const aujourdhui = jourDe(maintenant);
    const h = heure(heureDe(ms), langue);
    maj = jour === aujourdhui ? t("maj_aujourdhui", h) : jour === plusJours(aujourdhui, -1) ? t("maj_hier", h) : t("maj_le", jourEtMois(jour, langue, aujourdhui), h);
  }
  return el("footer", { class: "pied" },
    maj && el("div", {}, maj), el("div", {}, t("non_officiel")),
    el("button", { type: "button", class: "lien-bouton", "data-cle": "actualiser", onclick: charger }, t("actualiser")),
    el("details", { open: aProposOuvert, ontoggle: (ev) => { aProposOuvert = ev.target.open; } },
      el("summary", { "data-cle": "a-propos" }, t("a_propos")),
      ["non_officiel", "vie_privee", "sources", "licences"].map((x) => el("p", {}, t("a_propos_" + x))),
      versAilleurs(CODE, "", t("a_propos_code"))));
}
let aProposOuvert = false;

function onglets(vue) {
  const onglet = (nom, adresse) => el("a", { href: adresse, "data-cle": "onglet-" + nom, "aria-current": vue === nom ? "page" : null },
    el("span", { class: "fond" }, icone(nom)), t(nom));
  return el("nav", { class: "onglets", "aria-label": t("onglets") }, onglet("fil", "#fil"), onglet("agenda", "#agenda"));
}

// --- Les deux écrans ---------------------------------------------------------------------------------------------

function ecranPrincipal(vue) {
  const maintenant = Date.now();
  const sources = sourcesMontrees();
  if (etat.filtre && etat.filtre !== ALERTES && !sources.some((s) => s.id === etat.filtre)) etat.filtre = null;
  const entrees = sources.filter((s) => s.genre !== "alerte" && etat.lus[s.id]).flatMap((s) => etat.lus[s.id].entrees);
  // Avant la fin de la première lecture, on ne dit rien des alertes : ni « aucune », ni « inconnu ».
  const pretes = !etat.charge || sources.some((s) => s.genre === "alerte" && etat.lus[s.id]);
  const alertes = pretes ? etatDesAlertes(sources, etat.lus, maintenant, t, langue) : null;
  return el("div", { class: "cadre" },
    entete(vue), puces(sources), bandeau(sources, maintenant),
    el("main", { class: "grille", "aria-busy": String(etat.charge) },
      el("div", { class: "bloc-alertes" }, alertes && etat.filtre !== ALERTES && carteAlertes(alertes, maintenant, false)),
      el("div", { class: "cote-fil" }, etat.filtre === ALERTES && !alertes ? message(null, t("chargement")) : leFil(entrees, sources, alertes, maintenant), carteAndroid("telephone-seul")),
      el("div", { class: "cote-agenda" }, el("h2", { class: "ordinateur-seul" }, t("agenda")), lAgenda(entrees, maintenant), carteAndroid("ordinateur-seul"))),
    pied(maintenant), onglets(vue));
}

function ecranCommunes() {
  const mairies = enOrdre(etat.sources.filter((s) => s.genre === "mairie"));
  const choisies = new Set((memoire.communes() || []).filter((id) => mairies.some((m) => m.id === id)));
  const resume = el("div", { role: "status" });
  const liste = el("div", { class: "carte liste" });
  const noter = () => {
    const noms = mairies.filter((m) => choisies.has(m.id)).map((m) => m.nomCourt);
    resume.textContent = noms.length ? t(noms.length > 1 ? "commune_choisies" : "commune_choisie", noms.join(", ")) : t("commune_aucune");
  };
  const lignes = mairies.map((m) => {
    const case_ = el("input", { type: "checkbox", id: "commune-" + m.id, onchange: (ev) => { choisies[ev.target.checked ? "add" : "delete"](m.id); noter(); } });
    case_.checked = choisies.has(m.id);
    return [m, el("label", { class: "rangee commune" }, case_, el("span", { class: "large" }, m.nomCourt, m.documentsSeulement && el("div", { class: "second" }, t("commune_documents"))), icone("coche", "coche"))];
  });
  const chercher = (texte) => {
    const trouvees = lignes.filter(([m]) => nomTrouve(m.nomCourt, texte)).map(([, ligne]) => ligne);
    liste.replaceChildren(...(trouvees.length ? trouvees : [el("p", { class: "message second" }, t("commune_aucune_trouvee", texte.trim()))]));
  };
  chercher("");
  noter();
  return el("main", { class: "cadre choix" },
    el("div", { class: "choix-tete" }, icone("logo", "logo grand"), el("h1", {}, t("commune_titre")), el("p", {}, t("commune_texte"))),
    el("label", { class: "recherche" }, icone("recherche"), el("span", { class: "lecteur" }, t("commune_chercher")),
      el("input", { type: "search", placeholder: t("commune_chercher"), autocomplete: "off", enterkeyhint: "search", oninput: (ev) => chercher(ev.target.value) })),
    liste,
    el("div", { class: "valider" }, resume,
      el("button", {
        type: "button", class: "bouton",
        onclick: () => {
          memoire.choisir([...choisies]);
          etat.filtre = null;
          history.replaceState(null, "", "#fil");
          scrollTo(0, 0);
          charger();
        },
      }, t("commune_continuer")),
      el("div", { class: "second" }, t("commune_note")), el("div", { class: "second" }, t("non_officiel"))));
}

let vueMontree = null;

function vueDemandee() {
  if (memoire.communes() === null || location.hash === "#communes") return "communes";
  return location.hash === "#agenda" ? "agenda" : "fil";
}

function afficher() {
  const vue = vueDemandee();
  // Une lecture qui finit ne doit pas effacer une recherche ou des cases déjà cochées.
  if (vue === "communes" && vueMontree === "communes" && racine.querySelector(".choix")) return;
  const cle = document.activeElement && document.activeElement.dataset ? document.activeElement.dataset.cle : null;
  const defilement = racine.querySelector(".puces") ? racine.querySelector(".puces").scrollLeft : 0;
  document.body.dataset.vue = vue;
  if (!etat.sources) {
    racine.replaceChildren(el("div", { class: "cadre" }, el("header", { class: "rangee tete" }, icone("logo", "logo"), nomDeLAppli()),
      el("main", { role: "status" }, etat.charge ? message(null, t("chargement")) : message(t("hors_ligne_titre"), t("hors_ligne_texte"), reessayer()))));
  } else {
    racine.replaceChildren(vue === "communes" ? ecranCommunes() : ecranPrincipal(vue));
    const puces = racine.querySelector(".puces");
    if (puces) puces.scrollLeft = defilement;
  }
  if (cle) {
    const meme = [...racine.querySelectorAll("[data-cle]")].find((e) => e.dataset.cle === cle);
    if (meme) meme.focus({ preventScroll: true });
  }
  if (vueMontree !== null && vueMontree !== vue) scrollTo(0, 0);
  vueMontree = vue;
}

document.documentElement.lang = langue;
document.title = t("titre_page");
memoire.ouvrir(Date.now());
addEventListener("hashchange", afficher);
ordinateur.addEventListener("change", afficher);
document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible" && !etat.charge && Date.now() - etat.luLe > RELIRE_APRES && vueDemandee() !== "communes") {
    memoire.ouvrir(Date.now());
    charger();
  }
});
charger();
