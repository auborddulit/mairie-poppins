<img src="docs/icon.png" alt="" width="96" align="right">

# Mairie Poppins

Les annonces de ta mairie et de ta communauté de communes sur ton téléphone, avec une notification à chaque nouvelle, **sans Google, sans compte et sans traceur**.

*Un panneau de sucre aide la nouvelle à passer.*

> **Appli non officielle.** Mairie Poppins n'est liée à aucune mairie, à aucune communauté de communes ni à PanneauPocket. Elle lit ce que ces organismes publient déjà en ligne. La source fait foi.

## Ce qu'elle fait

- Rassemble les annonces de la mairie de Fillols, de la CC Conflent Canigó et de la mairie de Catllar, la vigilance Météo-France et les crues de la Têt.
- Vérifie 4 fois par jour et te prévient, source par source : une cloche par établissement.
- Fonctionne sans services Google (CalyxOS, /e/OS, GrapheneOS…).

Le détail est dans le [cahier des charges](docs/cahier-des-charges.md), et les écrans dans les [maquettes](docs/maquettes/).

## Sur iPhone ou ordinateur

Une [version web](https://auborddulit.github.io/mairie-poppins/), à ouvrir par un simple lien : les alertes en cours, les annonces et l'agenda des communes choisies, sans compte. Elle n'envoie pas de notifications. Le code est dans `web/`.

## Installer

Android 8.0 ou plus récent. Un seul APK, pour tous les téléphones.

1. Depuis le téléphone, télécharge [MairiePoppins.apk](https://github.com/auborddulit/mairie-poppins/releases/latest/download/MairiePoppins.apk), puis ouvre-le. Android demande une fois l'autorisation d'installer une appli venue du navigateur.
2. Ou ajoute `https://github.com/auborddulit/mairie-poppins` dans [Obtainium](https://obtainium.imranr.dev/).

### Mises à jour

L'appli se met à jour elle-même, pour qui n'a ni Obtainium ni F-Droid :

- À l'ouverture, au plus une fois par jour, elle demande à GitHub s'il y a une nouvelle version. Une carte l'annonce dans le Fil. Cette recherche se coupe dans **Réglages → L'appli** ; elle est éteinte d'office si l'appli vient d'Obtainium ou d'un magasin d'applis.
- **Rien n'est téléchargé sans « Mettre à jour ».** La première fois, Android demande d'autoriser Mairie Poppins à installer des applis.
- Avant l'installation, l'appli contrôle l'empreinte SHA-256 publiée avec la version, l'identifiant, le numéro de version (toujours supérieur) et le certificat de signature (le même que celui de l'appli installée). Sinon, le fichier est effacé.

### Contrôler soi-même

Chaque [version](https://github.com/auborddulit/mairie-poppins/releases) a son APK et son empreinte, `MairiePoppins.apk.sha256`. Empreinte SHA-256 du certificat de signature :

```
60:11:89:9B:87:70:55:D0:33:C9:1E:F7:49:04:BB:73:AB:81:8B:22:6B:74:17:EE:D3:B5:BB:51:90:65:AB:60
```

## Vie privée

L'appli demande les pages et les flux des seules sources que tu suis. Ces sites, et GitHub pour les flux fabriqués par [flux-conflent](https://github.com/auborddulit/flux-conflent), voient l'adresse IP de ton téléphone, comme pour n'importe quelle page web. Les images des annonces sont demandées au site qui les publie, une seule fois chacune, pour les vignettes. GitHub est aussi consulté au plus une fois par jour pour savoir s'il y a une nouvelle version de l'appli (réglable). Rien d'autre ne sort : ni position, ni identifiant, ni statistique.

La version web ne lit que GitHub, qui la publie avec les flux ; les communes choisies et ce qui a déjà été vu restent dans le navigateur.

## Licence

Code : [AGPL-3.0-or-later](LICENSE). Icône au trait (style Arcticons) : CC BY-SA 4.0.

---

## English

Your town hall's and your community of communes' notices on your phone, with a notification for each new one, **no Google, no account, no tracker**. Unofficial app: the source is always authoritative.

**Install** (Android 8.0 or later): download [MairiePoppins.apk](https://github.com/auborddulit/mairie-poppins/releases/latest/download/MairiePoppins.apk) from the phone, or add this repository to Obtainium. The app can then update itself: it asks GitHub for a new version at most once a day (can be turned off, and off by default when installed by Obtainium or a store), downloads nothing without your consent, and checks the SHA-256, application ID, version and signing certificate before installing.

**iPhone or computer**: a [web version](https://auborddulit.github.io/mairie-poppins/) shows the current alerts, notices and events of your communes, without an account or notifications.

License: AGPL-3.0-or-later. Line icon: CC BY-SA 4.0.
