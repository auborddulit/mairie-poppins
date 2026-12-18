# Analyse : se retrouver dans les annonces, l'agenda et les documents

*Document de travail du 18 décembre 2026. Rien n'est codé : ce sont des propositions à trier.*

Point de vue choisi : **celui d'un habitant**. Il veut d'abord sa commune, la CC Conflent Canigó et les alertes, puis le reste du Conflent seulement s'il le demande.

Les trois gênes de départ :

- tout est mêlé ;
- il y a trop de notifications ;
- on a du mal à retrouver un document.

Les maquettes « après » sont dans [`propositions/`](propositions/) (clair et sombre, 412 × 915). On les refait avec `python3 outils/propositions.py`. Les écrans d'aujourd'hui sont dans [`maquettes/`](maquettes/).

---

## 1. En bref

Les flux de `flux-conflent` contiennent déjà **plus de 2 000 entrées**, et **9 sur 10 sont des PDF** : délibérations, comptes rendus, arrêtés. Les vraies « annonces » (coupure d'eau, fête, fermeture de la mairie) ne sont qu'une centaine.

Aujourd'hui, l'appli met tout dans une seule liste, rangée par source. Cela marche avec 3 sources ; avec 20 communes, c'est noyé.

La piste proposée tient en quatre idées :

1. **Quatre rubriques**, partout les mêmes : *Alertes · Annonces · Agenda · Documents*.
2. **Trois onglets en bas de l'écran** :
   - **Fil** : les alertes et les annonces ;
   - **Agenda** : les événements, rangés par date ;
   - **Documents** : tous les documents, avec une recherche.
3. **« Me prévenir pour »** se règle rubrique par rubrique et non plus seulement source par source. Par défaut, pas de notification pour les délibérations.
4. **Côté `flux-conflent`**, chaque entrée dirait sa rubrique, son type, la date de l'événement ou de la séance, et sa commune. Un **catalogue** listerait tous les flux.

---

## 2. Ce qu'il y a dans les flux

### L'arborescence, vue par un habitant

```
Conflent
├── Alertes (département)
│   ├── Vigilance Météo-France ............ vigilance-66
│   ├── Feux de forêt ..................... feux-66
│   └── Crues de la Têt ................... crues-tet
├── État et département
│   └── Préfecture ........................ prefecture-66 (communiqués, recueils d'actes, sécheresse)
├── Intercommunalité
│   └── CC Conflent Canigó ................ blog (actus) + cc-conflent-canigo-actes (508 délibérations)
├── Loisirs et territoire
│   ├── Office de tourisme ................ tourisme-conflent-canigo-agenda
│   └── Parc naturel régional ............. parc-pyrenees-catalanes-agenda
└── Communes (une vingtaine)
    ├── Actualités ........................ fillols, prades, joch, nyer, arboussols, baillestavy…
    ├── Agenda ............................ (quand la commune en publie un)
    └── Documents ......................... fillols-documents, villefranche-de-conflent-documents…
```

### Les chiffres (2 031 entrées dans les flux fabriqués, relevées le 18 décembre 2026)

| Ce que c'est | Nombre | Part |
|---|---:|---:|
| Délibérations | 1 319 | 65 % |
| Conseil (procès-verbaux, comptes rendus, ordres du jour, convocations) | 254 | 13 % |
| Arrêtés et actes | 233 | 11 % |
| Annonces (actualités) | 100 | 5 % |
| Agenda | 79 | 4 % |
| Bulletins municipaux | 46 | 2 % |

Les plus gros flux :

| Flux | Entrées |
|---|---:|
| Villefranche-de-Conflent, documents | 526 |
| CC Conflent Canigó, actes | 508 |
| Corneilla-de-Conflent, documents | 290 |
| Fuilla | 131 |
| Campôme | 80 |

D'autres constats :

- **Les dates.** Dans un flux fabriqué, la date de chaque entrée est le jour où la fabrique l'a vue pour la première fois. Au premier passage, toutes les entrées portent donc la même date. La vraie date (celle de l'événement) n'est écrite qu'au début du texte, sous la forme « Le 26/12/2026. ».
- **Les titres.** Seuls 532 titres de documents sur 1 096 contiennent une année : « Compte rendu du conseil du 6 octobre », sans dire de quelle année.
- **Les catégories.** Une même chose porte plusieurs noms selon le site :
  - « Délibérations » et « Délibérations du conseil communautaire » ;
  - « Comptes rendus », « Procès-verbaux » et « Conseils municipaux ».

  La balise `<category>` existe dans les flux, mais l'appli ne la lit pas.
- **La commune.** Dans l'agenda de l'office de tourisme, elle est seulement en fin de titre (« … · PRADES »). Prades a 24 événements, Vinça 7, Villefranche 5.

---

## 3. Ce qu'un habitant veut faire

| N° | Situation | Ce qu'il attend |
|---|---|---|
| 1 | « Il se passe quelque chose de grave ? » | Le voir tout de suite, en haut, sans chercher. |
| 2 | « Quoi de neuf chez moi ? » | Les annonces de sa mairie et de la CC, les plus récentes d'abord. |
| 3 | « Qu'est-ce qu'on fait ce week-end ? » | Les événements à venir, par date, près de chez lui. |
| 4 | « Qu'a décidé le conseil sur l'eau ? » | Retrouver un document par un mot, une année, un type. |
| 5 | « Prévenez-moi seulement de l'important » | Une notification pour une coupure d'eau, pas pour 30 délibérations. |
| 6 | « J'arrive dans la commune » | Choisir sa commune en un geste, sans parcourir 20 sources. |

---

## 4. Ce qui ne va pas aujourd'hui

1. **Tout est mêlé.**
   - Sur l'accueil, une délibération sur un emprunt passe au même rang qu'une coupure d'eau.
   - Les puces filtrent par source, jamais par nature (annonce, événement, document).
   - Avec les 508 actes de la CC, les annonces disparaîtraient sous les PDF.
2. **Les dates trompent.** Dans les flux fabriqués, « Aujourd'hui » veut dire « vu aujourd'hui ». Un événement de la semaine prochaine et un PV de 2023 peuvent porter la même date.
3. **L'agenda n'en est pas un.**
   - Les événements sont rangés par date de publication, pas par date de l'événement.
   - Ceux qui sont passés restent affichés.
4. **Les notifications sont tout ou rien par source.** Suivre la cloche de Villefranche, c'est accepter des dizaines de notifications de délibérations. Pour éviter ça, il ne reste qu'à couper la source entière.
5. **Les documents sont introuvables.**
   - « Documents publiés » est une longue liste par source, sans recherche, sans tri par type et sans année.
   - Beaucoup de titres n'ont pas d'année.
6. **Les catégories ne se ressemblent pas** d'une commune à l'autre. L'appli ne peut donc pas les réunir telles quelles.
7. **Les sources départementales sont trop larges.** Le flux de la préfecture parle surtout d'autres communes que la nôtre : recueils d'actes, arrêtés de circulation.
8. **L'appli est pensée pour 3 sources.** Avec une vingtaine de communes, l'écran « Sources », les puces de l'accueil et les canaux de notification deviennent longs.

---

## 5. Les propositions

Pour chaque proposition :

- **Appli** : ce qui changerait dans l'appli.
- **Flux** : ce qu'il faudrait de `flux-conflent` (je ne fais que le proposer, je n'y touche pas d'ici).
- **Priorité** : 1 = d'abord.

### P1. Quatre rubriques, partout les mêmes — priorité 1

Chaque entrée appartient à une seule rubrique :

- **Alertes**
- **Annonces**
- **Agenda**
- **Documents**, avec un type :
  - *Conseil* : procès-verbal, compte rendu, ordre du jour, convocation ;
  - *Délibérations* ;
  - *Arrêtés* ;
  - *Bulletins* ;
  - *Autres*.

**Appli** : ranger chaque annonce dans une rubrique.

- En attendant le flux, la règle se devine :
  - un flux `-documents` ou `-actes` va en *Documents* ;
  - un flux `-agenda` va en *Agenda* ;
  - les autres vont en *Annonces* ;
  - le type se devine d'après les mots du titre.
- Ce vocabulaire sert ensuite aux onglets (P2), aux filtres (P4) et aux notifications (P5).

**Flux** : écrire la rubrique et le type dans chaque entrée (voir § 6), avec les mêmes mots pour toutes les communes.

### P2. Trois onglets en bas : Fil, Agenda, Documents — priorité 1

![Fil](propositions/p1-fil-clair.svg)

C'est le modèle du guide du kit (§ 6) : à partir de trois parties, une barre d'onglets en bas, avec une icône et un mot par onglet. L'en-tête « Mairie Poppins » avec ⚙ reste sur le premier onglet.

- **Fil** : la carte « Alertes en cours », puis les annonces seulement. En bas, un petit encart « Aussi cette semaine » dit, par exemple, « 3 événements à l'agenda » et « 5 nouveaux documents », et y mène d'un toucher.
- Les puces restent : Tout, les sources suivies, Alertes.
- Ce qui ne change pas : l'écran Annonce, l'écran d'une source et les Réglages.
- La mention « non officielle » reste sur le Fil, comme le veut le cahier des charges.

**Flux** : rien de plus que P1.

*Ce qui manque au kit* : il n'a pas de barre d'onglets toute faite. Il faudrait la faire dans l'appli, ou la demander au kit.

### P3. Un vrai agenda — priorité 1

![Agenda](propositions/p2-agenda-clair.svg)

- Les événements sont rangés **par date de l'événement**, en trois groupes : *Cette semaine*, *La semaine prochaine*, *Plus tard*. Un pavé montre le jour et le mois.
- Ce qui est passé disparaît de lui-même, et reste lisible depuis l'écran de la source.
- Deux puces :
  - **Mes communes** (par défaut) : les sources suivies ;
  - **Tout le Conflent** : avec l'office de tourisme et le parc.
- Sous chaque titre : la commune et le lieu (« Prades · église Saint-Pierre »).

**Flux** :

- donner la date de début et de fin de l'événement (`ev:startdate`, `ev:enddate`), et le lieu (`ev:location`) ;
- donner la commune à part, et non plus en fin de titre.

En attendant, l'appli peut lire le « Le 26/12/2026. » du début du texte.

### P4. Des documents qu'on retrouve — priorité 2

![Documents](propositions/p3-documents-clair.svg)

- Une **recherche** dans les titres : « budget », « eau », « cantine ». Elle se fait dans le téléphone, sans réseau.
- Des **puces par type** : Tous, Conseil, Délibérations, Arrêtés, Bulletins.
- Un **groupe par année**. Sous le titre, la source et la date de la séance.
- Par défaut, l'onglet montre les sources suivies. L'écran d'une source garde sa propre liste.
- Toujours pas de téléchargement d'avance : un PDF se télécharge au toucher.

**Flux** : donner la **date du document** (date de la séance ou de l'arrêté) au lieu de la date où il a été vu, ou au moins l'année.

### P5. « Me prévenir pour », réglable rubrique par rubrique — priorité 1

![Me prévenir pour](propositions/p4-source-me-prevenir-clair.svg)

Sur l'écran d'une source, les interrupteurs proposés sont les suivants, avec leur réglage par défaut :

| Interrupteur | Par défaut | Pourquoi |
|---|---|---|
| Les annonces | **oui** | C'est l'essentiel. |
| L'agenda | non | Il se consulte plutôt qu'il ne prévient. Plus tard : un rappel la veille. |
| Le conseil municipal | **oui** | Peu nombreux et utiles : ordre du jour, compte rendu. |
| Les arrêtés et délibérations | non | Ce sont eux qui font « trop de notifications ». |
| Le bulletin | **oui** | Quelques-uns par an. |

- La **cloche** en haut reste l'interrupteur général de la source.
- Les alertes gardent leurs propres seuils (dès le jaune, dès l'orange).
- « Ses annonces dans le Fil » remplace « Suivre » pour l'accueil. L'agenda et les documents de la source restent dans leurs onglets.
- Une seule ligne n'apparaît que si la source publie cette rubrique. Une mairie sans bulletin n'a pas d'interrupteur « bulletin ».

**Flux** : rien de plus que P1.

### P6. Premier lancement : « Ta commune ? » — priorité 2

![Ta commune ?](propositions/p5-premier-lancement-clair.svg)

- Au premier lancement, une liste des communes avec une recherche.
- On en choisit une ou plusieurs. L'appli suit alors leur mairie, la CC Conflent Canigó et les alertes du département.
- Le reste se trouve plus tard dans Réglages, puis Sources.
- Aujourd'hui, Fillols est suivie d'office. Ce choix la remplacerait.

**Flux** : le catalogue (§ 6) donne la liste des communes et de leurs flux.

### P7. L'écran « Sources » pour une vingtaine de communes — priorité 3

- Une **recherche** en haut.
- Les communes suivies en premier, puis les autres par ordre alphabétique.
- Une commune devient **une seule ligne**, même si elle a plusieurs flux (actualités, agenda, documents). Ses flux se règlent sur son écran (P5).
- Pas de maquette pour l'instant : c'est l'écran 22 avec une recherche. Je la ferai si la proposition est gardée.

### P8. Ne garder que ce qui concerne le coin — priorité 3

- Pour la préfecture, l'appli ne montrerait que les entrées qui citent une commune suivie, le Conflent ou tout le département (sécheresse, vigilance).
- Le reste resterait visible sur l'écran de la source.

**Flux** : un champ « communes concernées » quand la fabrique sait le lire, ou ce tri fait directement dans la fabrique.

### P9. Un premier suivi en douceur — priorité 2

- Quand on se met à suivre une source qui a des centaines de documents, rien n'est notifié (c'est déjà la règle) et rien ne s'affiche comme « Nouveau ».
- Seules les entrées des 30 derniers jours vont dans le Fil. Les autres restent dans *Documents*.

---

## 6. Ce qu'on pourrait demander à `flux-conflent`

Ce sont des propositions à faire dans le dépôt `auborddulit/flux-conflent`. Je ne le modifie pas d'ici.

### 6.1. Une entrée plus parlante (RSS standard, rien d'exotique)

```xml
<item>
  <title>Concert de la chorale</title>
  <link>https://…</link>
  <guid>tourisme-conflent-canigo-agenda-…</guid>
  <pubDate>Fri, 18 Dec 2026 09:00:00 +0100</pubDate>   <!-- date où elle a été vue : ne change pas -->
  <category domain="rubrique">agenda</category>          <!-- alertes | annonces | agenda | documents -->
  <category domain="type">conseil</category>             <!-- documents seulement : conseil | deliberations | arretes | bulletins | autres -->
  <category domain="commune">66149</category>            <!-- code INSEE de la commune (ici Prades) -->
  <ev:startdate>2026-12-20T18:00:00+01:00</ev:startdate> <!-- agenda : début -->
  <ev:enddate>2026-12-20T20:00:00+01:00</ev:enddate>     <!-- agenda : fin, si connue -->
  <ev:location>Prades, église Saint-Pierre</ev:location>
  <dc:date>2026-10-06</dc:date>                           <!-- documents : date de la séance ou de l'acte -->
</item>
```

- `ev:` est le petit vocabulaire « événement » du RSS (*mod_event*), et `dc:date` vient du vocabulaire *Dublin Core*. Les deux sont connus et facultatifs : un lecteur RSS qui ne les connaît pas les ignore.
- L'appli continuerait de lire un flux sans ces balises, en devinant comme aujourd'hui.

### 6.2. Un catalogue des flux

Ce serait un seul fichier, par exemple `catalogue.json`, qui liste chaque flux avec :

- son nom ;
- sa commune et son code INSEE ;
- ses rubriques ;
- l'identifiant de sa fiche dans l'annuaire du service public.

L'appli le lirait au plus une fois par semaine. **On ajouterait une commune sans nouvelle version de l'appli.**

Ce catalogue toucherait à une règle de `CLAUDE.md` : « l'adresse de chaque source est définie à un seul endroit ». L'adresse du catalogue, elle, resterait dans `Adresses.kt`.

### 6.3. Les mêmes mots partout

C'est la fabrique qui ramènerait les catégories des sites à la liste de P1. Par exemple, « Délibérations du conseil communautaire » deviendrait « deliberations ». L'appli n'aurait plus à deviner.

---

## 7. Ordre proposé

Chaque étape aurait sa branche, sa demande de fusion et ses maquettes validées avant d'écrire le code.

1. **Rubriques et notifications** (P1 et P5) : c'est ce qui soulage le plus, tout de suite, même sans changer le flux.
2. **Onglets et agenda** (P2, P3 et P9).
3. **Documents** (P4).
4. **Côté `flux-conflent`** (§ 6.1 et 6.3), puis l'appli lit les nouvelles balises.
5. **Catalogue, premier lancement et écran Sources** (§ 6.2, P6 et P7).
6. **Tri départemental** (P8).

---

## 8. Questions ouvertes

1. **Le cahier des charges décrit un accueil en une seule liste.** P2 le changerait. Si P2 est gardé, il faudra mettre à jour le cahier (écran « Accueil », et « Suivre sur l'accueil » sur l'écran d'une source) avant de coder.
2. **Le rappel de l'agenda « la veille »** demande une vérification de plus le soir. Est-ce qu'on le garde pour plus tard ?
3. **Le premier lancement** : faut-il garder Fillols comme choix par défaut (on peut passer l'écran), ou obliger à choisir ?
4. **Le catalogue** : est-ce que la règle « une adresse à un seul endroit » s'applique au catalogue lui-même, ou à chaque flux qu'il liste ?

---

## 9. Décision (18 décembre 2026)

Gardées : P1 et P5 (rubriques et notifications), P2, P3 et P9 (onglets Fil et Agenda), P4 (onglet Documents), P6 et P7 (« Ta commune ? » et écran Sources), avec le catalogue de `flux-conflent`. P8 (tri départemental) reste en attente.

Ordre : celui du § 7. Chaque étape commencera par mettre à jour le cahier des charges et par des maquettes à valider.
