# Mairie Poppins — cahier des charges

*Un panneau de sucre aide la nouvelle à passer.* (signature à confirmer)

## 1. Le but

Mairie Poppins rassemble sur le téléphone les annonces publiques de la commune et de la communauté de communes : coupures d'eau, travaux, fermetures, animations, vigilance météo, crues. Elle prévient par une notification, **sans services Google, sans compte et sans traceur**.

C'est une appli **non officielle** : elle le dit sur l'accueil et dans « À propos », et renvoie toujours vers la source. La source fait foi.

## 2. Les sources de départ

| Source | Ce que l'appli lit | Comment |
|---|---|---|
| Mairie de Fillols | Actualités et calendrier de [fillols.fr](https://www.fillols.fr/) | Le flux fabriqué par `flux-conflent` (le site n'a pas de flux RSS, voir § 2 bis) |
| CC Conflent Canigó | Actualités de [conflentcanigo.fr](https://www.conflentcanigo.fr/) | Le flux RSS `https://www.conflentcanigo.fr/blog-feed.xml` |
| Mairie de Catllar | Actualités de [catllar.fr](https://catllar.fr/) | Le flux RSS `https://catllar.fr/feed/` |
| Vigilance Météo-France | Niveau de vigilance des Pyrénées-Orientales (aujourd'hui et demain), phénomène par phénomène, dès le jaune | Le flux `vigilance-66.xml` fabriqué par `flux-conflent` avec sa propre clé de l'API Météo-France, gardée dans ses secrets (question 1, tranchée le 18 décembre 2026) |
| Crues de la Têt | Couleur de vigilance crues du tronçon « Têt » et hauteur d'eau à Marquixanes, juste en aval de Prades | Le flux `crues-tet.xml` fabriqué par `flux-conflent`, d'après le flux RSS officiel de Vigicrues (tronçon MO12) et l'API Hub'Eau Hydrométrie (station Y044401001) |
| Feux de forêt | Danger de feux de forêt du département (aujourd'hui et demain), et accès au massif du Conflent (orange : véhicules interdits sur les pistes ; rouge : accès interdit à tous) | Le flux `feux-66.xml` fabriqué par `flux-conflent`, d'après la Météo des forêts de Météo-France et la carte d'accès aux massifs de la préfecture des Pyrénées-Orientales |

- **PanneauPocket** : les 45 communes de la CC y publient. Ses mentions légales interdisent de reprendre son contenu sans autorisation : l'appli ne le lit **pas** tant que PanneauPocket n'a pas donné son accord par écrit. Un message leur demandant cette autorisation a été rédigé en décembre 2026.
- **Catalogue des flux** (choix du 18 décembre 2026, en attente de `flux-conflent`) : la liste des sources viendra de `https://auborddulit.github.io/flux-conflent/catalogue.json` (`docs/demandes-flux-conflent.md`, § 7), lu au plus une fois par semaine. Une source par commune, qui réunit ses flux fabriqués et ses vrais flux RSS ; une vingtaine de communes au départ. Seule l'adresse du catalogue est écrite dans l'appli ; les six sources de ce tableau y restent, en secours, si le catalogue est injoignable. Une commune ajoutée au catalogue arrive sans nouvelle version de l'appli.
- La fabrique produit aussi un flux pour **Prades** : il arrivera avec le catalogue (pas de ligne « Ajouter une source » : choix de l'étape 4).
- Elle fabrique aussi `fillols-documents.xml` : les PDF publiés sur fillols.fr (comptes rendus, arrêtés, La Fulla). L'appli le lit à chaque vérification de Fillols pour « Documents publiés ».
- **Crues de la Têt** (étape 6) : la station « Prades [Pont amont Seuges] » qu'indiquait ce cahier est sur l'Allier, à Prades en Haute-Loire. Il n'y a pas de station sur la Têt à Prades : l'appli prend **Marquixanes** (choix du 18 décembre 2026). Le flux de Vigicrues garde le même identifiant quand la couleur change ; `flux-conflent` en tire `crues-tet.xml`, qui ajoute une entrée à chaque changement (« Crues de la Têt : vigilance jaune », puis « retour au vert »), avec la hauteur d'eau. Il est refait 4 fois par jour, un peu avant les vérifications de l'appli, et reste vide tant que la Têt est au vert. Données sous Licence Ouverte : l'appli cite « © Vigicrues et Hub'Eau ». Comme toute source ajoutée après les premières, elle n'est ni suivie ni à cloche au départ.
- **Vigilance météo** (question 1, choix du 18 décembre 2026) : l'appli ne s'adresse pas à Météo-France et n'a aucune clé. `vigilance-66.xml` a une entrée par jour, phénomène et couleur (« Vigilance orange vent · vendredi 18 décembre »), avec les heures ; il est refait 4 fois par jour et ne garde que la vigilance en cours : une entrée qui en sort est levée (l'appli garde l'annonce, mais ne la compte plus). Vide quand tout est vert. Données sous Licence Ouverte 2.0 : l'appli cite « Météo-France ». Ni suivie ni à cloche au départ.
- **Feux de forêt** (étape 7, choix du 18 décembre 2026) : `flux-conflent` publie déjà `feux-66.xml`, refait 4 fois par jour. Il n'a d'entrée qu'en saison (de juin à mi-septembre) : une pour le danger de feux à partir de « modéré », une pour le massif du Conflent en orange ou en rouge, avec la période prévue (« prévu du 18/07/2026 au 19/07/2026 »). Il reste vide hors saison et quand le danger est faible. Données sous Licence Ouverte : l'appli cite « Météo-France et préfecture ». Comme les crues, la source n'est ni suivie ni à cloche au départ.
- **Infos pratiques** (horaires, téléphone, e-mail, adresse) : l'API ouverte de l'annuaire du service public (`https://api-lannuaire.service-public.gouv.fr/`, jeu `api-lannuaire-administration`), qui couvre les 45 communes et la CC. Lue au plus une fois par semaine, en ouvrant l'écran d'une source. Depuis le 1er octobre 2025, l'adresse officielle est en `service-public.gouv.fr` ; l'ancienne, en `service-public.fr`, devait fermer le 30 avril 2026 (documentation de data.gouv.fr, lue le 18 décembre 2026). Données sous **Licence Ouverte 2.0** : l'appli cite « Service-Public.gouv.fr / DILA » sur l'écran de la source et, dans « À propos », l'adresse du jeu de données (`https://www.data.gouv.fr/datasets/service-public-gouv-fr-annuaire-de-ladministration-base-de-donnees-locales`). Chaque source est retrouvée par l'identifiant de sa fiche (écrit dans `Sources.kt`).
- Le relevé des 45 communes et des organismes publics du secteur (site, flux RSS, page PanneauPocket) est dans la feuille « Sources publiques du Conflent Canigó ».

## 2 bis. La fabrique de flux (`flux-conflent`)

Certains sites de mairie n'ont pas de flux RSS. Un dépôt public à part, `auborddulit/flux-conflent`, en fabrique un pour chacun :

- 4 fois par jour, GitHub Actions lit les pages publiques du site (pour commencer : Actualités et Calendrier de fillols.fr, et la page d'accueil de prades.com), en respectant leur `robots.txt` et avec un `User-Agent` qui dit qui lit.
- Il écrit un flux RSS par site, publié par GitHub Pages à une adresse fixe (`https://auborddulit.github.io/flux-conflent/<site>.xml`).
- Chaque entrée ne contient que le **titre, la date, un court extrait et le lien** vers la page d'origine, plus les liens des PDF joints. Le flux ne republie ni le texte entier, ni les images, ni les PDF eux-mêmes.
- **Prades** : ses mentions légales réservent tous les droits de reproduction. Son flux ne contient que le **titre, la date et le lien**, sans extrait.
- Si une page ne donne plus aucune entrée (le site a changé), la fabrication échoue et GitHub prévient par e-mail ; le dernier flux bon reste en ligne.
- Mairie Poppins ne lit donc que des flux RSS : les vrais (CC, Catllar) et ceux de la fabrique. Pour l'écran « Annonce », elle va chercher le texte entier sur la page d'origine au moment où on l'ouvre.
- La veille « conseil municipal » de Fillols (dépôt privé `fillols-conseil-municipal`) reste telle quelle.

## 3. Les écrans

Maquettes : `docs/maquettes/` (clair et sombre).

**Premier lancement : « Ta commune ? »** (`57-ta-commune`, `58-ta-commune-recherche`, `59-fil-sans-commune` ; choix du 18 décembre 2026) : avant le Fil, la liste des communes du catalogue, par ordre alphabétique, avec une recherche (« Chercher une commune », sans accents ni majuscules, sur le début des mots). On en coche une ou plusieurs ; « Choisies : Fillols, Prades » et le bouton « Suivre ces 2 communes ». L'appli suit alors leur mairie, la CC Conflent Canigó et les trois alertes, chacune avec sa cloche. **Passer pour l'instant** ne suit que la CC et les alertes : le Fil montre en tête « Aucune mairie suivie pour l'instant » avec « Choisir une commune », qui ouvre l'écran Sources. « Tu pourras changer ce choix dans Réglages. » L'écran ne s'affiche **pas** pour qui a déjà l'appli : ses réglages restent tels quels. Rien n'est notifié ni marqué « Nouveau » pour ce qui était déjà publié.

0. **Trois onglets** (choix du 18 décembre 2026, après l'analyse de la navigation ; guide du kit, § 6 : trois parties ou plus) : une barre en bas, **Fil**, **Agenda**, **Documents**, une icône et un mot chacun. L'en-tête avec le nom de l'appli et la ⚙ reste sur le Fil ; « retour » sur Agenda ou Documents ramène au Fil.
   - **Fil** (`49-fil`) : l'accueil ci-dessous. Il garde les annonces ; les événements de l'agenda et les séances du conseil datées vont dans l'Agenda. En bas de « Tout », **Aussi cette semaine** : le nombre d'événements de la semaine (avec le premier : « Concert de Noël, samedi ») et de documents arrivés ces 7 jours, chacun ouvrant son onglet ; rien s'il n'y a rien.
   - **Agenda** (`50-agenda`, `52-agenda-vide`) : les événements des sources suivies (rubriques « agenda » et « conseil municipal » avec une date), rangés **par date de l'événement** : *Cette semaine* (jusqu'à dimanche), *La semaine prochaine*, *Plus tard*. La date est celle que donne le flux (`ev:startdate` et `ev:enddate`, demandés à flux-conflent), sinon celle écrite en tête du texte des flux fabriqués (« Le 26/12/2026. », « Du 15/12/2026 au 15/01/2027. ») ; sans elle, le jour de publication. Chaque ligne : un pavé jour et mois, le titre, « Samedi · Fillols » (ou « jusqu'au 3 janv. » pour plusieurs jours, et « · conseil municipal » pour une séance), « Nouveau » tant qu'elle n'a pas été ouverte. Ce qui est passé disparaît ; **Voir les événements passés** ouvre les 3 derniers mois, par mois, du plus récent au plus ancien (`51-agenda-passes`). Pas encore de choix « Mes communes · Tout le Conflent » : il viendra avec le catalogue des flux.
   - **Documents** (`54-documents-type`, `55-documents-recherche`, `56-documents-aucun` ; remplace `53-documents-onglet`) : les documents des sources suivies.
     - **Recherche** dans les titres, dans le téléphone, sans accents ni majuscules, chaque mot tapé devant s'y trouver (« Chercher : budget, eau, cantine… »).
     - **Puces** : Tous · Conseil · Actes · Bulletins (choix du 18 décembre 2026 : des mots courts, toutes visibles). Le type est celui que donne le flux (`<category domain="type">`), sinon il se lit dans les catégories du flux puis dans le titre ; « autres » n'est que sous « Tous » ; un document dont rien ne dit le type (une affiche jointe à une annonce) n'est que sous « Tous ».
     - **Par année**, la plus récente d'abord, d'après la date de la séance ou de l'acte que donne le flux (`dc:date`), sinon **l'année écrite dans le titre** (« du 09 juin 2026 », « du 12 septembre 26 », « 12.08.2026 », « 2024 ») ; sans elle, un groupe **Sans date** en bas. La date des flux fabriqués (le jour où la fabrique a vu le document) n'est pas montrée. Dans une année, du plus récent au plus ancien d'après le titre.
     - Sous le titre : la source, et le jour et le mois s'ils sont dans le titre (« Fillols · 15 déc. »). Au-dessus de la liste : « Conseil · 18 documents », « 3 documents pour « fulla » ». Sans résultat : « Aucun document pour « piscine » ».
     - Un toucher télécharge le PDF et l'ouvre.
1. **Accueil** (`01-accueil`) : en-tête du kit (icône, « Mairie **Poppins** », menu ⋮, ⚙). Dessous, des puces pour filtrer : « Tout » (les mairies et l'intercommunalité), « Alertes » (toutes les alertes suivies ensemble), puis une puce par mairie ou intercommunalité suivie, avec son icône. Puis les annonces, de la plus récente à la plus ancienne, sur des cartes :
   - en haut, le rond de la source (son icône), son nom et la date ;
   - « Nouveau » à droite, avec la pastille du kit (fond doux de l'accent), tant que l'annonce n'a pas été ouverte (choix du 18 décembre 2026 : le guide du kit, § 5, plutôt que la pastille à bordure d'abord prévue ici) ;
   - le titre, le début du texte, et une vignette s'il y a une image.
   - En bas : « Vérifié à 12:00 · prochaine vérification vers 18:00 » et « Appli non officielle : la source fait foi. »
   - Menu ⋮ : « Vérifier maintenant », « Tout marquer comme lu ».
   - En ouvrant l'appli, elle vérifie les sources si la dernière vérification date de plus de 3 heures. On peut aussi tirer la liste vers le bas pour vérifier.
   - Une source qui ne répond pas, ou dont le flux est illisible, est signalée par un bandeau au-dessus des annonces ; ses annonces déjà reçues restent affichées.
   - Toucher une carte ouvre l'écran « Annonce » et la marque comme lue.
   - **Carte « Une notification par nouvelle annonce ? »** (`30-accueil-autoriser-notifications`), sur Android 13 et plus, tant que la permission n'est pas donnée : « Autoriser » ouvre la demande d'Android, « Plus tard » la fait disparaître. Elle n'apparaît qu'une fois, après la première vérification.
   - **Alertes en cours** (`35-accueil-crues`, `38-accueil-feux`, `41-accueil-meteo`, `44-accueil-alertes`) : en tête de « Tout » et de « Alertes », une seule carte bordée du rouge de sens du kit (guide, § 3 : il ne change pas avec l'accent), une ligne par alerte, qui ouvre son annonce :
     - vigilance météo dès le jaune, aujourd'hui ou demain, la plus forte : « Vigilance orange vent », « Aujourd'hui · Météo-France » ;
     - feux de forêt dès le massif du Conflent en orange, ou dès le danger « élevé » : « Massif du Conflent en orange », « Véhicules interdits sur les pistes · demain » ;
     - crues de la Têt dès le jaune : « Vigilance crues jaune sur la Têt », « Depuis aujourd'hui à 10:00 · Vigicrues ».
   - Les annonces des alertes (chaque changement de couleur, chaque entrée des flux) ne sont plus dans « Tout » : elles sont sous la puce « Alertes » (`45-accueil-filtre-alertes`), sur l'écran de leur source et en notification (choix du 18 décembre 2026, qui remplace celui de l'étape 6).
   - Seules les sources **suivies** ont leur puce et leurs annonces sur l'accueil. S'il n'y en a aucune : « Aucune source suivie », avec un bouton « Réglages » (`29-accueil-aucune-source`).
   - Maquettes de l'étape 2 : `11-accueil-annonces`, `12-accueil-hors-ligne`, `13-accueil-site-muet`, `14-premiere-verification`, `15-premiere-hors-ligne`.
2. **Annonce** (`02-annonce`) : flèche retour, « Annonce », bouton Partager. La source (un toucher sur son nom ouvre l'écran de la source) et la date, le titre, l'image, le texte entier, les pièces jointes (PDF), et le bouton principal « Voir sur le site d'origine ».
   - **Texte entier** : Catllar le donne dans son flux. Pour les flux fabriqués (Fillols), l'appli lit la page d'origine en ouvrant l'annonce (`16-annonce-chargement`) ; sans réseau (`17-annonce-hors-ligne`) ou si la page a changé (`18-annonce-illisible`), elle montre l'extrait du flux. Le texte lu est gardé sur le téléphone : il se relit sans réseau.
   - **CC Conflent Canigó** : son flux ne donne que le début des annonces (environ 500 caractères). L'appli montre ce début, puis « La suite se lit sur conflentcanigo.fr. » (`19-annonce-cc-debut`) ; la page de la CC, très lourde (environ 1,4 Mo), n'est pas lue.
   - Les liens du texte se touchent et s'ouvrent dans le navigateur.
   - **PDF** : un toucher le télécharge (`20-annonce-pdf`) puis l'ouvre dans le lecteur de PDF du téléphone. S'il n'y en a pas : « Aucune appli pour les PDF », avec « Ouvrir dans le navigateur » (`21-annonce-sans-lecteur-pdf`). Les PDF ouverts restent une semaine dans le cache de l'appli.
   - **Partager** : le titre et le lien de la page d'origine.
3. **Réglages** (`03-reglages`), dans l'ordre du guide du kit :
   - **Sources** (`31-reglages-notifications`) : une seule ligne « Sources suivies », « 3 sur 20 · 2 avec la cloche », qui ouvre l'écran **Sources** (`34-sources`, à la place de `22-reglages-sources` : il y aura une vingtaine de sources). Cet écran range toutes les sources par groupe : **Alertes** en premier, puis **Intercommunalité**, puis les mairies en dernier (les plus nombreuses, celles qu'on fait défiler) : **Tes communes** (celles qui sont suivies) puis **Autres communes · 18**, par ordre alphabétique ; un groupe vide n'apparaît pas (`60-sources-communes`). Une **recherche** en haut (« Chercher une commune ou une source ») réduit la liste, groupes gardés, avec « 2 résultats » (`61-sources-recherche`). Une commune est une seule ligne, même si elle a plusieurs flux. Chaque ligne : icône, nom, « Sur l'accueil » ou « Pas sur l'accueil », et la **cloche** à droite. Toucher la cloche active ou coupe les notifications de cette source seule ; toucher la ligne ouvre l'écran de la source. Pas de ligne « Ajouter une source » pour l'instant (choix de l'étape 4). Les sources de départ (Fillols, Catllar, CC) sont suivies et à cloche au départ ; les suivantes ne le seront pas (« à choisir »).
   - **Adresse du flux** (`24-adresse-flux`, `25-adresse-flux-echec`, `26-adresse-flux-reussi`) : sur l'écran de chaque source, l'adresse lue peut être changée (« Enregistrer et tester ») et l'adresse d'origine rétablie (« Rétablir l'adresse d'origine »). De même pour la station des crues (étape 6). L'appli lit l'adresse pour la tester : elle ne l'enregistre que si c'est un flux RSS ou Atom ; sinon un bandeau dit pourquoi (pas un flux, site muet, adresse incorrecte, pas de connexion) et **rien n'est enregistré**. Une adresse écrite sans « https:// » le reçoit. Avec une nouvelle adresse, l'appli repart de zéro pour cette source, sans marquer « Nouveau » ce qui était déjà publié, et le dit : « Adresse enregistrée : 14 annonces lues. »
   - **Notifications** (`31-reglages-notifications`) : « Vérifié 4 fois par jour, vers 8 h, 12 h, 18 h et 21 h » et « Vérifier » (vérifie tout de suite, dès qu'il y a du réseau, avec les notifications), puis « Seulement avec du réseau. Dernière vérification : aujourd'hui à 12:00. » Si le téléphone bloque les notifications de l'appli, un bandeau « Notifications bloquées » avec « Autoriser », qui ouvre les réglages du téléphone (`32-reglages-notifications-bloquees`).
   - **Apparence** (section commune du kit), puis **L'appli** → « À propos ».
4. **Écran d'une source** (`04-source`, `23-source`, `28-source-sans-infos`) : on y arrive en touchant la source dans Réglages, ou son nom sur une annonce. En haut, le nom et la **cloche** (la même que dans Réglages). Puis, l'un sous l'autre :
   - **Infos pratiques** : horaires (les jours aux mêmes heures sont réunis : « Mardi et vendredi, 8 h – 12 h »), téléphone (« Appeler »), e-mail (« Écrire »), adresse (« Carte » : l'appli de cartes du téléphone, sinon OpenStreetMap dans le navigateur), avec la mention « Source : Service-Public.gouv.fr / DILA · vérifié le 14 déc. ». Elles sont gardées sur le téléphone ; sans réseau et sans infos gardées, un bandeau « Pas de connexion » avec « Réessayer » (`28-source-sans-infos`). Pour une source qui n'est pas une mairie ou une intercommunalité (Météo-France, crues), cette partie n'apparaîtra pas.
   - **Documents publiés** : les PDF de cette source (pour Fillols, ceux de `fillols-documents.xml`, et pour toutes, ceux joints à leurs annonces), du plus récent au plus ancien, avec leur date (sans leur taille : le flux ne la donne pas, choix de l'étape 4). Les 3 plus récents, puis « Voir les 56 documents » qui ouvre la liste entière (`27-documents`). Un toucher télécharge le PDF à ce moment-là (rien n'est téléchargé d'avance) et l'ouvre dans le lecteur de PDF du téléphone.
   - **Les trois alertes ont le même gabarit** (choix du 18 décembre 2026) : **En ce moment** (le rond et l'icône en rouge de sens quand l'alerte compte, sinon neutres), les précisions, les liens « Voir sur… » puis la source des données, **Derniers changements** (un titre court, puis le jour concerné et l'heure d'arrivée : « 18 déc. · aujourd'hui à 10:47 »), et **Cette source**. Les crues ont l'icône de l'eau ; le triangle reste pour les problèmes (site muet, pas un flux…).
   - **Pour les crues** (`36-source-crues`, `37-source-crues-vert`), à la place des infos pratiques et des documents : **En ce moment** (la couleur et depuis quand, ou « Pas de vigilance (vert) » et la date du retour au vert ; la hauteur d'eau à Marquixanes donnée par le flux, avec l'heure de la mesure), les sources citées, « Voir sur Vigicrues », puis **Derniers changements** (un toucher ouvre l'annonce). Le kit n'a pas de couleurs jaune, orange et rouge : la couleur est écrite en toutes lettres.
   - **Pour la vigilance météo** (`42-source-meteo`, `43-source-meteo-vert`) : **En ce moment** (une ligne par jour et phénomène, avec les heures données par Météo-France : « Aujourd'hui · jaune de 6 h à 14 h, orange de 14 h à minuit », ou « Pas de vigilance »), la source citée, « Voir sur Météo-France », puis **Derniers changements**. En anglais, les heures (écrites en français par la fabrique) ne sont pas reprises.
   - **Pour les feux de forêt** (`39-source-feux`, `40-source-feux-hors-saison`) : **En ce moment** (le massif du Conflent et le danger de feux, pour aujourd'hui ou demain, ou « Rien à signaler »), la règle du massif telle que la donne la préfecture, les sources citées (et, hors saison, « de mi-septembre à mai, les sources ne publient rien »), « Carte d'accès aux massifs » et « Météo des forêts », puis **Derniers changements**.
   - **Me prévenir pour** (`46-source-rubriques`, `47-source-rubriques-cloche-coupee`), en tête, seulement pour une source qui publie plusieurs rubriques (aujourd'hui Fillols) : un interrupteur par rubrique, avec ce qu'elle contient. Les annonces (coupures, travaux, fermetures, avis), l'agenda (fêtes, concerts, sorties), le conseil municipal (convocations et procès-verbaux), les arrêtés et délibérations (décisions officielles de la mairie), le bulletin (La Fulla). Tous sont allumés au départ, sauf les arrêtés et délibérations. Cloche coupée, ils sont grisés et ne répondent plus, et leur choix est gardé. Une source à une seule rubrique (Catllar, la CC) garde la cloche seule.
   - **Cette source** : « Suivre sur l'accueil » (oui par défaut), puis « Adresse du flux ». Une source ni suivie ni à cloche n'est plus interrogée du tout, et l'écran le dit.
5. **À propos** : modèle commun du kit (version, quoi de neuf, ce que l'appli envoie sur Internet, licences, code source), plus la mention « non officielle ».

## 4. Les notifications

- L'appli vérifie les sources **4 fois par jour**, vers 8 h, 12 h, 18 h et 21 h, et seulement quand il y a du réseau (WorkManager). Pas de service Google : rien ne pousse les annonces vers le téléphone, c'est l'appli qui va voir.
- **Les notifications se règlent source par source** : la cloche dans Réglages, ou « Me prévenir » sur l'écran de la source. Les deux règlent la même chose.
- **Puis rubrique par rubrique** (choix du 18 décembre 2026, après l'analyse de la navigation, `docs/analyse-navigation.md`) : « Me prévenir pour » sur l'écran de la source. La cloche coupe tout d'un coup. La rubrique est celle que donne le flux (`<category domain="type">`, puis `domain="rubrique"`), sinon elle se lit dans les catégories du flux, puis dans le titre : une convocation au conseil rangée au calendrier va avec le conseil municipal. Les documents publiés (flux de documents) sont notifiés eux aussi, selon leur rubrique, sauf à la première lecture du flux et sauf un PDF déjà joint à une annonce. Toucher la notification d'un document ouvre « Documents publiés » de sa source.
- Une notification par nouvelle annonce, avec le nom de la source et le titre (`33-notifications`) ; pour une source à plusieurs rubriques, le titre de la notification est la rubrique (« Conseil municipal ») et le nom de la source est au-dessus (`48-notifications-rubriques`), rangées sous le nom de leur source (« 2 nouvelles annonces »). Toucher la notification ouvre l'annonce (et la marque comme lue) ; « Marquer comme lu » la fait disparaître sans ouvrir l'appli. Une annonce lue dans l'appli retire sa notification. Chaque source a son propre canal de notification Android, pour qu'on puisse aussi la régler depuis les réglages du téléphone.
- Ne sont notifiées que les vérifications faites en arrière-plan ou par « Vérifier » dans Réglages : une vérification faite sur l'accueil (ouverture, geste vers le bas) montre les annonces à l'écran, sans notification. L'appli se réveille environ toutes les heures et ne va voir les sources que si aucune vérification n'a eu lieu depuis le dernier créneau (8 h, 12 h, 18 h, 21 h).
- Au premier lancement, rien n'est notifié pour les annonces déjà publiées : seules les suivantes le sont. Elles ne sont pas non plus marquées « Nouveau ».
- **Un premier suivi en douceur** (P9 de l'analyse) : quand on se met à suivre une source, ce qu'elle avait déjà publié n'est ni notifié ni marqué « Nouveau », et seules ses annonces des 30 derniers jours vont dans le Fil ; le reste est sur l'écran de la source et dans l'onglet Documents.
- Une vigilance Météo-France ou crues n'est notifiée que lorsque le niveau passe au jaune ou plus, ou change. Pour les feux de forêt, chaque entrée du flux (danger modéré ou plus, massif en orange ou en rouge) est une annonce, notifiée si la cloche est active.

## 5. Règles

- Kotlin, Jetpack Compose, Material 3 et le kit graphisme commun (sous-module `kit-graphisme-app/`, jamais modifié d'ici). Android 8.0 minimum (API 26).
- Identifiant : `io.github.auborddulit.mairiepoppins`.
- Licence AGPL-3.0-or-later. Dessin Arcticons de l'icône : CC BY-SA 4.0.
- Aucun service Google, aucune publicité, aucune mesure d'audience, aucun compte.
- Français et anglais (`values/` en anglais, `values-fr/` en français), **tutoiement**, aucun texte en dur dans le code.
- Chaque requête porte un `User-Agent` qui dit « Mairie Poppins » et sa version. L'appli ménage les sites des communes : 4 vérifications par jour au plus, plus celles que l'utilisateur demande.
- Sans réseau, l'appli montre ce qu'elle a déjà, avec l'heure de la dernière vérification et « Réessayer ».
- Accent par défaut : **Prune** (écart voulu avec le guide, qui dit « Système »).
- Fabrication et publication : la fabrication commune du kit (guide du kit, § 13), version `0.1.N`, APK `MairiePoppins.apk`.

## 6. Vie privée

| Ce qui part | Vers qui | Quand |
|---|---|---|
| Une demande de flux (l'adresse IP du téléphone est vue par le site) | Chaque source suivie : conflentcanigo.fr, catllar.fr, et GitHub Pages pour les flux fabriqués (Fillols, vigilance météo, crues de la Têt, feux de forêt) ; l'appli ne s'adresse ni à Vigicrues, ni à Hub'Eau, ni à Météo-France, ni à la préfecture : c'est la fabrique qui les lit | À chaque vérification |
| Une demande d'image, pour la vignette d'une carte | Le site qui publie l'image (par exemple `static.wixstatic.com` pour la CC) | À la vérification, une seule fois par image ; elle est ensuite gardée, réduite, sur le téléphone |
| Une demande de la page d'une annonce | Le site d'origine de l'annonce | Quand on ouvre une annonce d'un flux fabriqué, une seule fois (le texte est ensuite gardé) |
| Une demande de PDF | Le site qui publie le PDF | Quand on touche un document |
| Une demande des infos pratiques | L'annuaire du service public (`api-lannuaire.service-public.gouv.fr`) | En ouvrant l'écran d'une source, au plus une fois par semaine par source |
| Une demande du flux de documents | GitHub Pages (`fillols-documents.xml`) | À chaque vérification de Fillols |
| Une demande du catalogue des flux | GitHub Pages (`catalogue.json`) | Au premier lancement, puis au plus une fois par semaine |

Rien d'autre : ni position, ni identifiant, ni statistique. Les annonces et les réglages restent sur le téléphone.

## 7. Plus tard (pas dans la première version)

- PanneauPocket, si l'autorisation arrive.
- « Ajouter une source » par adresse de flux RSS, pour les autres communes.
- « Seulement les alertes » : trier les annonces par mots (coupure, travaux, vigilance).
- Un widget pour l'écran d'accueil.

## 8. Questions ouvertes

1. ~~**Vigilance Météo-France**~~ : tranchée le 18 décembre 2026. L'appli lit le flux `vigilance-66.xml` de `flux-conflent`, qui garde la clé dans ses secrets (§ 2).
2. **fillols.fr** n'a pas de flux RSS : la fabrique en fait un (§ 2 bis). Si la mairie en ouvre un, on le prendra à la place. fillols.fr n'affiche ni `robots.txt` ni mentions légales ; prades.com autorise les robots mais réserve la reproduction (d'où son flux sans extrait).
3. **Signature** : « Un panneau de sucre aide la nouvelle à passer. » à confirmer, avec sa version anglaise.
