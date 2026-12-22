# Analyse : facilité d'usage, lisibilité et confort de l'appli

*Document de travail du 19 décembre 2026. Rien n'est codé : ce sont des recommandations à trier. Il complète [`analyse-navigation.md`](analyse-navigation.md), dont les propositions P1 à P9 sont déjà faites.*

Point de vue choisi : **un habitant à l'aise avec son téléphone**. Il veut aller vite, ne pas chercher, et faire confiance à ce qu'il lit. Les recommandations vont **du général au particulier** : principes (A), parcours (B), écran par écran (C), lisibilité (D), textes (E), puis un ordre proposé (F).

Chaque recommandation porte son poids : **[Important]** gêne ou trompe, **[Moyen]** ralentit, **[Petit]** finition.

---

## 1. En bref

L'appli est **saine et soignée** : trois onglets clairs, tous les cas difficiles prévus (pas de réseau, site muet, pas de lecteur PDF), des couleurs bien contrastées, une honnêteté rare sur ce qu'elle fait. Les défauts ne sont pas dans le dessin des écrans, mais **entre les écrans** et **dans les mots**.

Les cinq choses qui comptent le plus :

1. **On perd sa place en revenant en arrière.** D'après le code, le Fil remonte tout en haut, le filtre revient sur « Tout » et la recherche se vide quand on ouvre une annonce ou une source puis qu'on revient. *(A4 — à confirmer sur ton téléphone, 30 secondes.)*
2. **Suivre une commune demande trop de gestes** et deux réglages qui se ressemblent (« suivre » et « la cloche »). *(A2, B2)*
3. **Une alerte jaune et une alerte rouge ont le même aspect**, et une alerte peut dire « vert » alors que le téléphone n'a rien vérifié depuis trois jours. *(A3, A5, B5)*
4. **L'appli parle sa langue à elle** : « source », « flux », « cloche », « accueil », « vérification ». L'habitant dit « ma commune », « être prévenu », « mise à jour ». *(A1, E)*
5. **Rien ne dit qu'il y a du nouveau dans Agenda et Documents**, et la notification d'un document n'ouvre pas ce document. *(A6, B4)*

## 2. Comment j'ai travaillé

- Lu : tous les écrans dans le code (`ui/`), les textes français et anglais, le cahier des charges, le guide du kit, les notifications.
- Regardé : les maquettes 20, 23, 31, 42, 44, 46, 49, 50, 53, 57 et 60, en clair et en sombre.
- Mesuré : le contraste de chaque couleur du kit en Prune (tableau en D).
- Trois grilles de lecture : critique de design (première impression, usage, hiérarchie, cohérence), accessibilité (règles WCAG 2.1 AA, la norme habituelle), textes d'interface (clair, court, constant, utile).

**Ce que je n'ai pas vu** : l'appli sur un vrai téléphone. Donc pas de vérification des grands textes, de TalkBack (le lecteur d'écran d'Android), des animations ni de la vitesse. La partie G liste ce que toi seul peux vérifier.

## 3. Ce qui marche bien (à garder)

- **Les trois onglets** répondent aux trois questions d'un habitant : quoi de neuf, quand, où est le papier.
- **Tous les états sont prévus** : première vérification, hors ligne, site muet, liste vide, recherche sans résultat, pas de lecteur PDF. C'est le point le plus souvent raté ailleurs.
- **L'honnêteté** : « Appli non officielle : la source fait foi », l'heure de la dernière vérification, « Rien n'a été enregistré », ce que l'appli envoie sur Internet.
- **La demande de notifications arrive au bon moment** (une carte dans le Fil après la première vérification, pas une fenêtre au lancement).
- **« Tout marquer comme lu » s'annule**, la recherche ignore accents et majuscules, les horaires sont regroupés (« Lundi et jeudi, 9 h – 12 h »).
- **Rien ne repose sur la couleur seule** : le niveau d'une alerte est écrit, « Nouveau » est un mot, les liens sont soulignés.
- **Les contrastes de texte passent tous** la norme, en clair comme en sombre.

---

## A. Recommandations générales

### A1. Parler comme l'habitant, pas comme l'appli — [Important]

Cinq mots de fabrication sont montés jusqu'à l'écran. Chacun oblige à traduire dans sa tête.

| Mot de l'appli | Où | Mot de l'habitant |
|---|---|---|
| source, sources suivies | Réglages, Agenda, Documents, Sources | **commune**, mairie, alerte ; « tes communes » |
| l'accueil (« Suivre sur l'accueil », « Sur l'accueil ») | Sources, écran d'une source | **suivre** tout court : l'onglet s'appelle « Fil », et suivre remplit aussi Agenda et Documents |
| la cloche (« 2 avec la cloche », « Ni suivie ni cloche ») | Réglages, Sources | **notifications**, « être prévenu » |
| flux (« le flux d'annonces est illisible », « Adresse du flux », « par flux-conflent ») | Fil, écran d'une source, alertes | les annonces, le site ; le reste dans « Avancé » |
| vérification (« Annonces de la vérification d'aujourd'hui à 8:02 ») | Fil, Réglages | **mise à jour**, « à jour à 8 h 02 » |

Règle proposée : **un mot par chose, le même partout**, choisi côté habitant. Le détail des phrases est en E.

### A2. Un seul geste pour « suivre », la notification en option — [Important]

Aujourd'hui une commune a deux réglages indépendants : **suivie** (visible dans le Fil) et **cloche** (notifiée). Cela fait quatre états, dont deux étranges : « notifiée mais invisible » et « ni l'un ni l'autre », que l'appli doit expliquer par « Ni suivie ni cloche : l'appli ne va plus voir cette source ». Quand il faut une phrase pour expliquer un réglage, c'est le réglage qui est en trop.

Proposition : **suivre** est le geste principal ; **être prévenu** est une option d'une commune suivie. Ne plus suivre coupe aussi les notifications.

> ⚠ Revient sur un choix du cahier des charges (§ 3 et § 4 : cloche et suivi indépendants). À trancher par toi.

### A3. Graduer l'importance — [Important]

Tout ce qui s'empile en haut du Fil pèse pareil, et une alerte jaune pèse autant qu'une rouge.

- **Alertes** : la carte « Alertes en cours » est bordée de rouge dès le jaune. Or le jaune est fréquent dans les Pyrénées-Orientales. Le jour d'une vraie alerte rouge, la carte aura exactement le même aspect qu'hier : c'est l'usure de l'alerte. Proposition : jaune = une ligne discrète, sans bord rouge ; **orange et rouge** = la carte rouge d'aujourd'hui. Le mot reste écrit dans tous les cas.
- **Cartes de service** : alertes, « Aucune mairie suivie », notifications, « Pas de connexion », puis un bandeau par site muet. Avec 20 communes suivies, on peut avoir cinq cartes avant la première annonce. Proposition : **une seule carte de service à la fois** (la plus utile), et **un seul bandeau** pour les sites muets (« 3 sites ne répondent pas », avec le détail au toucher).

> ⚠ Le seuil « dès le jaune » est un choix du cahier (§ 3). La couleur par niveau demanderait des couleurs que le kit n'a pas : à noter comme demande au kit, ou à faire sans couleur (bord rouge ou non).

### A4. Ne jamais faire perdre sa place — [Important, à confirmer]

D'après le code (`Appli.kt` remplace l'écran entier à chaque changement, sans garder son état), ces choses sont perdues quand on quitte un écran puis qu'on y revient :

- la **position dans le Fil** (on ouvre la 12ᵉ annonce, on revient : on est en haut) ;
- le **filtre** choisi (« Fillols » redevient « Tout ») ;
- dans Documents, la **recherche** et le type choisi, en changeant d'onglet ;
- dans Sources, la **recherche** et la position (on cherche « Prades », on ouvre, on revient : champ vide, liste en haut) ;
- la position dans l'Agenda et dans « Documents publiés ».

C'est le défaut qui se sent le plus au quotidien, et le moins visible sur des maquettes. La réparation est connue et petite (garder l'état de chaque écran de la pile). Elle ne change aucun écran : pas besoin de maquette.

### A5. Toujours dire de quand date l'information — [Important pour les alertes]

- Sur l'écran d'une alerte, **« Pas de vigilance (vert) »** s'affiche aussi quand l'appli n'a rien pu vérifier depuis longtemps, ou jamais. Un vert qui n'a pas été vérifié rassure à tort. Proposition : au-delà de 12 heures sans vérification réussie, écrire **« Inconnu : pas de mise à jour depuis hier à 18 h »** au lieu du vert.
- La carte « Alertes en cours » ne dit pas quand elle a été mise à jour. Ajouter « à jour à 12 h 02 ».
- Nulle part l'appli ne dit qu'elle **ne remplace pas les alertes officielles**. Elle vérifie 4 fois par jour : une vigilance levée à 13 h arrive à 18 h. Une ligne sur l'écran des alertes et dans « À propos » : « Mis à jour 4 fois par jour : pour une urgence, FR-Alert et les consignes de la préfecture font foi. »
- **Écart entre le cahier et l'appli** : le cahier (§ 3, Accueil) prévoit en bas du Fil « Vérifié à 12:00 · prochaine vérification vers 18:00 ». L'appli n'affiche que « Vérifié aujourd'hui à 18:00 ». À toi de dire lequel fait foi ; la prochaine heure est utile.
- Agenda et Documents ne montrent **ni l'heure de mise à jour, ni « Pas de connexion », ni le geste pour actualiser**. Seul le Fil les a.

### A6. Une notification mène droit à la chose — [Moyen]

- La notification d'un **document** ouvre la liste « Documents publiés » de la commune, rangée par date. Le document annoncé n'y est pas mis en avant : il faut le retrouver. Proposition : ouvrir la liste **avec ce document en tête, marqué « Nouveau »**, ou télécharger et ouvrir directement le PDF.
- Une annonce disparue donne « Cette annonce n'est plus sur le téléphone », sans rien d'autre. Ajouter un bouton « Revenir au Fil ».

### A7. Trois onglets qui se ressemblent — [Moyen]

Le Fil a le nom de l'appli, ⋮ et ⚙ ; Agenda et Documents ont un grand titre et rien d'autre. Conséquence : **les Réglages ne s'atteignent que depuis le Fil**, et on ne peut actualiser que là. Proposition : la ⚙ à droite du titre sur les trois onglets, et le geste « tirer vers le bas » partout.

> ⚠ Le cahier dit : « L'en-tête avec le nom de l'appli et la ⚙ reste sur le Fil. » Le nom peut rester sur le Fil ; c'est la ⚙ qu'il faudrait répéter.

Ajouter aussi un **point sur l'onglet** Agenda ou Documents quand il contient du nouveau. Aujourd'hui, seul « Aussi cette semaine », tout en bas du Fil, le dit : avec 30 jours d'annonces au-dessus, personne ne le voit.

### A8. Tenir à 20 communes et 2 000 documents — [Moyen]

L'analyse de la navigation a compté plus de 2 000 entrées. Trois endroits ne sont pas prêts :

- L'onglet **Documents** dessine toutes ses lignes d'un coup (ce n'est pas une liste « paresseuse », qui ne dessine que ce qui est à l'écran). Avec une commune, aucun souci ; avec vingt, l'onglet risque de ramer à chaque lettre tapée.
- **Pas de filtre par commune** dans Documents ni dans Agenda, alors que le Fil en a un.
- Les **puces du Fil** : une par commune suivie. À dix communes, la rangée devient un long ruban à faire défiler.

### A9. Les grands textes — [Moyen, à vérifier]

Le guide du kit (§ 11) demande que rien ne soit coupé quand la taille du texte est grande. Plusieurs éléments ont une **hauteur fixe** : le pavé de date de l'Agenda (44 × 48), le bouton principal (56), les boutons « Réglages » et « Réessayer » (largeur fixe de 150 et 180), le sélecteur Système/Clair/Sombre du kit (44, sur une ligne). À vérifier sur ton téléphone avec la taille de police au maximum (partie G).

---

## B. Les parcours

### B1. Premier lancement — bon, trois retouches

Ce qui marche : une seule question, une recherche, un récapitulatif (« Choisies : Fillols, Prades »), une sortie (« Passer pour l'instant »).

- **[Moyen]** Juste après, l'écran d'attente dit « L'appli lit les annonces de **Fillols, de Catllar et du Conflent Canigó** », même si on vient de choisir Prades. Même phrase dans le Fil vide. Écrire le nom des communes choisies, ou « de tes communes ».
- **[Petit]** L'écran ne dit pas ce qu'est l'appli. Une ligne sous le titre suffit : « Les annonces de ta mairie, au même endroit. Appli non officielle, sans compte. »
- **[Petit]** « Choisis au moins une commune » contredit un peu « Passer pour l'instant » juste dessous. Plutôt : « Aucune commune choisie ».
- **[Petit]** Sur un petit téléphone, clavier ouvert, le bas fixe (récapitulatif, bouton, « Passer », aide) laisse peu de place à la liste. À regarder si tu as un petit écran sous la main.

### B2. Suivre une nouvelle commune — trop long — [Important]

Aujourd'hui : ⚙ → « Sources suivies » → chercher → toucher la ligne → **faire défiler tout en bas** → « Suivre sur l'accueil ». Soit **cinq gestes et un défilement**, et le geste final est le dernier élément du dernier écran. La cloche, elle, est à portée de doigt dans la liste : on est tenté de la toucher, ce qui donne une commune « notifiée mais pas suivie ».

Proposition :

1. Dans la liste des communes, le bouton de droite devient **« Suivre » / « Suivie ✓ »** (la cloche passe sur l'écran de la commune).
2. Sur l'écran d'une commune, **« Suivre »** est en haut, pas en bas.
3. Dans le Fil, une dernière puce **« + Commune »** ouvre directement la liste : deux gestes au lieu de cinq.
4. Dans la liste, **« Tes communes » en premier**. Aujourd'hui elles sont sous Alertes, Intercommunalité et les quatre lignes de Territoire, donc hors de l'écran à l'ouverture (maquette 60).

> ⚠ Les points 1 et 4 reviennent sur des choix du cahier (cloche dans la liste ; mairies en dernier ; « pas de ligne Ajouter une source »).

### B3. Lire une annonce — bon, deux manques

- **[Important]** **L'image ne s'agrandit pas.** Dans un village, l'affiche *est* souvent l'annonce (loto, fête, travaux). Elle est affichée réduite, un peu rognée, sans zoom : le texte de l'affiche est illisible. Proposition : un toucher ouvre l'image en grand, avec le zoom à deux doigts.
- **[Moyen]** **Le plus gros bouton de l'écran fait sortir de l'appli** : « Voir sur le site d'origine » est le bouton principal, fixé en bas, même quand le texte entier est déjà là. Proposition : bouton principal seulement quand le texte est coupé (CC Conflent Canigó) ou n'a pas pu être lu ; sinon un lien discret en fin de texte.
- **[Petit]** Le nom de la mairie en haut se touche (il ouvre son écran), mais rien ne le montre. Ajouter un petit chevron.
- **[Petit]** Texte courant à 15,5 : passer à 16 ou 17 pour une lecture longue. L'interligne actuel est bon.

### B4. Être prévenu — solide, quatre retouches

- **[Moyen]** **« Plus tard » ne revient jamais.** La carte disparaît pour toujours. Le mot promet un rappel. Soit « Non merci », soit la reproposer une fois, une semaine après.
- **[Moyen]** La notification d'un document (voir A6).
- **[Moyen]** Une alerte orange et une délibération arrivent **avec la même force** (même réglage Android pour tous les canaux). Les alertes mériteraient un canal « important ». *(Fait le 22 décembre 2026, après le lot 8 : l'orange et le rouge ont leur propre réglage, en fort.)*
- **[Petit]** Trois façons d'actualiser (ouverture de l'appli, tirer le Fil, « Vérifier » dans Réglages), dont une seule envoie des notifications. C'est voulu, mais « Vérifier » dans la partie Notifications des Réglages gagnerait à s'appeler « Essayer maintenant ».

### B5. Les alertes — le point le plus sensible

Voir A3 (jaune et rouge identiques) et A5 (fraîcheur, « vert » non vérifié, mention officielle). En plus :

- **[Moyen]** Toucher une ligne de « Alertes en cours » ouvre **l'annonce** (un texte), pas **l'écran de l'alerte**, qui est pourtant le plus utile : heures, règles du massif, lien officiel. Ouvrir plutôt l'écran de l'alerte.
- **[Petit]** « Derniers changements » : « 18 déc. · aujourd'hui à 16:47 » met deux dates côte à côte sans dire laquelle est quoi. Plutôt : « Pour le 18 déc. · reçu aujourd'hui à 16 h 47 ».

### B6. Retrouver un document — bien pensé, à compléter

- **[Moyen]** Pas de **« Nouveau »** sur les documents, alors que l'appli sait lesquels sont arrivés récemment.
- **[Moyen]** Pas de **filtre par commune** (A8).
- **[Moyen]** La puce **« Actes »** : mot d'administration. Ailleurs l'appli dit « arrêtés et délibérations ». Mettre « Arrêtés » sur la puce.
- **[Petit]** Rien ne distingue un PDF déjà téléchargé (il s'ouvrira sans réseau) d'un autre.
- **[Petit]** Les titres arrivent bruts : « Pv conseil municipal ». Écrire « PV » est une petite retouche qui fait propre (à faire plutôt dans flux-conflent).
- **[Petit]** « Un PDF se télécharge au toucher » est tout en bas de la liste : on l'a compris avant d'y arriver.

### B7. L'agenda — clair, trois manques

- **[Moyen]** Ni **l'heure** ni **le lieu** sur une ligne : « Samedi · Fillols ». Le lieu est déjà fourni par flux-conflent et lu par l'appli (`ev:location`), mais jamais affiché. Viser : « Samedi 20 h · salle des fêtes, Fillols ».
- **[Moyen]** Pas d'**« Ajouter à mon agenda »** sur un événement. C'est le geste qu'on attend d'un agenda, et il se fait sans service Google (Android passe la main à l'appli d'agenda du téléphone).
- **[Petit]** Sur une ligne non lue, « Nouveau » **remplace** le chevron : la ligne a l'air moins « touchable » que ses voisines. Garder le chevron.

---

## C. Écran par écran

### Fil
- **[Important]** Position et filtre perdus au retour (A4).
- **[Moyen]** Une seule carte de service à la fois, un seul bandeau pour les sites muets (A3).
- **[Moyen]** « Aussi cette semaine » remonté sous les alertes, ou remplacé par un point sur les onglets (A7).
- **[Petit]** Lue ou non lue, une carte a le même aspect, à la pastille près. Un titre un peu moins noir pour les annonces lues aiderait à survoler.
- **[Petit]** Changer d'écran se fait sans transition. Un fondu très court aide à comprendre où l'on va (le guide du kit, § 12, les veut « discrètes et courtes »).

### Annonce
- Voir B3. **[Petit]** Le titre de la barre est « Annonce » pour toutes : la place pourrait servir au nom de la commune.

### Agenda
- Voir B7. **[Moyen]** Pas d'actualisation ni d'état hors ligne (A5).

### Documents
- Voir B6 et A8. **[Petit]** Le titre « Documents » n'est pas déclaré comme titre pour le lecteur d'écran, contrairement à « Agenda ».

### Sources
- Voir B2. **[Important]** Recherche et position perdues au retour (A4).
- **[Petit]** « Sur l'accueil » / « Pas sur l'accueil » sous chaque nom : devient « Suivie » ou rien du tout (moins de bruit sur 45 lignes).

### Écran d'une commune
- **[Moyen]** **L'ordre** : « Me prévenir pour » (cinq interrupteurs) passe avant les **infos pratiques**, qui sont ce qu'on vient chercher le plus souvent (horaires, téléphone). Proposition : infos pratiques, documents, puis « Me prévenir pour », puis le reste.
- **[Moyen]** **Aucun lien vers le site de la mairie**, alors que les alertes ont « Voir sur… ».
- **[Moyen]** L'écran ne montre pas les **dernières annonces** de la commune, seulement ses documents.
- **[Moyen]** **« Adresse du flux »**, avec `auborddulit.github.io/flux-conflent/fillols.xml`, est un réglage de dépannage posé au même niveau que « Suivre ». Le ranger sous une ligne « Avancé ».
- **[Petit]** Les interrupteurs grisés (cloche coupée) ne répondent pas et ne disent rien quand on les touche. Un toucher pourrait rallumer la cloche, ou afficher un mot.

### Réglages
- **[Moyen]** « Sources suivies — 3 sur 20 · 2 avec la cloche » : voir E.
- **[Petit]** L'ordre suit le guide du kit : rien à changer.

### Ta commune ?
- Voir B1.

### Adresse du flux
- Bien fait pour ce que c'est (test avant d'enregistrer, raisons claires). Écran de dépannage : le mettre derrière « Avancé » suffit.

---

## D. Lisibilité et accessibilité

### Contrastes mesurés (accent Prune)

La norme demande 4,5 pour un texte et 3 pour une icône ou un bord utile.

| Élément | Clair | Sombre | Verdict |
|---|---|---|---|
| Texte sur carte | 16,1 | 15,6 | très bon |
| Texte secondaire sur carte (dates, détails) | 5,8 | 7,9 | bon |
| Accent sur carte (« Réessayer », « Appeler ») | 5,8 | 10,6 | bon |
| Rouge d'alerte sur carte | 5,9 | 10,6 | bon |
| « Nouveau » (texte sur fond doux) | 7,7 | 10,5 | bon |
| Texte du bouton principal | 6,4 | 10,1 | bon |
| Gris atténué (chevrons, bords des puces) sur carte | 3,5 | 4,1 | passe pour une icône ; jamais utilisé pour du texte : bien |
| Carte sur fond | 1,1 | 1,2 | très faible |

- **[Moyen]** **Les cartes se détachent à peine du fond** (gris très clair sur blanc). En plein soleil, les blocs se fondent. Cela touche surtout le **champ de recherche**, qui n'a pas de bord : seule la loupe dit que c'est un champ. Un bord fin sur le champ suffirait. Les couleurs viennent du kit : à noter comme remarque pour le kit, pas à changer ici.

### Tailles
- **[Petit]** Les détails sont en 13 (dates, sous-titres), le mois du pavé de date en 12. Correct pour le public choisi, et tout suit la taille réglée dans le téléphone.
- **[Moyen]** Hauteurs fixes et grands textes : voir A9.

### Zones à toucher
- Bien : cloches à 48, lignes à 52 ou plus, puces agrandies par Material.
- **[Petit]** La ligne de la mairie en haut d'une annonce fait 44 de haut : un peu sous les 48 du guide.

### Lecteur d'écran (TalkBack)
- **[Important]** **Une étiquette fausse** : sur une carte du Fil et sur une ligne d'alerte, TalkBack annonce « Ouvrir sur le site d'origine », alors que le toucher ouvre l'annonce dans l'appli. Corriger en « Ouvrir l'annonce ». Deux mots à changer.
- **[Moyen]** L'image d'une annonce n'a pas de description. Quand c'est une affiche, tout son contenu échappe à une personne aveugle. Le flux ne fournit pas de description : au minimum annoncer « Image de l'annonce », et laisser le texte faire le reste.
- **[Petit]** « Téléchargement… », « Test en cours… », les bandeaux hors ligne apparaissent sans être annoncés.
- Bien : les cloches (« Me prévenir · Mairie de Fillols », interrupteur), les communes à cocher, les titres de section, la barre d'onglets.

### Heures
- **[Petit]** Deux écritures de l'heure cohabitent en français : « Aujourd'hui, 11:20 », « à 8:02 » d'un côté ; « 9 h – 12 h », « vers 8 h » de l'autre. La typographie française (demandée dans les consignes) veut **« 11 h 20 »** partout.

---

## E. Les textes

Les phrases sont courtes, au tutoiement, sans faute de ton. Les retouches portent sur le vocabulaire (A1) et sur quelques phrases qui décrivent la machine plutôt que le besoin.

| Où | Aujourd'hui | Proposition | Pourquoi |
|---|---|---|---|
| Réglages | Sources suivies · 3 sur 20 · 2 avec la cloche | Tes communes et alertes · 3 suivies, 2 avec notifications | « 3 sur 20 » et « cloche » demandent à être devinés |
| Réglages | Le choix des sources, et la cloche de chacune. | Choisis ce que tu suis et ce qui te prévient. | verbe, côté personne |
| Écran d'une commune | Suivre sur l'accueil | Suivre | l'onglet s'appelle « Fil », et cela remplit aussi Agenda et Documents |
| Écran d'une commune | Ni suivie ni cloche : l'appli ne va plus voir cette source. | Tu ne suis plus cette commune : l'appli ne la consulte plus. | plus de « cloche » ni de « source » |
| Écran d'une commune | Cloche coupée : aucune notification de cette source. Touche la cloche pour choisir à nouveau. | Notifications coupées pour cette commune. Touche la cloche pour les remettre. | même idée, mots courants |
| Fil, bandeau | Fillols : le flux d'annonces est illisible | Fillols : les annonces n'ont pas pu être lues | « flux » |
| Fil, bandeau | Annonces de la vérification d'aujourd'hui à 8:02. | À jour à 8 h 02 ce matin. | plus court, heure à la française |
| Fil, menu | Vérifier maintenant | Actualiser | le mot attendu |
| Fil, carte | Une notification par nouvelle annonce ? · Plus tard | Être prévenu des nouvelles annonces ? · Non merci | la question dit le bénéfice ; « Plus tard » ne revient pas |
| Fil vide, attente | Les annonces de Fillols, de Catllar et du Conflent Canigó… | Les annonces de tes communes… | faux dès qu'on a choisi une autre commune |
| Fil, aucune source | Choisis les sources à suivre sur l'accueil dans Réglages. · [Réglages] | Tu ne suis rien pour l'instant. · [Choisir une commune] | le bouton mène droit à la liste |
| Agenda | Les événements des sources suivies, par date. | Les événements de tes communes, par date. | « sources » |
| Agenda vide | Les fêtes, sorties et séances du conseil des sources suivies viendront ici. | Les fêtes, sorties et séances du conseil de tes communes viendront ici. | idem |
| Documents, puce | Actes | Arrêtés | mot d'administration |
| Documents, aide | La recherche se fait dans les titres des documents des sources suivies. | La recherche regarde les titres, pas le contenu des PDF. | dit la vraie limite |
| Ta commune ? | On peut en choisir plusieurs. | Tu peux en choisir plusieurs. | tutoiement, comme la ligne du bas |
| Ta commune ?, hors ligne | Seules les communes déjà connues. | Sans réseau, la liste des communes est incomplète. | la phrase d'origine n'a pas de verbe |
| Alertes | Sources : … par flux-conflent, refait 4 fois par jour. | Sources : … Mis à jour 4 fois par jour. | « flux-conflent » va dans « À propos » |
| Écran d'une commune | Adresse du flux | Avancé → Adresse lue par l'appli | dépannage |

**Anglais** : mêmes remarques, mot pour mot (« source », « bell », « home screen », « Later » sur la carte des notifications).

---

## F. Ordre proposé

Du plus rentable au plus lourd. Chaque lot est une étape (une branche, une demande de fusion).

| Lot | Contenu | Maquette ? | Dépend de |
|---|---|---|---|
| **1. Ne plus perdre sa place** | A4 | non (aucun écran ne change) | rien |
| **2. Les mots** (fait le 19 décembre 2026, sauf « Arrêtés » et « Adresse du flux », gardés) | A1, tableau E, étiquette TalkBack (D), heures « 11 h 20 » | non pour les mots seuls ; oui si une ligne change de forme | ton accord sur le vocabulaire |
| **3. Alertes dignes de confiance** (fait le 19 décembre 2026 ; en plus : contours jaune, orange, rouge, hors kit) | A5 (« Inconnu », « à jour à », mention officielle), A3 (jaune discret), B5 | oui | ton accord sur le seuil jaune ; le kit pour d'éventuelles couleurs |
| **4. Suivre en deux gestes** (fait le 22 décembre 2026 : « Suivre » allume les notifications ; le site de la commune est une ligne « Voir le site officiel ») | A2, B2, ordre de l'écran d'une commune (C), lien vers le site | oui | ton accord : revient sur le cahier |
| **5. Du nouveau visible** (fait le 22 décembre 2026 : « Aussi cette semaine » retirée ; « Nouveau » sur un document s'efface à la visite suivante de l'onglet) | A6, A7 (⚙ et point sur les onglets), « Nouveau » sur les documents | oui | rien |
| **6. L'affiche en grand, l'agenda complet** (fait le 22 décembre 2026 : l'heure ne vient que du flux, demande C à flux-conflent ; le gros bouton « Voir sur le site d'origine » de B3 est traité aussi) | B3 (zoom), B7 (heure, lieu, « Ajouter à mon agenda ») | oui | l'heure : à vérifier dans les flux |
| **7. Tenir à 20 communes** (fait le 22 décembre 2026 : puce « Commune » au-delà de 4 communes sur le Fil, et sur Agenda et Documents ; une seule carte de service ; un seul bandeau pour les sites muets) | A8 (liste paresseuse, filtre par commune), A3 (bandeau unique) | oui pour le filtre | rien |
| **8. Finitions** (fait le 22 décembre 2026 : titres lus moins noirs, chevron et texte en 16 sur l'annonce, « Nouveau » avec le chevron, coche du PDF déjà téléchargé, texte de « Ta commune ? », mot « Allumer », fondu, tailles souples, annonces du lecteur d'écran ; restent : la force des notifications d'alerte, « PV » dans les titres côté flux-conflent, et ta vérification sur le téléphone, partie G) | les [Petit] de B et C, A9 après ta vérification | selon le cas | — |

Le lot 1 est celui que je ferais en premier : petit, sans risque, et c'est lui qu'on sent le plus chaque jour.

## G. Ce que toi seul peux vérifier sur ton téléphone

1. **Place perdue (A4)** : dans le Fil, descends de quelques annonces, choisis la puce d'une commune, ouvre une annonce, reviens. Es-tu au même endroit, avec le même filtre ? Même essai dans Réglages → Sources avec une recherche.
2. **Grands textes (A9)** : Réglages du téléphone → Affichage → Taille de la police au maximum. Regarde l'Agenda (pavés de date), « Ta commune ? » (bouton), Réglages (Système / Clair / Sombre). Quelque chose est-il coupé ?
3. **Plein soleil** : dehors, en thème clair, les cartes et le champ de recherche se voient-ils encore ?
4. **Une affiche** : ouvre une annonce avec une affiche. Arrives-tu à lire le texte de l'image ?
5. **Vitesse de Documents** : suis une dizaine de communes, ouvre Documents, tape un mot. Est-ce que ça suit ?
6. **TalkBack** (si tu veux aller au bout) : Réglages du téléphone → Accessibilité → TalkBack, puis parcours le Fil. Écoute ce qui est dit sur une carte.
