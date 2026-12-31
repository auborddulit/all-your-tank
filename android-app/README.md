# Appli Android

Une petite appli Android pour suivre et régler les 3 cuves depuis le téléphone,
avec un widget pour l'écran d'accueil, **sans Google**. En français et en anglais.

*Toutes tes cuves nous appartiennent.*

> Appli non officielle, sans lien avec Adafruit.

Elle suit le **kit graphisme** commun à mes applis
([auborddulit/kit-graphisme-app](https://github.com/auborddulit/kit-graphisme-app),
branché en sous-module dans `kit-graphisme-app/`) : mêmes couleurs, même en-tête,
mêmes réglages d'apparence. Les maquettes validées sont dans
[`docs/maquettes/`](docs/maquettes/).

## Ce qu'elle fait

**L'accueil** : l'icône et le nom de l'appli en haut, puis les 3 cuves en cartes, celles
qui demandent l'attention (trop chaude, trop froide, sonde muette) en tête. Chaque carte
montre le cadran, l'état (« ✓ Dans la cible », « ▲ Trop chaud », « ▼ Trop froid »…), la
consigne et la courbe des dernières 24 h. Tire l'écran vers le bas pour tout relire. En
attendant la lecture, l'appli montre les dernières valeurs et courbes gardées sur le
téléphone.

Les cadrans ont tous **la même échelle** (−5 à 35 °C par défaut, réglable) : on voit
d'un coup d'œil quelle cuve est froide ou chaude. L'arc de couleur est la tolérance,
l'aiguille la température. Pas d'aiguille s'il n'y a pas eu de mesure depuis plus de
10 minutes. Les alertes sont en rouge, trop chaud comme trop froid : ▲ et ▼ (et les
mots) disent lequel.

**Le détail d'une cuve** (touche une carte) : un grand cadran, la courbe sur 6 h, 24 h,
7 jours ou 30 jours avec la bande de tolérance et les changements de consigne, la
tendance sur 3 h, et la carte **Consigne**. **Modifier** ouvre une feuille : les
**préréglages** en gélules (« Ale · 19 ±1 »…, « + Enregistrer » pour en créer un), la
cible en grand avec **−** et **+** et la règle graduée (pas de 0,5 °C), l'interrupteur
**Surveiller cette cuve** (à couper pour une cuve vide), la tolérance, puis **Envoyer au
boîtier**. Rien ne part tant que tu n'as pas touché ce bouton ; le boîtier reçoit la
consigne quelques secondes plus tard.

**Les réglages** (⚙ en haut de l'accueil), dans cet ordre : compte Adafruit IO, noms des
cuves, échelle des cadrans, préréglages (un seul bouton **Enregistrer et tester** pour
tout cela), aide pour le widget, puis :

- **Apparence** : thème *Système · Clair · Sombre*, et couleur d'accent : *Système* (la
  couleur de ton fond d'écran, Android 12 et plus ; torrent avant) ou l'une des
  6 couleurs du kit (Grenat, Abricot, Genêt, Sapin, Torrent, Gentiane). Appliqué tout de suite.
- **Langue** : *Système · Français · English*.
- **L'appli** : **À propos** (version, « Quoi de neuf », ce que l'appli envoie sur
  Internet, licence, code source, bibliothèques).

**Le widget** : les 3 cuves côte à côte, dans l'ordre 1, 2, 3, chacune avec son cadran.
Sa disposition suit la place qu'on lui donne (appui long, puis tirer les poignées) :

| Place | Contenu |
|---|---|
| Petit (2 × 2) | petit cadran, dessous la température et le nom |
| Très bas (4 × 1) | petit cadran, à côté le nom et la température |
| Large et peu haut | grand cadran avec la température au centre, le nom dessous |
| Moyen (4 × 2 et plus) | le nom, le cadran avec la température, puis « 19 ±1 » ou « ▲ CHAUD +1,4 » |

Chaque cuve a **sa couleur** (son nom et sa zone de tolérance) : *Système*, une des
6 couleurs du kit, ou *Perso* (tu choisis une teinte, l'appli en tire une version
lisible en clair et en sombre). Par défaut : Système, Abricot et Sapin. Le fond est la
couleur des cartes du kit : *Opaque*, *Semi-transparent* (à 50 %) ou *Transparent*
(textes blancs, pour se lire sur le fond d'écran). Le widget suit le mode clair ou
sombre du téléphone. Il se met à jour environ toutes les 15 minutes (le minimum
qu'Android autorise) et à chaque ouverture de l'appli. Touche une cuve pour ouvrir son
détail. Quand tu poses un widget, un écran s'ouvre pour régler son fond et ses
couleurs, avec un aperçu ; tu y reviens par appui long sur le widget, puis le crayon.

**Les notifications** : à chaque relevé (environ toutes les 15 minutes), l'appli vérifie
les cuves et prévient avec une notification, qui suit les réglages du téléphone (son,
vibration, pop-up) :

| Notification | Quand |
|---|---|
| « IPA trop chaude : 22,4 °C » (ou trop froide) | La température sort de cible ± tolérance |
| « Pils : la sonde ne mesure plus » | Une seule cuve n'a plus de mesure depuis plus de 10 min |
| « Le boîtier n'envoie plus rien » | Aucune cuve n'a de mesure depuis plus de 10 min (courant, WiFi) |

Tant que le problème dure, un rappel arrive toutes les heures. Quand tout redevient
normal, la notification s'efface d'elle-même. Touche-la pour ouvrir l'appli sur la cuve
concernée. Pour une cuve vide, coupe **Surveiller cette cuve** dans la feuille de
consigne, puis **Envoyer au boîtier** : la tolérance est grande ouverte (±99), plus
aucune alerte de température (téléphone, écran du boîtier, e-mails), et plus de
notification si sa sonde est débranchée (le boîtier, lui, signale encore « SONDE » dans
son e-mail). Pour reprendre la surveillance, réactive l'interrupteur ou choisis un
préréglage, puis envoie. Au premier lancement, Android (13 et plus) demande l'autorisation
d'afficher des notifications : réponds **Autoriser**. Le son et le pop-up se règlent
dans les paramètres du téléphone : Applications → All Your Tank → Notifications →
« Alertes des cuves ».

**Mettre les alertes en pause** (en déplacement, quand tu ne peux rien faire avant une
certaine heure) :

- **sous une alerte** : **Pause 1 h**, **Pause 4 h** ou **Choisir…**, pour la cuve
  concernée (pour « Le boîtier n'envoie plus rien », toutes les alertes) ;
- **dans le détail d'une cuve** : la carte **Alertes**, pour cette cuve ;
- **sur l'accueil** : la cloche en haut, pour toutes les alertes.

Dans l'appli, choisis 1 h, 4 h, 8 h, demain matin (8 h), ou une date et une heure
précises. Un bandeau sur l'accueil (toutes les alertes) ou une cloche barrée sur la carte
(une cuve) rappelle la pause ; **Réactiver** l'arrête avant la fin.

Pendant la pause, un problème déjà signalé se tait, **même s'il s'aggrave**. Un nouveau
problème (une autre cuve, une sonde, le boîtier) prévient une seule fois, sans rappel. À
la fin, si le problème dure, le rappel arrive (Android peut le retarder de quelques
minutes, et il faut du réseau). La pause ne concerne que ce téléphone : l'écran du boîtier
et les e-mails d'Adafruit IO continuent.

## Installer

L'appli n'est pas sur le Play Store : GitHub la fabrique automatiquement à chaque
modification de ce dossier.

1. Sur le téléphone, ouvre la page **Releases** du dépôt GitHub (colonne de droite de la
   page d'accueil du dépôt, ou adresse `…/all-your-tank/releases/latest`).
2. Touche **AllYourTank.apk** pour le télécharger.
3. Ouvre le fichier téléchargé. Android demande d'autoriser l'installation
   d'applications depuis ton navigateur (« sources inconnues ») : accepte, puis
   **Installer**.
4. Pour une nouvelle version, refais la même chose : elle s'installe par-dessus
   l'ancienne, sans perdre tes réglages, tes préréglages ni tes widgets.

## Régler l'appli

1. Ouvre l'appli **All Your Tank**, puis **Réglages** (⚙ en haut).
2. Entre ton **nom d'utilisateur** et ta **clé** Adafruit IO (sur io.adafruit.com,
   icône de clé jaune).
3. Donne un nom à chaque cuve, par exemple le nom de la bière.
4. Règle l'**échelle des cadrans** : la température du début et de la fin des cadrans
   (par défaut -5 à 35 °C, au moins 5 °C d'écart). L'appli et le widget utilisent
   tous la même échelle.
5. Modifie la liste des **préréglages** si besoin : nom, cible en °C, tolérance en ± °C.
6. Touche **Enregistrer et tester**.

## Ajouter le widget

1. Appui long sur un espace vide de l'écran d'accueil.
2. **Widgets**, puis **All Your Tank**.
3. Fais glisser le widget sur l'écran. L'écran de réglage s'ouvre : choisis le fond et
   les couleurs, puis **Ajouter le widget**. Agrandis-le si besoin.

## Vie privée

L'appli ne parle qu'à **Adafruit IO** (io.adafruit.com), avec ton nom d'utilisateur et
ta clé : pour lire les températures et leur historique, et pour envoyer la consigne au
boîtier. Toutes les 15 minutes en tâche de fond, et quand l'appli est ouverte. Rien
d'autre ne sort du téléphone. La clé est gardée dans la mémoire privée de l'appli,
inaccessible aux autres applis. Si tu perds le téléphone, régénère la clé sur
io.adafruit.com (**Regenerate Key**), puis mets la nouvelle dans le boîtier (`secrets.h`).

## Licence

MIT, comme tout le dépôt (voir [LICENSE](../LICENSE)). Le kit graphisme est lui aussi
sous MIT ; la police Outfit, sous SIL Open Font License.

## Comment ça marche

L'appli lit en une seule requête la dernière valeur de tous les feeds du compte
(`GET https://io.adafruit.com/api/v2/{utilisateur}/feeds`), et écrit la consigne
dans les feeds `cible-cuveX` et `fourchette-cuveX` (la tolérance ; `POST …/feeds/{feed}/data`) :

| Feed | Rôle |
|---|---|
| `cuve1` … `cuve3` | Température (lue) |
| `cible-cuve1` … | Cible (lue et écrite) |
| `fourchette-cuve1` … | Tolérance ± (lue et écrite) |

Les courbes viennent de l'historique des feeds (`GET …/feeds/{feed}/data/chart`), et les
changements de consigne des dernières valeurs de `cible-cuveX` et `fourchette-cuveX`.
Elles sont gardées 5 minutes sur le téléphone avant d'être relues.

Lire ne compte pas dans la limite de 30 valeurs par minute du compte gratuit. Chaque
consigne envoyée compte pour 2 valeurs (cible et tolérance).

## Pour les curieux : le code

L'interface est écrite avec **Jetpack Compose** (les écrans) et **Jetpack Glance** (le
widget). Les écrans ne parlent qu'au `CuvesViewModel`, qui ne parle qu'au `Depot` ; la
tâche de fond passe aussi par le `Depot` : l'appli et le widget montrent les mêmes
chiffres.

| Fichier | Rôle |
|---|---|
| `Appli.kt` | Démarré avant tout : convertit les anciens réglages d'apparence, prépare les textes |
| `MainActivity.kt` | L'activité de l'appli : accueil, détail, réglages, À propos selon l'écran courant |
| `CuvesViewModel.kt` | L'état de chaque écran, la lecture et l'envoi de la consigne |
| `Depot.kt` | La seule porte vers les données : Adafruit IO, caches, préférences |
| `AdafruitIO.kt` | Lecture et envoi vers Adafruit IO, mémoire des dernières valeurs |
| `Historique.kt`, `CacheHistorique.kt` | Courbes (périodes, lecture du JSON) et leur cache |
| `Cuve.kt` | État d'une cuve (trop chaud, trop froid…) et mise en forme des nombres |
| `Calculs.kt` | Petits calculs testés : graduations, tendance, angle du cadran, tailles du widget |
| `TextesCuves.kt` | Les textes affichés (états, consignes, axes des courbes) |
| `Langue.kt` | Le choix de la langue et `Mots`, les textes hors des écrans |
| `res/values/strings.xml`, `res/values-fr/strings.xml` | Tous les textes, en anglais (par défaut) et en français |
| `Journal.kt`, `CHANGELOG.md` | Le journal des changements, montré par « Quoi de neuf » |
| `CouleurPerso.kt` | La couleur « Perso » d'une cuve du widget, toujours lisible |
| `Cadran.kt` | Dessin du cadran, partagé par l'appli et le widget |
| `Formulaire.kt` | Le formulaire des réglages |
| `Reglages.kt`, `Prereglages.kt`, `Apparence.kt` | Préférences : compte, noms, échelle, préréglages, thème, accent, fond et couleurs des widgets |
| `ui/` | Les écrans Compose (`AccueilEcran`, `DetailEcran`, `ConsigneFeuille`, `PauseFeuille`, `ReglagesEcran`, `AProposEcran`), leurs morceaux (`Cadran`, `CourbeCuve`, `RegleGraduee`) et le thème (`Theme.kt`, au-dessus de `KitTheme`) |
| `widget/` | Le widget Glance (`CuvesWidget`), ses images de cadran, sa mise à jour et son écran de réglage |
| `TankWidgetProvider.kt`, `ReglageWidgetActivity.kt` | Récepteur du widget et écran d'ajout (noms gardés pour les widgets déjà posés) |
| `Rafraichissement.kt` | Lecture régulière en tâche de fond (WorkManager) |
| `Alertes.kt` | Notifications : hors tolérance, sonde en erreur, boîtier silencieux ; mémoire des pauses |
| `Pauses.kt`, `PauseRecepteur.kt` | Pause des alertes : ce qui sonne ou se tait, heure de fin en clair ; boutons des notifications |
| `src/test/` | Tests sur l'ordinateur (`./gradlew testReleaseUnitTest`) |

Fabrication : `.github/workflows/appli-android.yml` (tests, puis appli). Elle se lance
à chaque fusion dans `main` (avec une Release) et à chaque demande de fusion qui touche
l'appli : l'APK de la demande est alors dans l'onglet **Actions**, rubrique
**Artifacts**, pour l'essayer avant de fusionner. Il porte la même signature que la
vraie appli et s'installe donc par-dessus, en gardant les réglages.

Version : **1.2.N**, où N est le numéro de la fabrication GitHub ; le 1.2 se change à la
main dans `app/build.gradle.kts`, avec une entrée dans `CHANGELOG.md` (français et
anglais).

Outils : Android Gradle Plugin 8.13, Kotlin 2.3 (avec le plugin Compose), compilé avec
Android 36, Compose BOM 2025.05.01 (la même que le kit), Gradle 8.14.3 fixé par le wrapper (`./gradlew`, rien à installer). La version
publiée est réduite par **R8** (code inutilisé retiré, noms raccourcis) ; la table des
noms (`mapping.txt`) est gardée avec chaque fabrication pour relire une trace de
plantage. Pour fabriquer à la main : `./gradlew assembleRelease` dans `android-app/`,
ou ouvre ce dossier avec Android Studio. Le kit graphisme est un sous-module : clone
le dépôt avec `git clone --recursive`, ou lance `git submodule update --init`.

**Clé de signature.** Elle n'est pas dans le code : elle est gardée dans les secrets
GitHub du dépôt (**Settings > Secrets and variables > Actions**) :

| Secret | Contenu |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | le fichier de clé (PKCS12, alias `appli`), encodé en base64 |
| `ANDROID_KEYSTORE_PASSWORD` | son mot de passe (le même pour la clé) |

Pour ta propre copie du projet, crée ta clé puis ces deux secrets :

```
keytool -genkeypair -keystore appli.p12 -storetype PKCS12 -alias appli \
        -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 appli.p12    # à coller dans ANDROID_KEYSTORE_BASE64
```

Sans ces secrets, l'appli est signée avec la clé de test d'Android : elle s'installe,
mais pas par-dessus une version signée avec une autre clé.

---

## English

A small Android app to watch and set the 3 brewery tanks from the phone, with a home
screen widget, **without Google**. In English and French.

*All your tank are belong to us.*

> Unofficial app, not affiliated with Adafruit.

- **Home**: the 3 tanks as cards (dial, status, setpoint, 24 h curve), alerts first.
- **Tank detail**: big dial, curve over 6 h to 30 days, and the setpoint sheet (presets,
  target with − / +, tolerance, **Send to the box**).
- **Pause alerts**: from an alert, a tank's page or the bell on the home screen, for a few
  hours or until a date and time. Known problems stay quiet; a new one alerts you once.
- **Settings**: Adafruit IO account, tank names, dial scale, presets, then Appearance
  (System · Light · Dark, 7 accent colours), Language and About.
- **Widget**: the 3 tanks, one colour each (System, a kit colour or Custom), opaque,
  semi-transparent or transparent background, follows the phone's light or dark mode.
- **Privacy**: the app only talks to Adafruit IO, with your username and key.
- **Licence**: MIT.
