# Mairie Poppins — consignes pour Claude Code

Appli Android libre et **non officielle** qui rassemble les annonces de la mairie de Fillols, de la CC Conflent Canigó (et de Catllar…) et prévient par notification. Sans services Google, sans compte, sans traceur.

## À lire avant tout

- `docs/cahier-des-charges.md` : il fait foi pour le comportement.
- `docs/maquettes/` : les écrans validés, clair et sombre (01 à 04 : premiers écrans cibles, dépassés depuis ; 05 à 10 : étape 1 ; 44 et 45 : carte « Alertes en cours »).
- Le guide du kit : `kit-graphisme-app/GUIDE-DE-STYLE.md` et `kit-graphisme-app/BRANCHER-LE-KIT.md` (§ 8 : fabrication commune).
- Ordre de priorité : cahier des charges > guide du kit > habitudes. **Si deux documents se contredisent, le dire et demander avant de trancher.**

## Avec qui tu travailles

Je ne suis pas développeur. Je travaille depuis le navigateur et je teste sur un Pixel sous CalyxOS, sans services Google.

- Réponds en français simple, sans jargon ; explique en une phrase tout terme technique indispensable.
- Pour un choix : questions à choix cliquables, ta recommandation en premier, marquée « (recommandé) ».
- **Maquette avant tout écran** qui n'est pas déjà dans `docs/maquettes/` (412 × 915, clair et sombre, vrais textes en français, données inventées), montrée dans la conversation. Outil : `python3 outils/maquettes.py` (voir son en-tête).
- Un petit pas à la fois ; à la fin de chaque étape, un résumé de 3 lignes au plus, puis la suite proposée.
- Si quelque chose échoue, dis-le franchement et propose une solution sans rien tenter avant mon accord.
- Ne me demande jamais de lancer une commande. Si une action de ma part est indispensable (secret GitHub, réglage), donne les étapes une par une avec le nom exact des boutons.

## Règles

- Kotlin, Jetpack Compose, Material 3, Android 8.0 minimum (API 26). Identifiant : `io.github.auborddulit.mairiepoppins`.
- **Kit graphisme** : sous-module Git `kit-graphisme-app/` (dépôt `auborddulit/kit-graphisme-app`), modules `:kit-base` et `:kit-compose`. **Ne jamais le modifier d'ici** : noter ce qui manque dans la demande de fusion.
  - Couleurs uniquement par `KitTheme` / `Kit.couleurs`, aucun code couleur dans les écrans.
  - Accueil : `EnTeteAccueil` (icône, « Mairie » + « Poppins », ⋮, ⚙). Écrans secondaires : `EnTeteSecondaire`.
  - Réglages dans l'ordre du guide (§ 7) : réglages de l'appli, `SectionApparence`, Langue, L'appli → À propos, puis `PiedDeVersion`.
  - À propos au modèle du guide (§ 8), avec la mention « non officielle ».
  - Accent par défaut : **Prune** (écart voulu avec le guide, noté dans le cahier, § 5).
- Licence AGPL-3.0-or-later. Vérifier la licence de toute bibliothèque (libre seulement) et l'ajouter à `Bibliotheques.kt` (affichée dans « À propos »).
- Français et anglais : `values/` en anglais, `values-fr/` en français. **Tutoiement**, aucun texte en dur dans le code. Tourner les phrases pour éviter un accord au genre de la personne. Typographie française : « », espace insécable (`\u00A0`) avant « : » et dans les guillemets, point médian ·.
- Réseau : chaque requête porte un User-Agent `MairiePoppins/<version>` ; l'adresse de chaque source est définie à un seul endroit (`Adresses.kt`). Sans réseau, l'appli montre ce qu'elle a, avec l'heure de la dernière vérification et « Réessayer ».
- Sources de la première version, toutes en RSS : CC Conflent Canigó (`https://www.conflentcanigo.fr/blog-feed.xml`), Catllar (`https://catllar.fr/feed/`), Fillols (`https://auborddulit.github.io/flux-conflent/fillols.xml` et `fillols-documents.xml`, fabriqués par `auborddulit/flux-conflent` : le texte entier se lit sur la page d'origine au moment où on ouvre l'annonce). Crues de la Têt : le flux `https://auborddulit.github.io/flux-conflent/crues-tet.xml` (vigilance Vigicrues du tronçon Têt MO12, hauteur Hub'Eau à Marquixanes Y044401001 ; « Prades [Pont amont Seuges] » est sur l'Allier, en Haute-Loire). Feux de forêt : le flux `https://auborddulit.github.io/flux-conflent/feux-66.xml` (danger Météo des forêts, massif du Conflent d'après la carte de la préfecture). Vigilance Météo-France : le flux `https://auborddulit.github.io/flux-conflent/vigilance-66.xml` (question n° 1 tranchée : la clé reste dans les secrets de `flux-conflent`, jamais dans l'appli).
- **PanneauPocket : ne le lis pas, sous aucune forme** (ses mentions légales l'interdisent sans accord écrit).
- Notifications : WorkManager, 4 fois par jour (vers 8 h, 12 h, 18 h, 21 h), seulement avec du réseau ; réglables source par source (cloche dans Réglages = « Me prévenir » sur l'écran de la source) ; un canal Android par source ; rien n'est notifié au premier lancement pour les annonces déjà publiées.
- Infos pratiques d'une source : API ouverte de l'annuaire du service public (`api-lannuaire.service-public.gouv.fr` depuis le 1er octobre 2025 ; l'ancienne adresse en `service-public.fr` devait fermer le 30 avril 2026), jeu `api-lannuaire-administration`, au plus une fois par semaine. Licence Ouverte 2.0 : citer « Service-Public.gouv.fr / DILA ».
- PDF : jamais téléchargés d'avance ; un toucher les télécharge et les ouvre dans le lecteur de PDF du téléphone (FileProvider).
- **Aucun secret dans le dépôt** (il est public), ni dans un journal de fabrication.

## Vérifier avant de dire que c'est fini

- Pousser la branche et lire le résultat de la fabrication GitHub avec `gh api` (REST), jusqu'au vert. Jamais « fini » avec une fabrication rouge ; ne jamais affaiblir un test.
- Les sites ne sont peut-être pas joignables depuis la session : enregistrer des réponses d'exemple (RSS, Hub'Eau, annuaire) dans les ressources de test, avec des données inventées ou réduites.
- Pas de téléphone : dire clairement ce qui n'a pas été vu à l'écran et ce que je dois vérifier moi-même.

## Façon de travailler

- Une branche et une demande de fusion par étape, en français : quoi, pourquoi, ce qui a été vérifié, ce qui ne l'a pas été. Attendre que je fusionne avant l'étape suivante.
- Commits en français, à l'impératif, une idée par commit.
- `CHANGELOG.md` : `## X.Y — AAAA-MM-JJ`, puis `### Français` et `### English`, une ligne par changement commençant par « - », autant de lignes dans les deux langues (un essai le vérifie). Il est copié dans l'APK pour « Quoi de neuf ».
- Compte rendu de fin d'étape : ce qui change pour moi, ce qui a été vérifié et comment, ce que je dois tester sur mon téléphone.

Étapes : 1. squelette ; 2. flux RSS et accueil ; 3. écran Annonce ; 4. Sources suivies et écran d'une source ; 5. vérifications de fond et notifications ; 6. crues de la Têt (Hub'Eau) ; 7. feux de forêt (danger du jour et accès aux massifs : chercher les sources officielles avant de coder).

## Décisions et pièges (à compléter)

- **Versions des outils** : les mêmes que l'essai `essais/agp9` du kit (Android Gradle Plugin 9.5.3, plugin Compose 2.5.0, Gradle 9.9.4, Android 37.2 avec `kit.compileSdk=37.2`). Fabriqué avec Java 21 ; le code vise Java 17, comme le kit.
- **Version** : `0.1.N`, `versionCode` = N = `GITHUB_RUN_NUMBER`. Fichier publié : `MairiePoppins.apk`. Essais lancés par la fabrication : `test lint`.
- **APK d'essai** (sans clé) : signé avec la clé de débogage, identifiant `….mairiepoppins.essai`, nom « Mairie Poppins (essai) », version `0.1.N-essai`. Il s'installe à côté de la vraie appli sans la remplacer.
- **Signature** : variables `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, données par la fabrication commune depuis les Secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Clé au format PKCS12, alias `mairiepoppins` (le mot de passe de la clé est celui du fichier). Empreinte SHA-256 du certificat, vérifiée par la fabrication (`empreinte-certificat`) : `60:11:89:9B:…:65:AB:60`.
- **Langue** : `AppCompatActivity` + `AppCompatDelegate.setApplicationLocales` (le service `AppLocalesMetadataHolderService` garde le choix sur Android 12 et moins). Le kit n'a pas de section Langue toute faite : elle est faite dans l'appli avec `Selecteur`.
- **Navigation** : une pile d'écrans simple (`ui/Appli.kt`), sans bibliothèque. Ne pas utiliser `removeLast()` (absent avant Android 15) : `removeAt(lastIndex)`.
- **Icône** : `branding/arcticons/mairie_poppins.svg` est la source ; `outils/svg_vers_vector.py` refait `ic_trait.xml` et `ic_launcher_premier_plan.xml`. Le fond de l'icône (`icone_fond`, Prune clair) est fixé dans `values/icone.xml`, sans version sombre, pour que le trait blanc reste lisible.
- **Kit sans numéro de version** : `BRANCHER-LE-KIT.md` cite `v0.1.0`, qui n'existe pas encore ; le sous-module pointe sur un commit de `main` du kit.
- **Outil de maquettes du kit** : il écrit un `__pycache__` suivi par Git dans le kit ; `outils/maquettes.py` l'en empêche. Vérifier `git -C kit-graphisme-app status` après usage.
- **GitHub depuis la session** : lire le résultat par `repos/…/commits/<sha>/check-runs` ; le journal d'une fabrication se lit avec `repos/…/actions/jobs/<id du check-run>/logs` (refusé à l'étape 1, accepté à l'étape 2). La fabrication ne se lance que sur une demande de fusion (ou sur `main`).
- **Fabriquer dans la session** : possible en téléchargeant les outils Android (`dl.google.com` est autorisé) dans le dossier temporaire, puis `./gradlew test lint assembleRelease` avec `ANDROID_HOME` ; plus rapide pour trouver les erreurs, mais GitHub reste le juge.
- **Essais** : avec l'Android Gradle Plugin 9, `test` ne lance que les essais de la variante debug.
- **Version** : on reste en `0.1` (choix de l'étape 2) ; le journal ajoute ses lignes dans la section `0.1`.
- **Flux** : `flux/LecteurFlux.kt` lit RSS et Atom avec le lecteur XML d'Android (`Xml.newPullParser()`) ; les essais utilisent kxml2 (BSD, essais seulement) et un petit serveur web local (`ServeurDEssai`). Annonces rangées dans `annonces.json` (kotlinx.serialization), vignettes réduites dans le cache.
- **Adresses modifiables** : `Reglages.adresseFlux(source)` donne l'adresse choisie ou celle d'origine (`Sources.kt`). L'écran pour la changer viendra à l'étape 4 ; une nouvelle adresse fait repartir la source de zéro, sans « Nouveau ».
- **Sites des sources depuis la session** : auborddulit.github.io, www.conflentcanigo.fr et catllar.fr ont été autorisés le 2026-12-18 (environnement de la session). Les flux d'exemple de `app/src/test/resources/flux/` sont inventés, mais à la forme des vrais flux (comparés ce jour-là). Pièges vus : émojis en images et phrase « The post … first appeared on … » chez WordPress, caractères invisibles dans les titres Wix, et dans le flux fabriqué de Fillols toutes les annonces ont la même date (celle où la fabrique les a vues).
- **Essais qui relisent des fichiers** (`CHANGELOG.md`, `strings.xml`) : déclarés comme entrées de la tâche `test` dans `app/build.gradle.kts`, sinon Gradle ne les relance pas après une retouche.
- **Écran Annonce** : `Services.de(context)` partage une seule mémoire (`Depot.memoire`, un `StateFlow`) entre l'accueil et l'écran Annonce. Texte des annonces en `Paragraphe` (texte + liens), fait par `flux/Html.kt` avec jsoup (MIT). Page d'origine lue seulement pour les flux fabriqués (`flux/PageOrigine.kt`). Sur fillols.fr (vérifié sur de vraies pages le 2026-12-18), chaque annonce a sa page, le texte est dans `#divContent .content`, coupé par des `<br>` (un retour à la ligne ; deux de suite font un paragraphe), avec le titre répété en tête ; www.fillols.fr autorisé dans l'environnement de la session ; garde-fou : le titre de l'annonce doit être dans la page. La CC n'est pas lue sur sa page (choix de l'étape 3 : trop lourde).
- **Images** : une seule image par annonce, gardée à 720 px de large au moins (`Vignettes`), lue réduite pour la carte et en grand sur l'écran Annonce.
- **PDF** : cache `pdf/`, `FileProvider` d'autorité `<applicationId>.fichiers`, gardés une semaine.
- **Pluriels** : éviter `<plurals>` sans nombre affiché (lint `ImpliedQuantity` en français) : deux textes.
- **Sources suivies** (étape 4) : `Reglages.suivie` (accueil) et `Reglages.cloche` (notifications, étape 5), oui par défaut. Une source n'est vérifiée que si elle est suivie ou a sa cloche (`sourcesAVerifier`). Pas de ligne « Ajouter une source », pas de taille pour les PDF.
- **Annuaire** : `flux/Annuaire.kt`, rangé dans `infos.json`, relu en ouvrant l'écran d'une source si plus d'une semaine. Chaque source est retrouvée par l'identifiant (`id`) de sa fiche, dans `Sources.kt`. Réponse au format Opendatasoft v2.1 ; `plage_ouverture`, `telephone` et `adresse` sont du JSON rangé dans du texte. www.data.gouv.fr et les deux adresses de l'annuaire sont autorisés dans l'environnement de la session (2026-12-18).
- **Documents publiés** : `Memoire.documentsDe(source)` réunit le flux de documents (`Source.adresseDocuments`, seulement Fillols) et les PDF joints aux annonces, sans doublon. Un essai ne doit jamais lire le vrai flux : `adresseDocuments` est donné par l'essai.
- **Adresse du flux** : `Verificateur.essayer` lit l'adresse, et n'appelle `enregistrer` que si c'est un flux ; sinon rien ne change. Une adresse sans « https:// » le reçoit (`Verificateur.normaliser`).
- **PDF** : `ui/Pdf.kt` (`OuvreurPdf`, `SuiviPdf`, `LignePdf`) sert à l'écran Annonce, à l'écran d'une source et à « Documents publiés ».
- **Notifications** (étape 5) : `notif/TravailVerification.kt` (WorkManager, environ toutes les heures avec du réseau ; ne vérifie que si `Creneaux.aVerifier`), `notif/Notifications.kt` (un canal `source-<id>` par source, une notification par annonce, étiquette = id de l'annonce, résumé par source), `notif/RecepteurNotifications.kt` (« Marquer comme lu »). À notifier : `annoncesANotifier` (absente avant, pas lue, cloche active). Les vérifications de l'accueil ne notifient pas. Une seule copie des réglages : `Services.de(context).reglages` (aussi dans `MainActivity`).
- **Sources** : `Genre` est dans l'ordre des groupes de l'écran Sources (Alertes, Intercommunalité, Mairies) ; `Source.parDefaut` = suivie et à cloche au départ (vrai pour les 3 sources de départ seulement).
- **Crues** (étape 6) : source `Sources.CRUES_TET` (genre `ALERTE`, ni annuaire ni page d'origine, pas suivie au départ). `flux/Crues.kt` lit la couleur et l'heure Vigicrues dans le guid (`crues-tet-<couleur>-<AAAAMMJJhhmm>`, heure de Paris), la hauteur dans le texte (« Hauteur de la Têt à Marquixanes : 1,42 m le 18/12 à 9 h 55. ») ; sans entrée, c'est le vert. Ligne de la carte « Alertes en cours » dès le jaune, `SectionCrues` sur l'écran de la source. Le code de la fabrique est dans `auborddulit/flux-conflent` (`lecteurs.crues`) ; hubeau.eaufrance.fr et www.vigicrues.gouv.fr sont autorisés dans l'environnement de la session (2026-12-18), pour la documentation seulement.
- **Feux** (étape 7) : source `Sources.FEUX_66` (genre `ALERTE`, `alerte = TypeAlerte.FEUX`, pas suivie au départ). `flux/Feux.kt` lit la série et le niveau dans le guid (`feux-66-<danger|massif>-<niveau>-<AAAAMMJJ>`, danger 2 modéré à 4 très élevé, massif 2 orange, 3 rouge) et la période dans le texte (« prévu le … » ou « prévu du … au … ») ; `enCours` garde ce qui touche aujourd'hui ou demain, le plus fort par série. Ligne de la carte « Alertes en cours » dès le massif orange ou le danger élevé ; `SectionFeux` sur l'écran de la source. Flux vide hors saison (mi-septembre à mai). `DerniersChangements` est partagé avec les crues.
- **Vigilance météo** : source `Sources.VIGILANCE_66` (`alerte = TypeAlerte.METEO`, pas suivie au départ). `flux/Meteo.kt` lit le jour, le phénomène (numéro Météo-France) et la couleur dans le guid (`vigilance-66-<AAAA-MM-JJ>-<phénomène>-<couleur>`), les heures dans le texte. Le flux ne garde que la vigilance en cours : `Fusion` marque `horsFlux` une annonce sortie du flux, et `Meteo.enCours` l'ignore. Ligne de la carte « Alertes en cours » dès le jaune (la plus forte), `SectionMeteo` sur l'écran de la source ; les heures, en français, ne sont montrées qu'en français.
- **Rubriques** (après l'analyse de la navigation, `docs/analyse-navigation.md`) : `flux/Rubriques.kt` (`Rubrique` : annonces, agenda, conseil, actes, bulletin ; actes non notifiés au départ) range une annonce ou un document d'après ses catégories (`<category>`, lues par `LecteurFlux`) puis son titre ; `Source.rubriques` (plusieurs seulement pour Fillols), `Reglages.prevenir(source, rubrique)` = cloche et interrupteur. `documentsANotifier` notifie les nouveaux documents (jamais à la première lecture du flux) ; leur notification ouvre « Documents publiés » (`EXTRA_DOCUMENTS`).
- **Onglets** (après les rubriques) : `ui/Onglets.kt` (`Onglet` FIL, AGENDA, DOCUMENTS ; `EcranPrincipal` avec la `NavigationBar` de Material 3, le kit n'ayant pas de barre d'onglets), choix gardé dans `Appli` (`rememberSaveable`). Le Fil est `EcranAccueil` sans les événements (`Agenda.estEvenement`). `flux/Agenda.kt` lit la date de l'événement en tête de l'extrait (« Le 26/12/2026. », « Du … au … ») ; `aVenir`, `passes` (3 mois), `periode` (semaine jusqu'à dimanche). `ui/EcranAgenda.kt` (Agenda, Événements passés, « Aussi cette semaine »), `ui/EcranDocumentsSuivis.kt`. `Document.nouveauLe` : arrivé après la première lecture du flux. Le haut d'un onglet : `hautDOnglet()` (barre d'état et encoche ; le bas revient à la barre d'onglets).
- **Onglet Documents complet** : `ui/EcranDocumentsSuivis.kt` (`DocumentDe` avec `type` = `Rubriques.typeDeDocument`, null = « Tous » seulement ; `chercher`, `parAnnee`). `flux/DateDuTitre.kt` lit la date dans le titre (jour mois an, an sur deux chiffres, jj.mm.aaaa, mois an, an seul) : c'est elle qui range par année, jamais la date du flux fabriqué. Les puces sont la `Puce` de l'accueil (rendue `internal`).
- **Interface harmonisée** (après la vigilance météo) : `ui/Alertes.kt` réunit ce qui est commun aux alertes (`RondAlerte`, `LigneEnCeMoment`, `EnCeMoment`, `Precision`, `LiensEtSource`, `DerniersChangements`, `CarteAlertes`, `alertesDeLAccueil`). Une alerte qui compte est en `Kit.couleurs.erreur` (rouge de sens), jamais en accent. « Tout » ne montre pas les alertes, la puce « Alertes » (`FILTRE_ALERTES`, `filtrer`) les réunit. « Nouveau » est la `Pastille` du kit. Le `Bandeau` n'a plus de version « forte ».
- **Demandes à flux-conflent** : `docs/demandes-flux-conflent.md` (catégories `domain="rubrique"`, `"type"`, `"commune"` = code INSEE, `ev:startdate`/`ev:enddate`/`ev:location`, `dc:date`, puis le catalogue). L'appli actuelle lit le texte de tous les `<category>` sans regarder `domain` : ces valeurs ne la trompent pas. Elle ne les lit pas encore.
- **Catalogue et « Ta commune ? »** (choix du 2026-12-18) : on attend le `catalogue.json` de flux-conflent (demande B, § 7 des demandes). Seule son adresse ira dans `Adresses.kt` ; les 6 sources actuelles restent dans l'appli en secours. Au premier lancement, passer « Ta commune ? » sans choisir ne suit que la CC et les alertes (le Fil dit comment ajouter sa commune) ; l'écran n'est pas montré à qui a déjà l'appli.
