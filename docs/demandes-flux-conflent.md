# Demandes à `flux-conflent`

*Rédigé le 18 décembre 2026 dans `auborddulit/mairie-poppins`, à partir de `docs/analyse-navigation.md` (§ 6). À donner à une session ouverte sur `auborddulit/flux-conflent`.*

## Pour la personne : à quoi sert ce document

L'appli range déjà les annonces en rubriques (annonces, agenda, conseil, actes, bulletin), mais elle **devine** : elle lit les mots des catégories et des titres. Elle se trompe parfois, et chaque nouvelle commune apporte ses propres mots.

Ce document demande à la fabrique de flux d'**écrire elle-même** ces renseignements dans chaque entrée, avec des mots fixes. L'appli n'aura plus à deviner.

Il demande aussi un **catalogue** : la liste des communes et de leurs flux. L'appli en a besoin pour « Ta commune ? » et l'écran Sources, et une nouvelle commune arrivera alors sans nouvelle version de l'appli.

- Rien ne casse : les balises demandées sont facultatives. Un lecteur RSS qui ne les connaît pas les ignore, et l'appli actuelle continue de marcher (vérifié, voir § 5).
- L'appli lira ces balises dans une étape à venir. En attendant, elle devine comme aujourd'hui.

---

## Pour la session sur `flux-conflent`

Suis le `CLAUDE.md` de `flux-conflent` (une branche, une demande de fusion en français, essais avec des pages inventées, README à jour, fabrication au vert).

**Demande A** (§ 1 à 6) : une demande de fusion. **Demande B** (§ 7, catalogue) : une seconde demande de fusion, validée par la personne. **Demande C** (§ 8, l'heure et le lieu des événements, ajoutée le 22 décembre 2026) : une troisième demande de fusion. **Demande D** (§ 9, une copie réduite des vrais flux pour la version web, ajoutée le 22 décembre 2026) : une quatrième demande de fusion ; elle ne dépend pas de la demande C.

Ce qui suit a été relevé sur la branche `main` de `flux-conflent` au commit `8506759` et sur les flux publiés le 18 décembre 2026.

### 1. Où ça se passe

- `fabrique.py`, `ecrire_flux` (vers la ligne 449). Elle écrit pour l'instant, pour chaque entrée :
  - un seul `<category>`, qui vient de `e["categorie"]` ;
  - en tête de la `<description>`, « Le jj/mm/aaaa. », qui vient de `e["date_evenement"]`.
- `fabrique.py`, `precedent` (vers la ligne 443). Elle relit l'ancien flux avec `item.findtext("category")`. **Attention :** elle lit le premier `<category>` venu. Voir § 4.
- `fabrique.py`, lignes 35 à 38. C'est là que sont déclarés les espaces de noms (`media`, `atom`). Deux sont à ajouter : `ev` et `dc`.
- `lecteurs.py`. Une entrée y est un dictionnaire (`guid`, `titre`, `lien`, `extrait`, `date_evenement`, `pdfs`, `categorie`). Les nouveaux renseignements y entrent comme des clés facultatives (§ 3).
- `SOURCES` (dans `fabrique.py`). C'est là que se donne la commune d'un flux (§ 2.3).

### 2. Ce qu'il faut écrire dans chaque `<item>`

Exemple : une entrée de `tourisme-conflent-canigo-agenda.xml`, après le changement. Les lignes marquées « nouveau » sont à ajouter.

```xml
<rss version="2.0"
     xmlns:atom="http://www.w3.org/2005/Atom"
     xmlns:media="http://search.yahoo.com/mrss/"
     xmlns:ev="http://purl.org/rss/1.0/modules/event/"
     xmlns:dc="http://purl.org/dc/elements/1.1/">
  …
  <item>
    <title>CONCERT DE LA CHORALE · PRADES</title>         <!-- inchangé -->
    <link>https://…</link>
    <guid isPermaLink="false">tourisme-conflent-canigo-fma123</guid>
    <pubDate>Fri, 18 Dec 2026 09:00:00 +0100</pubDate>   <!-- inchangé : date où l'entrée a été vue -->
    <category>Agenda</category>                           <!-- inchangé, et toujours en premier -->
    <category domain="rubrique">agenda</category>         <!-- nouveau -->
    <category domain="commune">66149</category>           <!-- nouveau -->
    <description>Le 20/12/2026.</description>             <!-- inchangé -->
    <ev:startdate>2026-12-20</ev:startdate>               <!-- nouveau -->
    <ev:location>Prades</ev:location>                     <!-- nouveau -->
  </item>
```

Exemple : un document de `py-documents.xml`.

```xml
  <item>
    <title>Compte rendu du conseil municipal du 03/06/2021</title>
    …
    <category>Comptes rendus</category>
    <category domain="rubrique">documents</category>      <!-- nouveau -->
    <category domain="type">conseil</category>            <!-- nouveau -->
    <category domain="commune">66155</category>           <!-- nouveau -->
    <dc:date>2021-06-03</dc:date>                         <!-- nouveau -->
    <media:content url="https://…pdf" type="application/pdf" medium="document"/>
  </item>
```

#### 2.1. `<category domain="rubrique">` : toujours, une seule fois

Il prend une seule de ces quatre valeurs, en minuscules et sans accent :

| Valeur | Pour |
|---|---|
| `annonces` | les actualités, les communiqués |
| `agenda` | ce qui a lieu un jour donné (fête, réunion, séance du conseil annoncée d'avance) |
| `documents` | les PDF publiés : comptes rendus, délibérations, arrêtés, bulletins |
| `alertes` | la vigilance météo, les crues, les feux |

#### 2.2. `<category domain="type">` : pour les documents, et pour une séance du conseil dans l'agenda

Il prend une seule de ces valeurs :

| Valeur | Pour |
|---|---|
| `conseil` | comptes rendus, procès-verbaux, convocations, ordres du jour du conseil |
| `deliberations` | délibérations (de la commune ou de la CC) |
| `arretes` | arrêtés, décisions du maire, recueils des actes administratifs |
| `bulletins` | bulletin, gazette, journal ou lettre de la commune |
| `autres` | un document qu'on ne sait pas ranger |

Il n'y a pas de type pour les annonces ni pour les alertes.

#### 2.3. `<category domain="commune">` : quand l'entrée concerne une commune précise

- Sa valeur est le **code INSEE** de la commune (5 chiffres), pas son code postal.
- Dans `SOURCES`, ajouter à chaque flux de commune une clé, par exemple `"insee": "66078"`.
- Le flux de l'office de tourisme couvre plusieurs communes. Là, la commune se lit dans le lieu de chaque entrée (`.location`). On écrit le code seulement si le lieu est exactement une commune du tableau ci-dessous ; sinon, rien.
- Les flux de la CC, du parc, de la préfecture et des alertes n'ont pas de commune.

Codes relevés le 18/12/2026 dans l'annuaire du service public (champ `code_insee_commune` des fiches « Mairie - … ») :

| Commune | Code | Flux |
|---|---|---|
| Arboussols | 66007 | `arboussols` |
| Baillestavy | 66013 | `baillestavy` |
| Campôme | 66034 | `campome-documents` |
| Catllar | 66045 | — (vrai flux RSS, pas fabriqué) |
| Codalet | 66052 | `codalet-documents` |
| Corneilla-de-Conflent | 66057 | `corneilla-de-conflent`, `corneilla-de-conflent-documents` |
| Fillols | 66078 | `fillols`, `fillols-documents` |
| Fuilla | 66085 | `fuilla-documents` |
| Joch | 66089 | `joch`, `joch-documents` |
| Marquixanes | 66103 | `marquixanes-documents` |
| Nohèdes | 66122 | `nohedes-documents` |
| Nyer | 66123 | `nyer` |
| Oreilla | 66128 | `oreilla-documents` |
| Prades | 66149 | `prades` |
| Py | 66155 | `py-documents` |
| Ria-Sirach | 66161 | `ria-sirach-documents` |
| Villefranche-de-Conflent | 66223 | `villefranche-de-conflent-documents` |

Pour une commune ajoutée plus tard, son code se trouve de la même façon dans l'annuaire du service public.

#### 2.4. `ev:startdate`, `ev:enddate`, `ev:location` : pour l'agenda

- Ces balises viennent du module « événement » du RSS (*mod_event*). Son espace de noms est `http://purl.org/rss/1.0/modules/event/`.
- Les dates s'écrivent `AAAA-MM-JJ`, avec l'heure seulement si la page la donne (`2026-12-20T18:00:00+01:00`).
- `ev:startdate` est toujours là quand la date est connue (aujourd'hui, `date_evenement`).
- `ev:enddate` n'est là que pour un événement de plusieurs jours. Le parc l'annonce dans « Du 15/12/2026 au 15/01/2027 ».
- `ev:location` porte le lieu, quand la page le donne (l'office de tourisme le donne).
- **Ne pas toucher au titre** : « … · PRADES » reste dans le titre pour l'instant, car l'appli actuelle ne lit pas encore `ev:location`.
- **Garder aussi « Le jj/mm/aaaa. »** (ou « Du … au … ») en tête de la description : l'appli actuelle le lit.

#### 2.5. `dc:date` : pour les documents

- C'est la date de la séance ou de l'acte, quand la fabrique la connaît : dans le titre (« du 03/06/2021 », « 17 décembre 2026 », « 12.06.2025 ») ou sur la page.
- Sa forme est `AAAA-MM-JJ`. On peut écrire `AAAA-MM` si on ne connaît que le mois, ou `AAAA` si on ne connaît que l'année.
- La balise vient du *Dublin Core*. Son espace de noms est `http://purl.org/dc/elements/1.1/`.
- **`pubDate` ne change pas** : elle reste la date où la fabrique a vu l'entrée la première fois.
- Si on ne connaît pas la date de la séance ou de l'acte, on n'écrit rien. Ne jamais mettre la date du jour à la place.

### 3. Les mêmes mots partout : de la catégorie du site à la rubrique

La fabrique ramène elle-même la catégorie de chaque site à la rubrique et au type. Le mieux est **une seule fonction**, par exemple `ranger(source, entree) -> (rubrique, type)` dans `fabrique.py`, appelée par `ecrire_flux`. Les lecteurs (`lecteurs.py`) n'ont alors rien à changer, sauf pour donner `date_fin`, `lieu` et `date_document` quand ils les connaissent.

Voici toutes les catégories trouvées dans les flux publiés le 18/12/2026 :

| Catégorie écrite aujourd'hui | Flux | `rubrique` | `type` |
|---|---|---|---|
| Calendrier | fillols | agenda | `conseil` si le titre commence par « Conseil municipal », sinon aucun |
| Actualités | fillols, joch, nyer, arboussols | annonces | — |
| L'info | prades | annonces | — |
| A la une | corneilla-de-conflent | annonces | — |
| Agenda, Agenda · … | tourisme, parc | agenda | — |
| Comptes rendus | arboussols, py | documents | conseil |
| Comptes rendus du conseil | marquixanes | documents | conseil |
| Comptes rendus du conseil municipal | fillols-documents | documents | conseil |
| Conseils municipaux | campome-documents | documents | conseil |
| Procès-verbaux | baillestavy, corneilla, fuilla, nyer, villefranche | documents | conseil |
| Convocations | py-documents | documents | conseil |
| Ordres du jour | villefranche-de-conflent-documents | documents | conseil |
| Délibérations | corneilla, fuilla, joch, nohedes, villefranche | documents | deliberations |
| Délibérations du conseil communautaire | cc-conflent-canigo-actes | documents | deliberations |
| Arrêtés | campome, corneilla, fuilla, nohedes, villefranche | documents | arretes |
| Décisions du maire | corneilla-de-conflent-documents | documents | arretes |
| Documents officiels et arrêtés | fillols-documents | documents | arretes |
| Recueil des actes administratifs | prefecture-66 | documents | arretes |
| La Fulla | fillols-documents | documents | bulletins |
| La gazette, Gazette | arboussols, campome-documents | documents | bulletins |
| Codalet Infos | codalet-documents | documents | bulletins |
| Fuilla infos | fuilla-documents | documents | bulletins |
| Bulletin municipal | ria-sirach-documents | documents | bulletins |
| Affichage | nohedes-documents | documents | d'après le titre, sinon `autres` |
| Documents | oreilla-documents | documents | d'après le titre, sinon `autres` |
| Communiqués de presse | prefecture-66 | annonces | — |
| Sécheresse | prefecture-66 | annonces | — |
| Vigilance météo | vigilance-66 | alertes | — |
| Vigilance crues, Hauteur d'eau | crues-tet | alertes | — |
| Feux de forêt | feux-66 | alertes | — |

- **« D'après le titre »** : on cherche, sans tenir compte des accents ni des majuscules :
  - « conseil municipal », « compte rendu », « procès-verbal », « convocation » ou « ordre du jour » → `conseil` ;
  - « délibération » → `deliberations` ;
  - « arrêté » ou « décision » → `arretes` ;
  - « bulletin », « gazette » ou « journal » → `bulletins`.
- **Une catégorie inconnue** (nouveau site, site qui change ses mots) ne doit pas faire planter la fabrique :
  - pour un flux de documents (son identifiant finit par « -documents » ou « -actes »), elle donne `documents`, et le type d'après le titre, sinon `autres` ;
  - pour un autre flux, elle donne `annonces`.
  - Le mieux est que le tableau de bord montre ces catégories inconnues, pour compléter la table.

### 4. Ce qui doit rester comme avant

1. **Le `<category>` sans `domain` reste, et il reste le premier.** La fonction `precedent` lit la catégorie avec `findtext("category")`, donc le premier `<category>`. Le plus sûr est de lui faire lire le `<category>` sans attribut `domain`.
2. Les `guid`, `title`, `link`, `pubDate`, `description` et `media:content` ne changent pas. L'appli se sert du `guid` pour savoir ce qui est nouveau : un `guid` changé ferait revenir de vieilles annonces en « Nouveau ».
3. Les flux restent du RSS 2.0 valide. On déclare les espaces de noms `ev` et `dc` avec `ET.register_namespace`, comme `media` et `atom`, pour qu'ils sortent sous ces noms.
4. On n'écrit pas de balise vide : sans valeur, pas de balise.

### 5. Ce que l'appli fait de ces balises

- **Aujourd'hui** (version 0.1), l'appli lit le texte de **tous** les `<category>`, sans regarder `domain`, puis devine avec des mots-clés. Les nouvelles valeurs (`agenda`, `documents`, `conseil`, `deliberations`, `arretes`, `bulletins`, codes INSEE) ne la trompent pas :
  - elles confirment ce qu'elle devine déjà ;
  - ou elles ne correspondent à aucun mot-clé et sont ignorées.
- Les balises `ev:` et `dc:` sont ignorées par la version actuelle.
- **Plus tard**, une étape de l'appli lira :
  - `domain="rubrique"` et `domain="type"` en premier, et ne devinera que s'ils manquent ;
  - `domain="commune"` pour « Ta commune ? » et le tri des sources ;
  - `ev:startdate` et `ev:enddate` pour l'Agenda, au lieu de « Le … » ;
  - `dc:date` pour ranger les documents par année, au lieu de lire le titre.

### 6. Les essais à ajouter (dans `tests/`, avec des données inventées)

Dans `tests/test_fabrique.py`, à côté de `test_flux_pdf_et_date` :

1. **Catégories écrites dans l'ordre.** Une entrée de calendrier de Fillols donne, dans cet ordre :
   - `<category>Calendrier</category>` ;
   - `<category domain="rubrique">agenda</category>` ;
   - `<category domain="commune">66078</category>`.
2. **Séance du conseil dans l'agenda.** « Conseil municipal 15 décembre 2026 », catégorie « Calendrier », reçoit `rubrique=agenda` et `type=conseil`.
3. **Table des mots.** Pour chaque ligne du tableau du § 3, la fonction `ranger` donne la bonne rubrique et le bon type (un essai par ligne, ou un essai qui parcourt la table).
4. **Catégorie inconnue.**
   - « Divers » dans un flux de documents, avec le titre « Compte rendu du 2 mars » : `documents` et `conseil`.
   - « Divers » dans un flux de documents, avec le titre « Plan du village » : `documents` et `autres`.
   - « Divers » dans un flux d'annonces : `annonces`.
5. **Pas de commune** pour `cc-conflent-canigo-actes`, `parc-pyrenees-catalanes-agenda`, `prefecture-66` et les trois flux d'alertes.
6. **Office de tourisme.**
   - Le lieu « PRADES » donne `66149` et `<ev:location>Prades</ev:location>` (ou le lieu tel qu'écrit).
   - Un lieu inconnu donne une `ev:location` mais pas de commune.
7. **Événement de plusieurs jours.** « Du 15/12/2026 au 15/01/2027 » (parc) donne :
   - `<ev:startdate>2026-12-15</ev:startdate>` et `<ev:enddate>2027-01-15</ev:enddate>` ;
   - la description commence toujours par « Du 15/12/2026 au 15/01/2027. ».
8. **Date d'un document.**
   - « Compte rendu du conseil municipal du 03/06/2021 » donne `<dc:date>2021-06-03</dc:date>`.
   - « Bulletin juin 2025 » donne `2025-06`.
   - « Plan du village » ne donne pas de `dc:date`.
   - Dans les trois cas, la `pubDate` ne change pas.
9. **Relecture.** Un flux écrit puis relu par `precedent` garde la même `categorie`, celle d'origine (pas « agenda »), et les mêmes dates.
10. **Espaces de noms.** Le flux écrit commence par une balise `<rss>` qui déclare `xmlns:ev` et `xmlns:dc` (et pas `ns0`, `ns1`), et il se relit sans erreur.

Après la fabrication sur GitHub, ouvrir deux flux publiés (`fillols.xml` et `py-documents.xml`) et vérifier qu'ils ont les nouvelles balises.

### 7. Demande B : un catalogue des flux

**Validée par la personne le 18/12/2026.** C'est une demande de fusion à part, après la demande A (ou en même temps, si c'est plus simple). L'appli s'en servira pour l'écran « Ta commune ? » au premier lancement, et pour l'écran Sources.

- Seule l'adresse du catalogue sera écrite dans l'appli.
- Les adresses des flux viendront du catalogue.
- Les 6 sources que l'appli connaît déjà resteront dans l'appli, en secours, si le catalogue est injoignable.

#### 7.1. Le fichier

C'est `catalogue.json`, publié à côté des flux : `https://auborddulit.github.io/flux-conflent/catalogue.json`.

- Il est refait à chaque fabrication, depuis `SOURCES` et la table des flux d'origine du README. Le mieux est d'en faire une liste dans le code, que le README reprend.
- Il est en UTF-8, et ses clés sont en minuscules sans accent.

```json
{
  "version": 1,
  "sources": [
    {
      "id": "fillols",
      "nom": "Mairie de Fillols",
      "nom_court": "Fillols",
      "genre": "mairie",
      "insee": "66078",
      "annuaire": "d39cfe09-fbf4-471d-aab3-a36fd32fa4d7",
      "site": "https://www.fillols.fr/",
      "flux": [
        {"adresse": "https://auborddulit.github.io/flux-conflent/fillols.xml",
         "rubriques": ["annonces", "agenda"], "fabrique": true},
        {"adresse": "https://auborddulit.github.io/flux-conflent/fillols-documents.xml",
         "rubriques": ["documents"], "fabrique": true}
      ]
    },
    {
      "id": "vinca",
      "nom": "Mairie de Vinça",
      "nom_court": "Vinça",
      "genre": "mairie",
      "insee": "66230",
      "annuaire": "f78c6097-ceef-4e03-9b50-1ed804081550",
      "site": "https://mairiedevinca.fr/",
      "flux": [
        {"adresse": "https://mairiedevinca.fr/feed/", "rubriques": ["annonces"], "fabrique": false}
      ]
    },
    {
      "id": "crues-tet",
      "nom": "Crues de la Têt",
      "nom_court": "Crues",
      "genre": "alerte",
      "alerte": "crues",
      "flux": [
        {"adresse": "https://auborddulit.github.io/flux-conflent/crues-tet.xml",
         "rubriques": ["alertes"], "fabrique": true}
      ]
    }
  ]
}
```

#### 7.2. Une source par commune, pas une par flux

Une **source** est ce que l'habitant suit : une mairie, la CC, une alerte. Elle réunit un ou plusieurs **flux**.

Pour une mairie, la source réunit ses flux fabriqués et ses vrais flux. Par exemple, Ria-Sirach réunit :
- `https://riasirach.fr/feed/` ;
- `https://riasirach.fr/events/feed/` ;
- `ria-sirach-documents.xml`.

| Clé | Toujours ? | Contenu |
|---|---|---|
| `id` | oui | Lettres minuscules, chiffres et tirets. **Ne change jamais** : l'appli range les réglages de la personne sous cet identifiant. |
| `nom`, `nom_court` | oui | En français. `nom_court` sert sur les puces et les notifications. |
| `genre` | oui | `alerte`, `intercommunalite`, `mairie` ou `territoire` (parc, office de tourisme, préfecture, département). |
| `alerte` | alertes seulement | `meteo`, `crues` ou `feux`. |
| `insee` | mairies seulement | Le code INSEE de la commune (tableau du § 2.3 et ci-dessous). |
| `annuaire` | si elle existe | L'`id` de la fiche dans l'annuaire du service public (jeu `api-lannuaire-administration`). L'appli s'en sert pour les infos pratiques. |
| `site` | si il existe | L'accueil du site d'origine. |
| `flux` | oui, au moins un | Pour chaque flux : `adresse`, `rubriques` (les valeurs du § 2.1 qu'on peut y trouver) et `fabrique` (`true` si c'est un flux de la fabrique). |

**Identifiants déjà utilisés par l'appli, à reprendre tels quels :**
- `fillols` ;
- `catllar` ;
- `cc-conflent-canigo` ;
- `crues-tet` ;
- `feux-66` ;
- `vigilance-66`.

Pour les autres communes, l'identifiant est le nom de la commune, sans accent, en minuscules, avec des tirets (`villefranche-de-conflent`, `los-masos`).

**Adresses des deux vrais flux déjà suivis par l'appli :**
- CC Conflent Canigó : `https://www.conflentcanigo.fr/blog-feed.xml` (annonces). Ce n'est pas `cc-conflent-canigo-actes.xml`, qui est un second flux de la même source (documents).
- Catllar : `https://catllar.fr/feed/` (annonces).

#### 7.3. Les mairies à mettre dans le catalogue

Ce sont les communes qui ont au moins un flux vivant, fabriqué ou d'origine.

**On ne liste pas un flux vide, ni un flux figé** (rien depuis plus d'un an, d'après le README). Une commune qui n'a plus aucun flux après ce tri n'est pas listée : c'est le cas de Valmanya. On la listera quand un flux vivra.

Fiches relevées le 18/12/2026 dans l'annuaire du service public (fiche « Mairie - … ») :

| Commune | `insee` | `annuaire` |
|---|---|---|
| Arboussols | 66007 | `816410ce-0434-4fae-91c8-c53f7612b3e3` |
| Baillestavy | 66013 | `8138de40-3bab-4f61-95f2-c23752178cac` |
| Campôme | 66034 | `1571f4bd-f814-4f0a-a1b6-1800c4e03f87` |
| Catllar | 66045 | `91b461da-3bfb-42f8-aaa2-14284eab40a1` |
| Codalet | 66052 | `1c176bbe-b36a-4c0a-b017-9b80471441dd` |
| Corneilla-de-Conflent | 66057 | `b12f5260-c091-4042-b3b3-7b078d14ddfe` |
| Fillols | 66078 | `d39cfe09-fbf4-471d-aab3-a36fd32fa4d7` |
| Fontpédrouse | 66080 | `6a7d381c-a1ef-4e6e-b0b0-bb369964adfd` |
| Fuilla | 66085 | `dfd8f425-2b22-40f6-b3bd-a966ed907243` |
| Joch | 66089 | `f9c7f2ef-8b79-4c1e-8e13-fea7ef0f3421` |
| Los Masos | 66104 | `3e1f3702-0bb2-456c-9e60-04ed89a3180b` |
| Marquixanes | 66103 | `92d2ff6e-2db2-496f-b19f-c0b1a3aa19fa` |
| Nohèdes | 66122 | `303b7236-3c9d-4947-ab71-b1ba8a4ebc98` |
| Nyer | 66123 | `5b096ff3-4b7a-4f57-abab-8ccf31697b9e` |
| Oreilla | 66128 | `26450432-cc03-45d2-9203-30668da69c70` |
| Prades | 66149 | `b02a6925-d253-44df-8963-1fc0e22c47cb` |
| Py | 66155 | `b5f558f0-ad66-4445-a6f2-3a6e29f81eff` |
| Ria-Sirach | 66161 | `4d965aeb-28ea-4378-83ac-f74efe143682` |
| Valmanya | 66221 | `47b4b9d2-b6c0-44ed-ae9f-a16231e8effb` (pas listée pour l'instant) |
| Villefranche-de-Conflent | 66223 | `ff385aab-3f2f-42b9-9c52-05269de41c10` |
| Vinça | 66230 | `f78c6097-ceef-4e03-9b50-1ed804081550` |

- La CC Conflent Canigó : `cc-conflent-canigo`, genre `intercommunalite`, `annuaire` = `512d8839-1409-4986-93ea-0235d973b571`, pas d'`insee`.
- Les sources `territoire` (parc, office de tourisme, préfecture, département) peuvent être listées. L'appli ne les montrera peut-être pas tout de suite.

#### 7.4. Les essais à ajouter

1. Le catalogue se relit en JSON, et sa `version` vaut 1.
2. Chaque `id` est unique et suit la règle (minuscules, chiffres, tirets). Les 6 identifiants du § 7.2 sont présents.
3. Chaque `adresse` d'un flux fabriqué est celle d'un flux déclaré dans `SOURCES`. Chaque flux de `SOURCES` est dans une source du catalogue.
4. Chaque `insee` a 5 chiffres et commence par 66. Chaque source `mairie` a un `insee`, et aucune autre n'en a.
5. Chaque `genre`, `alerte` et `rubriques` prend une valeur des listes ci-dessus.
6. Chaque source a au moins un flux, et aucun flux n'est en double.
7. Un flux marqué vide ou figé dans la table des flux d'origine n'est pas dans le catalogue.

Après la fabrication, ouvrir `catalogue.json` publié et y retrouver Fillols, avec ses deux flux.

### 8. Demande C : l'heure et le lieu des événements

*Ajoutée le 22 décembre 2026 (lot 6 de `docs/analyse-experience.md` de l'appli).*

#### 8.1. Pour la personne : pourquoi

L'appli montre maintenant l'heure et le lieu d'un événement (« Samedi 18 h · église, Fillols ») et propose « Ajouter à mon agenda ». Elle ne **devine jamais** l'heure dans le texte : elle affiche seulement celle que le flux lui donne. Une heure fausse dans un agenda serait pire que pas d'heure du tout, et une erreur se corrige dans la fabrique sans nouvelle version de l'appli.

Relevé sur les flux publiés le 22 décembre 2026 : 67 événements ont une date (`ev:startdate`), **aucun n'a d'heure**. L'office de tourisme donne le lieu (49 événements, une commune à chaque fois) ; Fillols et le parc n'en donnent pas. À Fillols, l'heure est écrite dans le texte de 7 événements sur 17.

#### 8.2. Ce qui est demandé

1. **L'heure dans `ev:startdate`**, au format déjà prévu au § 2.4 : `2026-12-26T15:00:00+01:00`. L'heure est celle d'ici (`Europe/Paris`), avec son décalage (`+01:00` l'hiver, `+02:00` l'été).
   - Quand la page d'origine donne l'heure à part (un champ, une balise), la prendre telle quelle.
   - Sinon, la lire dans le texte **seulement quand il n'y a aucun doute** :
     - le texte ne contient qu'**une seule** heure, ou une seule plage (« de 10h à 17h ») ;
     - elle s'écrit « 18h », « 18 h », « 18h30 », « 18 h 30 », « 18 heures », ou en catalan « a les 15 hores » ;
     - l'heure est possible (0 à 23, minutes 0 à 59).
   - Dans tous les autres cas (deux heures différentes, « ouverture des portes à 20 h, tirage à 21 h », un horaire d'ouverture de mairie cité dans le texte, une séance du conseil sans heure), **ne rien écrire** : `ev:startdate` reste un jour seul.
2. **L'heure de fin dans `ev:enddate`**, seulement pour une plage sans doute (« de 10h à 17h ») : `2026-12-06T17:00:00+01:00`. Pour un événement de plusieurs jours, `ev:enddate` reste une date seule, comme aujourd'hui.
3. **Le lieu dans `ev:location`** pour les mairies, quand le texte le dit sans doute : « à la salle Pepa Bonafé », « dans l'église », « sur la place du village ». L'écrire court, sans l'article du début et **sans le nom de la commune** : `Salle Pepa Bonafé`, `Église`, `Place du village`. L'appli ajoute elle-même la commune (« Salle Pepa Bonafé, Fillols »). Sans certitude, ne rien écrire : l'appli montre alors le nom de la commune.
4. **Rien d'autre ne change** : le titre, « Le jj/mm/aaaa. » en tête de la description, les catégories, les `guid`. Une heure ajoutée ne doit pas changer le `guid` d'une entrée déjà publiée (sinon l'appli la croirait nouvelle).

#### 8.3. Ce que l'appli en fait

- `ev:startdate` avec une heure : « Samedi 15 h » sur la ligne de l'Agenda, « Samedi 26 décembre, 15 h » sur l'écran de l'événement, et un événement à cette heure-là dans l'agenda du téléphone. Sans heure : la journée entière.
- `ev:enddate` avec une heure, le même jour : « de 10 h à 17 h ».
- `ev:location` : « église, Fillols » pour une mairie (la commune n'est pas répétée si le lieu la nomme déjà), « Prades » tel quel pour l'office de tourisme.
- L'appli lit déjà tout cela (`flux/Reperes.kt`, `flux/Agenda.kt`) : rien à attendre de son côté.

#### 8.4. Les essais à ajouter

Avec des pages inventées :

1. « … a les 15 hores » donne `T15:00:00+01:00` en décembre.
2. « le 21 juillet 2026 à 18h30 » donne `2026-07-21T18:30:00+02:00` (heure d'été).
3. « de 10h à 17h » donne un début à 10 h et une fin à 17 h.
4. « Ouverture des portes à 20 h, tirage à 21 h » ne donne **pas** d'heure.
5. Un texte sans heure, et une séance du conseil, ne donnent pas d'heure.
6. « à la salle Pepa Bonafé » donne `<ev:location>Salle Pepa Bonafé</ev:location>` ; un texte sans lieu n'en donne pas.
7. Le `guid` d'une entrée est le même avec et sans heure.

---

### 9. Demande D : une copie réduite des vrais flux, pour la version web

#### 9.1. Pour la personne : pourquoi

Mairie Poppins aura une version web, pour iPhone et ordinateur (cahier des charges, § 3 bis). Un navigateur bloque souvent la lecture d'un autre site. Il lit sans problème les flux de la fabrique, parce que le site web sera à la même adresse de départ (`auborddulit.github.io`).

Il manque donc les 13 flux que l'appli Android lit directement chez la CC, Catllar, le Parc… La fabrique en publiera une copie réduite. Autre avantage : le navigateur de l'habitant ne parle qu'à GitHub, à personne d'autre.

L'appli Android ne change pas : elle continue de lire les flux d'origine.

#### 9.2. Les 13 flux, et ce que chaque site permet

Ce sont les flux « vivant » de `FLUX_ORIGINE` (`catalogue.py`, commit `d180816`). Mentions légales : relevé du 18 décembre 2026 dans le `CLAUDE.md` de `flux-conflent`, complété le 22 décembre 2026 pour Catllar, Vinça, Los Masos et Vernet-les-Bains.

| Copie (`<nom>.xml`) | Flux d'origine | Extrait ? | Ce que disent les mentions légales |
|---|---|---|---|
| `cc-conflent-canigo-copie` | `https://www.conflentcanigo.fr/blog-feed.xml` | **non** | Reproduction interdite sans autorisation écrite |
| `los-masos-copie` | `https://mairiedelosmasos.fr/feed/` | **non** | Reproduction interdite sans autorisation écrite préalable |
| `villefranche-de-conflent-copie` | `https://villefranchedeconflent.fr/feed/` | **non** | Reproduction interdite sans autorisation écrite |
| `fontpedrouse-copie` | `https://fontpedrouse.com/feed/` | **non** | Reproduction interdite sans autorisation |
| `departement-66-copie` | `https://www.ledepartement66.fr/feed/` | **non** | Reproduction interdite sans accord écrit |
| `departement-66-agenda-copie` | `https://www.ledepartement66.fr/agenda/feed/` | **non** | Comme ci-dessus |
| `catllar-copie` | `https://catllar.fr/feed/` | oui | Rien sur la reproduction ; « Copyright » en bas de page |
| `vinca-copie` | `https://mairiedevinca.fr/feed/` | oui | Pas de mentions légales trouvées, seulement une politique de confidentialité, qui n'en parle pas |
| `ria-sirach-copie` | `https://riasirach.fr/feed/` | oui | Pas de mentions légales |
| `ria-sirach-agenda-copie` | `https://riasirach.fr/events/feed/` | oui | Comme ci-dessus |
| `nohedes-copie` | `https://www.nohedes.fr/actualites/index.rss` | oui | Mentions légales vides |
| `parc-pyrenees-catalanes-copie` | `https://www.parc-pyrenees-catalanes.fr/feed/` | oui | Réutilisation permise sans déformer, en citant la source |
| `vernet-les-bains-copie` | `https://newsletter-vernetlesbains.blogspot.com/feeds/posts/default` (Atom) | oui | Pas de mentions légales trouvées |

Avant d'ajouter chaque copie, revérifier le `robots.txt` du site, comme pour toute source. Au moindre doute sur l'extrait : ne pas le mettre.

#### 9.3. Ce qui est demandé

1. **Une copie par flux**, publiée à côté des autres (`https://auborddulit.github.io/flux-conflent/catllar-copie.xml`) et refaite en même temps qu'eux, 4 fois par jour.
2. **Dans chaque entrée** :
   - le titre, le lien et le `guid` d'origine ;
   - la **`pubDate` d'origine**, pas la date où la fabrique a vu l'entrée : ici, le site donne la vraie ;
   - les catégories d'origine : la première d'abord, sans `domain`, comme aujourd'hui, puis `rubrique`, `type` et `commune` (§ 2) ;
   - l'extrait seulement si le tableau dit « oui », à la longueur des autres flux, sans balises, et sans la phrase « L'article … est apparu en premier sur … » de WordPress.
3. **Jamais** : le texte entier (`content:encoded`, `content` en Atom), les images, le nom de l'auteur, les pièces jointes autres que l'adresse des PDF.
4. **Agenda** : écrire `ev:startdate`, `ev:enddate` et `ev:location` seulement si le flux d'origine les donne à part, sans aucun doute. Ne jamais prendre la `pubDate` pour la date de l'événement sans l'avoir vérifié sur plusieurs pages du site.
5. **Une entrée qui disparaît du flux d'origine disparaît de la copie** : si une mairie retire une annonce, on ne la garde pas.
6. **Panne** : comme pour les autres flux, la copie précédente reste en ligne et le tableau de bord le montre. Un flux d'origine qui répond mais n'a aucune entrée n'est pas une panne.

#### 9.4. Le catalogue

Le flux d'origine garde sa place et son adresse ; il reçoit une clé de plus, `copie` :

```json
{"adresse": "https://catllar.fr/feed/", "rubriques": ["annonces"], "fabrique": false,
 "copie": "https://auborddulit.github.io/flux-conflent/catllar-copie.xml"}
```

- **Ne pas ajouter la copie comme un flux à part** : l'appli Android lirait tout en double.
- `version` reste à 1. L'appli déjà installée ignore une clé qu'elle ne connaît pas (`ignoreUnknownKeys`, dans `flux/Catalogue.kt`).
- Le site web lira `copie` quand elle existe, sinon `adresse` si `fabrique` est vrai, et rien d'autre.

#### 9.5. À mettre à jour aussi

Le README dit que « la fabrique ne refait pas » les flux d'origine : ajouter qu'elle en publie une copie réduite pour la version web, et que le vrai flux reste celui à suivre dans un lecteur RSS. La page `index.html` peut ne pas lister les copies, ou les mettre à part.

#### 9.6. Les essais à ajouter

Avec des flux inventés (un RSS de WordPress, un RSS de Wix, un Atom de Blogger) :

1. La copie garde le titre, le lien, le `guid` et la `pubDate` d'origine, aussi depuis Atom (`published`, et le lien `rel="alternate"`).
2. Une copie « sans extrait » n'a aucune `<description>`.
3. Une copie n'a ni `content:encoded`, ni image, ni auteur.
4. Une entrée retirée du flux d'origine n'est plus dans la copie.
5. Chaque flux « vivant » de `FLUX_ORIGINE` a une `copie` dans le catalogue, et aucune copie n'y est listée comme `adresse`.
6. Les six copies marquées « non » sont bien `sans_extrait`.

---

## Une fois fait

Donne à la conversation de Mairie Poppins :

- les numéros des demandes de fusion fusionnées ;
- une ligne qui dit quels flux ont les nouvelles balises ;
- l'adresse du catalogue publié, et le nombre de sources qu'il contient ;
- pour la demande C : combien d'événements ont maintenant une heure, et combien un lieu ;
- pour la demande D : le nombre de copies publiées, et celles qui manquent s'il y en a.

L'appli pourra alors s'en servir.
