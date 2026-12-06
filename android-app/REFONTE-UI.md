# Refonte de l'interface de l'appli Android : brief pour Claude Code

> À poser dans le dépôt `all-your-tank` (par exemple `android-app/REFONTE-UI.md`), puis à donner à Claude Code :
> « Lis `android-app/REFONTE-UI.md` et réalise l'étape 1. »

## 1. Contexte

Le dépôt surveille 3 cuves de brasserie : un Arduino Nano ESP32 lit 3 sondes DS18B20 et envoie les
températures sur Adafruit IO toutes les 20 secondes. L'appli Android (`android-app/`) lit ces valeurs,
règle la consigne de chaque cuve (cible et tolérance), affiche un widget et envoie des notifications
d'alerte.

L'appli fonctionne. On refait **uniquement l'interface** : vues XML vers Jetpack Compose, widget XML vers
Jetpack Glance. La logique existante (lecture et envoi Adafruit IO, cache, alertes, tâche de fond) est
conservée.

Les maquettes validées sont dans le canevas « All your tank : pistes UI Android », page
**« V2 · Piste A, cadrans »**, rangée **A2 · Palette neutre noir et blanc** :
<https://claude.ai/artifact/87JwXne6sESbg4jPRdayNy>. Ce document en reprend tout ce qu'il faut pour coder ;
il fait foi en cas de doute.

### Ce qui a été décidé

| Sujet | Décision |
| --- | --- |
| Apparence | Piste **A2 « neutre »** : fond blanc ou noir, texte noir ou blanc, gris neutres, une couleur d'accent (noire ou blanche par défaut). Seules les alertes sont en couleur. |
| Cadrans | Gardés **partout** (accueil, détail, widget), petits si besoin, sur **une échelle commune** à toutes les cuves (le réglage existant « échelle du cadran », −5 à 35 °C par défaut). On distingue ainsi d'un coup d'œil les cuves froides et chaudes. |
| Accueil | Les 3 cuves sur un seul écran (plus d'onglets), cuve en alerte en tête, **courbe 24 h avec axes en bas de chaque carte**. |
| Historique | Lu sur Adafruit IO (6 h, 24 h, 7 jours, 30 jours). Rien ne change côté boîtier. |
| Consigne | Feuille du bas : préréglages en puces, règle graduée glissante, tolérance en boutons, bouton **« Envoyer au boîtier »** explicite. |
| Widget | Réécrit en Glance. **3 cadrans côte à côte**, dans l'ordre 1, 2, 3. **Ni mini-courbes ni disposition en lignes.** |
| Hors périmètre | Palette « couleur selon la température » (A3), thème rétro OLED, historique des alertes (icône cloche des maquettes), nombre de cuves réglable, firmware. |

## 2. Contraintes à respecter

1. **Le projet s'adresse à des débutants.** Code en Kotlin, noms et commentaires **en français**, comme
   aujourd'hui (`EtatCuve`, `lireFeeds`, `Rafraichissement`…). Des fichiers courts, chacun commenté en tête.
   Pas de bibliothèque d'injection (Hilt, Koin), pas de Room ni de Retrofit : `HttpURLConnection`,
   `org.json` et `SharedPreferences` ou des fichiers JSON suffisent.
2. **Rien ne doit casser chez l'utilisateur qui met à jour** (l'APK s'installe par-dessus l'ancien) :
   - garder `applicationId = "fr.allyourtank.app"` et la signature (voir `app/build.gradle.kts`) ;
   - garder les **clés SharedPreferences** existantes (`reglages`, `prereglages`, `apparence`, `cache`,
     `alertes` et leurs clés) : les réglages, préréglages, fonds de widgets et le cache doivent survivre ;
   - garder les **noms de classes déclarés dans le manifeste** : `MainActivity` (lanceur),
     `TankWidgetProvider` (récepteur du widget, qui deviendra un `GlanceAppWidgetReceiver`, sinon les
     widgets déjà posés disparaissent), `ReglageWidgetActivity` (configuration du widget) ;
   - garder l'extra `MainActivity.EXTRA_CUVE` (0, 1 ou 2), utilisé par le widget et les notifications.
3. **Versions** : `minSdk 26` (ne pas monter), `compileSdk`/`targetSdk 34` sauf si une dépendance l'exige.
   La fabrication GitHub (`.github/workflows/appli-android.yml`) utilise Gradle 8.7 et Java 17 et doit
   continuer à passer (`gradle assembleRelease`). Le projet est en AGP 8.5.2 et Kotlin 1.9.24 : soit
   garder Kotlin 1.9.24 avec le compilateur Compose 1.5.14 (`composeOptions`), soit passer à Kotlin 2.0.x
   avec le plugin `org.jetbrains.kotlin.plugin.compose`. **Vérifier la compatibilité avant de choisir**,
   et le noter dans le message de commit.
4. **Limites d'Adafruit IO (compte gratuit)** : 30 valeurs envoyées par minute ; un envoi de consigne
   compte pour 2 (cible + tolérance). Les lectures ne comptent pas dans cette limite, mais toutes les
   requêtes HTTP sont plafonnées à 300 par minute. Données gardées 30 jours.
5. **Les alertes ne changent pas** (`Alertes.kt`) : mêmes règles, mêmes textes, même canal.
6. **Accessibilité** : cibles tactiles d'au moins 48 dp, contraste AA, le sens jamais porté par la
   couleur seule (toujours un mot ou une icône : « Trop chaud », ▲, ✓), `contentDescription` sur les
   cadrans et les courbes.
7. **Une étape = une ou plusieurs commits sur une branche `refonte-ui`**, chaque étape fabrique un APK
   qui fonctionne. Ne pas pousser sur `main` sans accord.

## 3. Apparence A2

### Couleurs

Elles remplacent `res/values/colors.xml` et `res/values-night/colors.xml`, et deviennent le thème
Compose (`ui/Theme.kt`). Le thème suit le téléphone ou est forcé (réglage existant `Apparence.theme`).

| Rôle | Clair | Sombre | Usage |
| --- | --- | --- | --- |
| `fond` | `#FFFFFF` | `#000000` | Fond des écrans |
| `carte` | `#F3F3F3` | `#161616` | Cartes, champs, carte Consigne |
| `encre` | `#000000` | `#FFFFFF` | Texte, courbes, aiguille normale |
| `attenue` | `#5E5E5E` | `#9E9E9E` | Textes secondaires, étiquettes d'axes |
| `piste` | `#E0E0E0` | `#2A2A2A` | Arc de fond des cadrans |
| `graduation` | `#A0A0A0` | `#4A4A4A` | Graduations des cadrans |
| `grille` | `#DADADA` | `#2A2A2A` | Grilles des courbes, séparateurs |
| `alerte` | `#B42318` | `#FF6F61` | Trop chaud : aiguille, valeur, texte, bordure |
| `froid` | `#1D5FA8` | `#8CC4FF` | Trop froid : aiguille, valeur, texte, bordure |
| `carte_chaud` | `#FDEBE9` | `#2A1412` | Fond d'une carte trop chaude |
| `carte_froid` | `#E6EEF8` | `#0F1B2A` | Fond d'une carte trop froide |
| `accent` | `encre` | `encre` | Arc de tolérance, bande de tolérance (12 % d'opacité), ligne de cible, bouton principal |

**Couleur d'accent** (réglage existant `Apparence.couleur`) : ajouter une valeur **« Neutre »**, qui devient
la valeur par défaut (accent = `encre`). Les couleurs existantes (Ambre, Houblon, Blonde, Cuivre, Prune,
Menthe) et « Couleur du téléphone » restent proposées. Un utilisateur qui avait déjà choisi une couleur la
garde.

### Texte

Police du système (Roboto). **Tous les nombres en chiffres tabulaires** (`fontFeatureSettings = "tnum"`).
Virgule décimale française partout à l'écran (`Format.court`, `Format.temp`), point pour les envois
(`Format.envoi`).

| Élément | Taille |
| --- | --- |
| Titre de l'accueil « Brasserie » | 28 sp, semi-gras |
| Nom de cuve sur une carte | 20 sp, semi-gras |
| Textes de carte | 14 sp |
| Étiquettes d'axes | 11 sp, `attenue` |
| Température au centre d'un cadran | environ 24 % de la largeur du cadran |

## 4. Le cadran (composant central)

Un seul code de dessin, utilisé par l'appli (Compose) et par le widget (image). Partir de `Jauge.kt`,
qui fait déjà un arc de 240° : le transformer en **une fonction de dessin sur `android.graphics.Canvas`**
(utilisable dans Compose via `drawIntoCanvas { it.nativeCanvas }`, et dans Glance via un `Bitmap`).

**Géométrie**, dans une boîte de 100 × 84 unités mise à l'échelle :

- centre (50, 52), rayon 40 ; arc de **240°**, ouvert vers le bas : `echelleMin` en bas à gauche (210°),
  `echelleMax` en bas à droite (−30°) ;
- l'échelle est **commune** à toutes les cuves : `Reglages.echelleMin` à `Reglages.echelleMax`
  (−5 à 35 °C par défaut), jamais centrée sur la consigne ;
- **piste** : l'arc complet, couleur `piste`, épaisseur 6 unités (5 pour le grand cadran, 8 pour le
  petit) ;
- **arc de tolérance** : de `cible − tolérance` à `cible + tolérance`, même épaisseur, couleur `accent` ;
- **graduations** à l'intérieur de l'arc, couleur `graduation` : tous les 5 °C pour les cadrans
  moyens et petits, tous les 1 °C (plus longues tous les 5) pour le grand, avec les nombres tous les
  10 °C (taille 5,5 unités, `attenue`) ;
- **aiguille** : un trait court à bouts ronds qui traverse l'arc, de r − 8 à r + 7 environ, avec un
  liseré de la couleur du fond derrière lui (3 unités plus large) pour la détacher de l'arc de
  tolérance. Couleur : `encre` si la mesure est dans la tolérance, `alerte` si trop chaud, `froid` si
  trop froid, `attenue` si la mesure date de plus de 10 minutes ou s'il n'y a pas de mesure (alors pas
  d'aiguille du tout) ;
- **valeur** au centre (« 22,4 », une décimale) et « °C » dessous, en petit ; même couleur que
  l'aiguille. Le petit cadran du widget n'a pas de valeur au centre ;
- une température hors échelle met l'aiguille en butée au bout de l'arc.

**Tailles** : accueil 124 dp, détail 250 dp, widget moyen 92 dp, widget compact 44 dp, widget petit 46 dp.

**Accessibilité** : description du type « IPA : 22,4 °C, trop chaud, tolérance 20 à 22 °C ».

## 5. Les écrans

Le parcours : l'**accueil** montre les 3 cuves ; toucher une carte ouvre le **détail** ; « Modifier » ouvre
la **feuille de consigne** ; « Envoyer » ramène au détail. L'icône Réglages de l'accueil ouvre les
**réglages**. Le **widget** et les **notifications** ouvrent directement le détail de la cuve concernée
(`EXTRA_CUVE`). Une seule activité (`MainActivity`) avec une navigation Compose simple (un état
« écran courant » dans le ViewModel suffit ; `navigation-compose` est accepté s'il reste lisible). Le
bouton retour du téléphone revient à l'écran précédent.

### 5.1 Accueil

Maquette : « A2 · Neutre · Accueil ».

```
Brasserie                                   [⚙]
● Boîtier en ligne · relevé il y a 40 s
┌──────────────────────────────────────────────┐
│ ╭cadran╮  IPA  Cuve 2                        │  ← bordure 2 dp alerte
│ │ 22,4 │  ▲ Trop chaud · +1,4                │     fond carte_chaud
│ ╰──────╯  Cible 21 ±1 · Repos diacétyle      │
│           En hausse : +1,4 °C en 3 h         │
│ ──────────────────────────────────────────── │
│ 22┤          courbe 24 h            ╭──●     │
│ 20┤┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄╯        │
│ 18┤                                          │
│    13 h    19 h    1 h    7 h    13 h        │
└──────────────────────────────────────────────┘
(carte Blonde, puis carte Pils, même structure)
```

- **En-tête** : « Brasserie » à gauche, bouton icône Réglages (48 dp) à droite. Pas de bouton ↻ :
  **tirer vers le bas pour actualiser** (pull-to-refresh) relit Adafruit IO.
- **Ligne d'état** sous le titre (14 sp, `attenue`, pastille de 8 dp) :
  - « Boîtier en ligne · relevé il y a 40 s » (âge de la mesure la plus récente) ;
  - « Hors ligne · dernières valeurs de 12:58 » si la lecture a échoué (le cache reste affiché) ;
  - « Le boîtier n'envoie plus rien depuis 25 min » si toutes les cuves ont une mesure de plus de 10 min ;
  - « Touchez Réglages pour entrer votre compte Adafruit IO » si le compte n'est pas réglé.
- **Ordre des cartes** : d'abord les cuves en alerte (trop chaude, trop froide, sonde muette), puis les
  autres, dans l'ordre 1, 2, 3.
- **Carte** : coins de 28 dp, fond `carte` (ou `carte_chaud` / `carte_froid` avec une bordure de 2 dp
  `alerte` / `froid`). Les cartes gardent leur **hauteur naturelle** et ne s'étirent pas pour remplir
  l'écran ; leur structure est la même dans tous les cas, donc **une carte en alerte n'est pas plus haute
  que les autres**. Toute la carte est cliquable (ouvre le détail).
  1. Rangée du haut : le **cadran (124 dp)** à gauche, puis une colonne de 4 lignes :
     - nom de la cuve (20 sp semi-gras) + « Cuve N » (14 sp, `attenue`) ;
     - ligne d'état, hauteur fixe de 22 dp : « ✓ Dans la cible · +0,3 » (semi-gras, `encre`),
       « ▲ Trop chaud · +1,4 » (gras, `alerte`), « ▼ Trop froid · −0,8 » (gras, `froid`),
       « Sonde muette depuis 25 min » (`attenue`), « Cible non réglée » (`attenue`) ;
       l'écart est mesure − cible, signé, une décimale ;
     - « Cible 21 ±1 · Repos diacétyle » : le nom du préréglage seulement si la cible et la tolérance
       correspondent exactement à un préréglage ;
     - tendance (`attenue`), calculée sur l'historique : écart entre la moyenne des 15 dernières minutes
       et celle d'il y a 3 h. Moins de 0,3 °C : « Stable sur 3 h » ; sinon « En hausse : +1,4 °C en 3 h »
       ou « En baisse : −0,9 °C en 3 h ». Rien si l'historique manque.
  2. Un séparateur de 1 dp (`grille`), puis la **courbe 24 h** sur toute la largeur de la carte :
     - hauteur de tracé 56 dp ; **échelle verticale propre à chaque cuve** (sinon une cuve stable serait
       plate), de min − 0,5 à max + 0,5 °C sur 24 h, en incluant la bande de tolérance ;
     - **3 graduations horizontales** arrondies (pas de 1, 2 ou 5 °C selon l'étendue), lignes `grille`,
       nombres à gauche (11 sp, `attenue`, colonne de 18 dp) ;
     - **repères verticaux pointillés toutes les 6 h** et axe des heures sous la courbe (11 sp) : 5
       étiquettes en heures locales rondes, de −24 h à maintenant (« 13 h, 19 h, 1 h, 7 h, 13 h ») ;
     - **bande de tolérance** (`accent` à 12 %) qui suit l'historique de la consigne (marche d'escalier
       quand la consigne a changé) et **ligne de cible** en pointillés (`accent`, 1,2 dp) ;
     - la courbe (2 dp, `encre`, ou `alerte`/`froid` si la cuve est en alerte) et un **point de 8 dp** sur
       la dernière mesure, avec un liseré de la couleur de la carte ;
     - pendant le chargement : la zone garde sa taille, vide ; si l'historique est indisponible :
       « Historique indisponible » centré en `attenue`.

### 5.2 Détail d'une cuve

Maquette : « A2 · Neutre · Détail ».

- **Barre du haut** : bouton retour (48 dp), nom de la cuve (22 sp) avec « Cuve 2 · relevé il y a 40 s »
  dessous, et un badge d'état à droite si alerte (« ▲ CHAUD », fond `alerte`, texte blanc).
- **Grand cadran** (250 dp) centré, puis, si alerte, une ligne « +1,4 °C au-dessus de la tolérance
  (22) » en `alerte` (ou « en dessous… (18) » en `froid`).
- **Choix de la période** : boutons segmentés **6 h · 24 h · 7 jours · 30 jours** (24 h par défaut), hauteur
  40 dp, contour `attenue`, segment choisi sur fond `carte` foncé.
- **Graphique** dans une carte (coins 28 dp, hauteur de tracé 190 dp) : graduations Y à gauche (pas
  arrondi, 4 valeurs environ), grille, bande de tolérance en escalier, ligne de cible pointillée, la
  courbe, le point final ; **un repère vertical pointillé à chaque changement de consigne**, avec une
  petite étiquette (« 7 h · Repos diacétyle ») ; axe des heures (ou des jours pour 7 et 30 jours) dessous.
- **Carte Consigne** : « Consigne · Repos diacétyle » (13 sp, `attenue`), « 21 °C ±1 » (24 sp), « Depuis 7 h
  ce matin » (date du dernier changement de `cible-cuveN`), et un bouton **« Modifier »** (48 dp, fond
  `accent`, texte inverse, icône de curseurs) qui ouvre la feuille.

### 5.3 Feuille « Consigne »

Maquette : « A2 · Neutre · Consigne ». Une `ModalBottomSheet` au-dessus du détail.

- Titre « Consigne de l'IPA », sous-titre « Cuve 2 · actuellement 21 °C ±1 ».
- **Préréglages** : une puce par préréglage (« Garde à froid · 2 ±1 », « Ale · 19 ±1 »…), qui remplit
  cible et tolérance d'un geste ; la puce correspondant aux valeurs choisies est sélectionnée. Une puce
  **« + Enregistrer »** crée un préréglage avec les valeurs choisies (demande un nom).
- **Cible** : valeur au centre (44 sp, « 20,5 °C »), « avant : 21 °C » dessous quand elle a changé,
  boutons ronds − et + (48 dp, pas de 0,5 °C) de chaque côté, et une **règle graduée glissante**
  horizontale : repère central fixe, graduations tous les 0,5 °C, nombres tous les 1 °C, zone de
  tolérance surlignée ; on la fait glisser, la valeur s'aimante au 0,5 °C ; bornes `echelleMin` à
  `echelleMax`. Retour haptique léger à chaque cran.
- **Tolérance** : boutons segmentés **±0,5 · ±1 · ±2 · ±3**. Si la tolérance actuelle n'est pas dans la
  liste (par exemple ±20 pour un préréglage « Vide »), l'ajouter comme cinquième segment.
- Résumé : « Alerte en dessous de **19,5 °C** et au-dessus de **21,5 °C**. »
- Boutons **« Annuler »** (contour) et **« Envoyer au boîtier »** (plein, `accent`, icône d'envoi),
  désactivé tant que rien n'a changé. Sous les boutons : « Le boîtier reçoit la consigne quelques
  secondes après l'envoi. »
- L'envoi fait les 2 `POST` (`cible-cuveN`, `fourchette-cuveN`), met à jour le cache
  (`Cache.mettreAJour`), ferme la feuille et affiche un message « Consigne envoyée » ; en cas d'erreur,
  la feuille reste ouverte avec le message de `ErreurLecture` (« Trop d'envois, réessayez dans une
  minute »…).
- **On supprime** les − / + de l'ancien écran et l'envoi automatique après 1,5 s.

### 5.4 Réglages

Même contenu qu'aujourd'hui (`ReglagesActivity` et `activity_reglages.xml`), réécrit en Compose, sur un
écran de la même activité :

- compte Adafruit IO (utilisateur, clé masquée), bouton **« Enregistrer et tester »** ;
- noms des 3 cuves ;
- échelle des cadrans (min, max ; limites et écart minimal de `Reglages.kt`), avec la mention « Commune
  aux 3 cuves, dans l'appli et le widget » ;
- éditeur de préréglages (nom, cible, tolérance ; ajouter, supprimer) ;
- apparence : thème (Téléphone, Clair, Sombre), couleur d'accent (Neutre par défaut, puis les couleurs
  existantes et Couleur du téléphone), fond des nouveaux widgets (Opaque, Semi-transparent, Transparent).

### 5.5 Widget (Glance)

Maquette : « A2 · Neutre · Widgets ».

| Taille | Contenu |
| --- | --- |
| Petit (2 × 2) | 3 petits cadrans (46 dp) sans valeur au centre ; dessous, la température (14 sp semi-gras) et le nom (11 sp) |
| Compact (4 × 1) | 3 colonnes : petit cadran (44 dp) à gauche, nom (12 sp) et température (17 sp) à côté |
| Moyen (4 × 2 et plus) | 3 colonnes : nom (13 sp), cadran de 92 dp avec la valeur au centre, puis « 19 ±1 » ou « ▲ CHAUD +1,4 » (gras, `alerte`) |

- Les cuves restent **dans l'ordre 1, 2, 3** (pas de tri) ; l'alerte se repère à l'aiguille, à la valeur
  et au texte rouges (bleus si trop froid). **Pas de fond rouge, pas de courbe.**
- `SizeMode.Responsive` avec ces 3 tailles. Fond opaque (`fond`, coins arrondis du système),
  semi-transparent, ou **transparent** : textes et cadrans blancs, piste blanche à 35 %, ombre légère sur
  les textes, comme aujourd'hui. Fond et couleur choisis par widget (`Apparence.fondWidget`,
  `couleurWidget`).
- Les cadrans sont dessinés en `Bitmap` avec le code du §4 (Glance ne dessine pas librement).
- Toucher une colonne ouvre le détail de cette cuve et relance une lecture (comportement actuel).
- `TankWidgetProvider` devient un `GlanceAppWidgetReceiver` (même nom de classe, même
  `tank_widget_info.xml` adapté) ; `ReglageWidgetActivity` est réécrite en Compose avec un aperçu du
  widget.
- Rafraîchissement inchangé : `RafraichirWorker` toutes les 15 minutes et à l'ouverture de l'appli ; il
  appelle la mise à jour Glance à la place de `Dessin.mettreAJourTous`.

### 5.6 États à prévoir partout

Pas de compte réglé ; premier lancement sans cache ; lecture en cours ; hors ligne (afficher le cache et
son heure) ; mesure ancienne de plus de 10 min (aiguille absente, valeur grisée, « il y a 25 min ») ; sonde
muette ; boîtier silencieux ; cible non réglée (pas d'arc de tolérance) ; historique indisponible ; erreur
d'envoi.

## 6. Données et historique

### Ce qui existe et reste

- `AdafruitIO.lireFeeds` : `GET https://io.adafruit.com/api/v2/{utilisateur}/feeds` lit la dernière valeur
  de tous les feeds en une requête.
- `AdafruitIO.envoyer` : `POST …/feeds/{feed}/data`.
- Feeds : `cuve1` à `cuve3` (températures), `cible-cuve1`…, `fourchette-cuve1`… (tolérance).
- `Cache`, `EtatCuve`, `Format`, `Prereglages`, `Reglages`, `Apparence`, `Alertes`, `RafraichirWorker`.

### À ajouter

1. **Historique des températures** : `GET /api/v2/{utilisateur}/feeds/{feed}/data/chart` avec `hours` et
   `resolution` (minutes, valeurs permises : 1, 5, 10, 30, 60, 120, 240, 480, 960). La réponse contient
   `data`, une liste de paires `[date ISO 8601, valeur]`. Une lecture brute de `/data` est limitée à
   1 000 points, d'où l'usage de `/data/chart`.

   | Période | `hours` | `resolution` | Points par cuve |
   | --- | --- | --- | --- |
   | 6 h | 6 | 1 | 360 |
   | 24 h | 24 | 5 | 288 |
   | 7 jours | 168 | 30 | 336 |
   | 30 jours | 720 | 120 | 360 |

2. **Historique de la consigne** : `GET …/feeds/cible-cuveN/data?limit=100` et `…/fourchette-cuveN/data?limit=100`
   (valeurs + `created_at`) pour dessiner la bande de tolérance en escalier et les repères de changement.
3. **Cache de l'historique** : un fichier JSON par cuve et par période dans `filesDir`, relu seulement s'il
   a plus de 5 minutes (ou sur pull-to-refresh). À l'ouverture de l'accueil : 3 requêtes `chart` (24 h)
   + 6 requêtes de consigne au plus.
4. **Gestion d'erreurs** : mêmes messages que `ErreurLecture` ; un historique en échec n'empêche jamais
   d'afficher les dernières valeurs.

## 7. Architecture cible

```
ui/          écrans Compose (AccueilEcran, DetailEcran, ConsigneFeuille, ReglagesEcran),
             composants (Cadran, CourbeCuve, RegleGraduee), Theme.kt
CuvesViewModel.kt   un seul ViewModel : StateFlow d'un état par écran, envoi de la consigne
Depot.kt            la seule porte vers les données : AdafruitIO + Cache + préférences
widget/      CuvesWidget (Glance), TankWidgetProvider, ReglageWidgetActivity
```

- Les écrans ne parlent qu'au ViewModel ; le ViewModel ne parle qu'au `Depot` ; `RafraichirWorker` passe
  aussi par le `Depot`. Le widget et l'appli affichent donc les mêmes chiffres.
- Les appels réseau restent bloquants (`HttpURLConnection`) et sont faits dans
  `withContext(Dispatchers.IO)`.
- Fonctions pures et testables à isoler : graduations « arrondies » d'un axe, tendance sur 3 h,
  correspondance avec un préréglage, lecture du JSON `chart`, angle d'une température sur le cadran.

| Fichier actuel | Devenir |
| --- | --- |
| `Cuve.kt` (`EtatCuve`, `Format`) | Gardé, plus des tests |
| `AdafruitIO.kt` | Gardé, + lecture de l'historique et de l'historique de consigne |
| `Reglages.kt`, `Prereglages.kt`, `Apparence.kt` | Gardés (mêmes clés), `Apparence` gagne la couleur « Neutre » |
| `Alertes.kt`, `Rafraichissement.kt` | Gardés, passent par le `Depot` |
| `Jauge.kt` | Gardé et transformé en fonction de dessin du cadran (§4), partagée appli + widget |
| `MainActivity.kt`, `ReglagesActivity.kt`, `ReglageWidgetActivity.kt` | Réécrits en Compose (`ReglagesActivity` disparaît : écran de `MainActivity`) |
| `Dessin.kt`, `Choix.kt`, `Palette.kt`, `Base.kt` | Remplacés par `ui/Theme.kt` et les composants Compose |
| 9 layouts XML, drawables de fonds et de boutons | Supprimés (garder `ic_launcher_foreground` et `ic_notification`) |

Dépendances ajoutées : Compose (BOM, `material3`, `activity-compose`, `lifecycle-viewmodel-compose`,
`ui-tooling-preview`) et `glance-appwidget`. `work-runtime-ktx` reste.

## 8. Plan en 8 étapes

Chaque étape : un APK qui s'installe par-dessus le précédent, `gradle assembleRelease` qui passe, les
tests qui passent, un résumé de ce qui a changé. **S'arrêter après chaque étape** pour validation.

1. **Socle Compose.** Ajouter Compose et Material 3 (voir contrainte 3), `ui/Theme.kt` avec les couleurs
   du §3 (clair, sombre, thème forcé, accent). Les écrans XML restent en place.
   *Terminé quand* : l'appli s'ouvre comme avant, une `@Preview` du thème s'affiche.
2. **Couche données.** `Depot`, lecture de l'historique et de la consigne, cache JSON, `CuvesViewModel`.
   Tests JVM : `EtatCuve`, `Format`, lecture du JSON `chart`, graduations d'axe, tendance, préréglage
   correspondant. *Terminé quand* : tests verts, rien de visible ne change.
3. **Cadran et accueil.** Fonction de dessin du cadran (§4) et composant `Cadran` ; nouvel accueil (§5.1)
   avec la courbe 24 h et le pull-to-refresh. Il remplace l'écran à onglets. *Terminé quand* : les 3
   cuves s'affichent avec les vraies données, la cuve en alerte en tête, toutes les cartes de même
   hauteur.
4. **Détail.** Écran §5.2, choix de la période, repères de changement de consigne. `EXTRA_CUVE`
   (notifications, widget) ouvre ce détail.
5. **Feuille de consigne.** §5.3, règle glissante, envoi explicite ; suppression des − / + et de l'envoi
   différé.
6. **Réglages.** §5.4 en Compose ; suppression de `ReglagesActivity` (retirer du manifeste) ; couleur
   « Neutre » par défaut.
7. **Widget Glance.** §5.5 ; `TankWidgetProvider` en `GlanceAppWidgetReceiver`, configuration en Compose ;
   vérifier qu'un widget posé avec l'ancienne version reste en place après la mise à jour.
8. **Ménage.** Supprimer les fichiers et ressources devenus inutiles (`Dessin.kt`, `Choix.kt`, `Palette.kt`,
   `Base.kt`, layouts, drawables), activer R8 (`isMinifyEnabled = true`, règles nécessaires), mettre à
   jour `android-app/README.md` (description des écrans, tableau « Pour les curieux : le code »).

## 9. Points à vérifier en cours de route

- Le JSON exact renvoyé par `/data/chart` sur un vrai compte (format des dates, valeurs en texte ou en
  nombre).
- Le rendu des cadrans dans Glance sur un écran à forte densité (taille du `Bitmap`).
- Si une étape demande une décision non couverte ici (une dépendance, un comportement), **poser la
  question avant de coder**.
