// Ce que le navigateur garde : les communes choisies et ce qui a déjà été vu. Rien ne part ailleurs.
// Les noms commencent par « mairiepoppins. » : d'autres pages de auborddulit.github.io partagent le même rangement.
const COMMUNES = "mairiepoppins.communes";
const VISITE = "mairiepoppins.visite";
/** Après une demi-heure sans ouvrir le site, c'est une nouvelle visite. */
export const NOUVELLE_VISITE = 30 * 60 * 1000;

export class Memoire {
  constructor(rangement) {
    this.rangement = rangement;
    this.avant = {};
    this.visite = { le: 0, vus: {} };
  }

  lire(nom) {
    try {
      return JSON.parse(this.rangement.getItem(nom));
    } catch {
      return null; // rangement interdit (navigation privée) ou texte abîmé
    }
  }

  ecrire(nom, valeur) {
    try {
      this.rangement.setItem(nom, JSON.stringify(valeur));
    } catch {
      // plein ou interdit : le site marche quand même, sans se souvenir
    }
  }

  /** Les identifiants des communes choisies ; null tant que rien n'a été choisi. */
  communes() {
    if (this.choix !== undefined) return this.choix;
    const lu = this.lire(COMMUNES);
    this.choix = Array.isArray(lu) ? lu.filter((x) => typeof x === "string") : null;
    return this.choix;
  }

  choisir(communes) {
    this.choix = communes;
    this.ecrire(COMMUNES, communes);
  }

  /** À l'ouverture (ou au retour) : une nouvelle visite compare avec ce qui a été vu jusqu'à la précédente. */
  ouvrir(maintenant) {
    const lue = this.lire(VISITE);
    if (lue && typeof lue.le === "number" && lue.vus && typeof lue.vus === "object") {
      this.visite = { le: lue.le, vus: { ...lue.vus } }; // une copie : `avant` ne doit plus bouger
      this.avant = maintenant - lue.le > NOUVELLE_VISITE || !lue.avant ? lue.vus : lue.avant;
    }
    this.visite.le = maintenant;
  }

  /** « Nouveau » : pas là à la visite d'avant. Rien n'est nouveau la première fois qu'on suit une source. */
  estNouveau(e) {
    const vus = this.avant[e.source];
    return Array.isArray(vus) && !vus.includes(e.id);
  }

  /** Note ce qui est affiché ; `parSource` : identifiant de la source → ses entrées. */
  noter(parSource, maintenant) {
    this.visite.le = maintenant;
    for (const [source, entrees] of Object.entries(parSource)) this.visite.vus[source] = entrees.map((e) => e.id);
    this.ecrire(VISITE, { ...this.visite, avant: this.avant });
  }
}
