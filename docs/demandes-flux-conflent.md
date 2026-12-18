# Demandes à `flux-conflent`

*Rédigé le 18 décembre 2026 dans `auborddulit/mairie-poppins`, à partir de `docs/analyse-navigation.md` (§ 6). À donner à une session ouverte sur `auborddulit/flux-conflent`.*

## Pour la personne : à quoi sert ce document

L'appli range déjà les annonces en rubriques (annonces, agenda, conseil, actes, bulletin), mais elle **devine** : elle lit les mots des catégories et des titres. Elle se trompe parfois, et chaque nouvelle commune apporte ses propres mots.

Ce document demande à la fabrique de flux d'**écrire elle-même** ces renseignements dans chaque entrée, avec des mots fixes. L'appli n'aura plus à deviner.

- Rien ne casse : les balises demandées sont facultatives. Un lecteur RSS qui ne les connaît pas les ignore, et l'appli actuelle continue de marcher (vérifié, voir § 5).
- L'appli lira ces balises dans une étape à venir. En attendant, elle devine comme aujourd'hui.

---

## Pour la session sur `flux-conflent`

Suis le `CLAUDE.md` de `flux-conflent` (une branche, une demande de fusion en français, essais avec des pages inventées, README à jour, fabrication au vert).

**Demande A** (§ 1 à 6) : une seule demande de fusion. **Demande B** (§ 7, catalogue) : plus tard, seulement si la personne la valide.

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

### 7. Demande B, plus tard : un catalogue des flux

**À ne faire qu'après accord de la personne, dans une autre demande de fusion.** Le catalogue servira à l'étape « Ta commune ? » de l'appli.

C'est un fichier `catalogue.json` publié à côté des flux (`https://auborddulit.github.io/flux-conflent/catalogue.json`), fabriqué depuis `SOURCES` :

```json
{
  "version": 1,
  "flux": [
    {
      "id": "fillols-documents",
      "nom": "Fillols · documents",
      "adresse": "https://auborddulit.github.io/flux-conflent/fillols-documents.xml",
      "commune": "66078",
      "rubriques": ["documents"],
      "site": "https://www.fillols.fr/"
    }
  ]
}
```

- `commune` est absente pour un flux qui n'en a pas.
- `rubriques` donne les rubriques qu'on peut trouver dans le flux (§ 2.1).
- Les vrais flux RSS notés dans le README (« Flux d'origine » : Catllar, Vinça…) pourraient y figurer aussi. Leur `adresse` serait alors celle du site, et `fabrique: false`.
- Essai : le fichier se relit, chaque `id` est unique, chaque `adresse` est celle d'un flux publié, et chaque `commune` a 5 chiffres.

---

## Une fois fait

Donne à la conversation de Mairie Poppins :

- le numéro de la demande de fusion fusionnée ;
- une ligne qui dit quels flux ont les nouvelles balises.

L'appli pourra alors les lire.
