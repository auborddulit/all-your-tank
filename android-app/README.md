# Appli Android

Une petite appli Android pour suivre et régler les 3 cuves depuis le téléphone,
avec un widget pour l'écran d'accueil. Elle passe toute seule en mode clair
(fond blanc) ou sombre (fond noir) selon le réglage du téléphone.

**L'accueil** : les 3 cuves en cartes, celles qui demandent l'attention (trop chaude,
trop froide, sonde muette) en tête. Chaque carte montre le cadran, l'état (« ✓ Dans la
cible », « ▲ Trop chaud »…), la consigne et la courbe des dernières 24 h. Tirez l'écran
vers le bas pour tout relire. En attendant la lecture, l'appli montre les dernières
valeurs et courbes gardées sur le téléphone.

Les cadrans ont tous **la même échelle** (−5 à 35 °C par défaut, réglable) : on voit
d'un coup d'œil quelle cuve est froide ou chaude. L'arc de couleur est la tolérance,
l'aiguille la température. Pas d'aiguille s'il n'y a pas eu de mesure depuis plus de
10 minutes.

**Le détail d'une cuve** (touchez une carte) : un grand cadran, la courbe sur 6 h, 24 h,
7 jours ou 30 jours avec la bande de tolérance et les changements de consigne, la
tendance sur 3 h, et la carte **Consigne**. **Modifier** ouvre une feuille : règle
graduée pour la cible (pas de 0,5 °C), boutons de tolérance, interrupteur **Surveiller
cette cuve** (à décocher pour une cuve vide), **préréglages** (« Ale :
19 °C ±1 »…) et **Envoyer au boîtier**. Rien ne part tant qu'on n'a pas touché ce
bouton ; le boîtier reçoit la consigne quelques secondes plus tard.

**Les réglages** (roue dentée en haut de l'accueil) : compte Adafruit IO, noms des cuves,
échelle des cadrans, préréglages, et l'apparence :

- **Thème** : comme le téléphone, ou forcé en clair ou en sombre.
- **Couleur d'accent** (tolérance, boutons) : **Neutre** par défaut (noir en clair, blanc
  en sombre), une couleur fixe (Ambre, Houblon, Blonde, Cuivre, Prune, Menthe) ou la
  **couleur du téléphone**, tirée du fond d'écran (Android 12 et plus). Le rouge (trop
  chaud) et le bleu (trop froid) ne changent jamais.
- **Fond des nouveaux widgets** : opaque, semi-transparent ou transparent.

**Le widget** : les 3 cuves côte à côte, dans l'ordre 1, 2, 3, chacune avec son cadran.
Sa disposition suit la place qu'on lui donne (appui long, puis tirer les poignées) :

| Place | Contenu |
|---|---|
| Petit (2 × 2) | petit cadran, dessous la température et le nom |
| Très bas (4 × 1) | petit cadran, à côté le nom et la température |
| Large et peu haut | grand cadran avec la température au centre, le nom dessous |
| Moyen (4 × 2 et plus) | le nom, le cadran avec la température, puis « 19 ±1 » ou « ▲ CHAUD +1,4 » |

Une cuve en alerte se repère à son aiguille et à ses chiffres rouges (bleus si trop
froide). Le widget suit le mode clair ou sombre du téléphone ; sans fond, il est blanc,
pour se lire sur le fond d'écran. Il se met à jour environ toutes les 15 minutes (le
minimum qu'Android autorise) et à chaque ouverture de l'appli. Touchez une cuve pour
ouvrir son détail. Quand on pose un widget, un écran s'ouvre pour choisir son fond et sa
couleur, avec un aperçu ; on y revient par appui long sur le widget, puis le crayon.

**Les notifications** : à chaque relevé (environ toutes les 15 minutes), l'appli vérifie
les cuves et prévient avec une notification, qui suit les réglages du téléphone (son,
vibration, pop-up) :

| Notification | Quand |
|---|---|
| « CUVE 2 trop chaude : 21,3 °C » (ou trop froide) | La température sort de cible ± tolérance |
| « CUVE 3 : la sonde ne mesure plus » | Une seule cuve n'a plus de mesure depuis plus de 10 min |
| « Le boîtier n'envoie plus rien » | Aucune cuve n'a de mesure depuis plus de 10 min (courant, WiFi) |

Tant que le problème dure, un rappel arrive toutes les heures. Quand tout redevient
normal, la notification s'efface d'elle-même. Touchez-la pour ouvrir l'appli sur la cuve
concernée. Pour une cuve vide, décochez **Surveiller cette cuve** dans la feuille de
consigne, puis **Envoyer au boîtier** : la tolérance est grande ouverte (±99), plus
aucune alerte de température (téléphone, écran du boîtier, e-mails), et plus de
notification si sa sonde est débranchée (le boîtier, lui, signale encore « SONDE » dans
son e-mail). Pour reprendre la surveillance, recochez la case ou choisissez un
préréglage, puis envoyez. Au premier lancement, Android (13 et plus) demande l'autorisation
d'afficher des notifications : répondez **Autoriser**. Le son et le pop-up se règlent
dans les paramètres du téléphone : Applications → All your tank → Notifications →
« Alertes des cuves ».

## Installer l'appli

L'appli n'est pas sur le Play Store : GitHub la fabrique automatiquement à chaque
modification de ce dossier.

1. Sur le téléphone, ouvrez la page **Releases** du dépôt GitHub (colonne de droite de la
   page d'accueil du dépôt, ou adresse `…/all-your-tank/releases/latest`). Le dépôt étant
   privé, il faut être connecté à votre compte GitHub.
2. Touchez **all-your-tank.apk** pour le télécharger.
3. Ouvrez le fichier téléchargé. Android demande d'autoriser l'installation
   d'applications depuis votre navigateur (« sources inconnues ») : acceptez, puis
   **Installer**.
4. Pour une nouvelle version, refaites la même chose : elle s'installe par-dessus
   l'ancienne, sans perdre vos réglages.

## Régler l'appli

1. Ouvrez l'appli **All your tank**, puis **Réglages** (roue dentée en haut).
2. Entrez votre **nom d'utilisateur** et votre **clé** Adafruit IO (sur io.adafruit.com,
   icône de clé jaune).
3. Donnez un nom à chaque cuve, par exemple le nom de la bière.
4. Réglez l'**échelle des cadrans** : la température du début et de la fin des cadrans
   (par défaut -5 à 35 °C, au moins 5 °C d'écart). L'appli et le widget utilisent
   tous la même échelle.
5. Modifiez la liste des **préréglages** si besoin : nom, cible en °C, tolérance en ± °C.
6. Touchez **Enregistrer et tester**.

La clé est gardée dans la mémoire privée de l'appli, inaccessible aux autres applis.
Si vous perdez le téléphone, régénérez la clé sur io.adafruit.com (**Regenerate Key**),
puis mettez la nouvelle dans le boîtier (`secrets.h`).

## Ajouter le widget

1. Appui long sur un espace vide de l'écran d'accueil.
2. **Widgets**, puis **All your tank**.
3. Faites glisser le widget sur l'écran, et agrandissez-le si besoin.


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
| `MainActivity.kt` | L'activité de l'appli : accueil, détail ou réglages selon l'écran courant |
| `CuvesViewModel.kt` | L'état de chaque écran, la lecture et l'envoi de la consigne |
| `Depot.kt` | La seule porte vers les données : Adafruit IO, caches, préférences |
| `AdafruitIO.kt` | Lecture et envoi vers Adafruit IO, mémoire des dernières valeurs |
| `Historique.kt`, `CacheHistorique.kt` | Courbes (périodes, lecture du JSON) et leur cache |
| `Cuve.kt` | État d'une cuve (trop chaud, trop froid…) et mise en forme des nombres |
| `Calculs.kt` | Petits calculs testés : graduations, tendance, angle du cadran, tailles du widget |
| `TextesCuves.kt` | Les textes affichés (états, consignes, axes des courbes) |
| `Cadran.kt` | Dessin du cadran, partagé par l'appli et le widget |
| `Formulaire.kt` | Le formulaire des réglages |
| `Reglages.kt`, `Prereglages.kt`, `Apparence.kt` | Préférences : compte, noms, échelle, préréglages, thème, couleur, fonds |
| `ui/` | Les écrans Compose (`AccueilEcran`, `DetailEcran`, `ConsigneFeuille`, `ReglagesEcran`), leurs morceaux (`Cadran`, `CourbeCuve`, `RegleGraduee`) et le thème (`Theme.kt`) |
| `widget/` | Le widget Glance (`CuvesWidget`), ses images de cadran, sa mise à jour et son écran de réglage |
| `TankWidgetProvider.kt`, `ReglageWidgetActivity.kt` | Récepteur du widget et écran d'ajout (noms gardés pour les widgets déjà posés) |
| `Rafraichissement.kt` | Lecture régulière en tâche de fond (WorkManager) |
| `Alertes.kt` | Notifications : hors tolérance, sonde en erreur, boîtier silencieux |
| `src/test/` | Tests sur l'ordinateur (`./gradlew testReleaseUnitTest`) |

Fabrication : `.github/workflows/appli-android.yml` (tests, puis appli). Elle se lance
à chaque fusion dans `main` (avec une Release) et à chaque demande de fusion qui touche
l'appli : l'APK de la demande est alors dans l'onglet **Actions**, rubrique
**Artifacts**, pour l'essayer avant de fusionner. Il porte la même signature que la
vraie appli et s'installe donc par-dessus, en gardant les réglages.

Outils : Android Gradle Plugin 8.13, Kotlin 2.3 (avec le plugin Compose), compilé avec
Android 36, Gradle 8.14.3 fixé par le wrapper (`./gradlew`, rien à installer). La version
publiée est réduite par **R8** (code inutilisé retiré, noms raccourcis) ; la table des
noms (`mapping.txt`) est gardée avec chaque fabrication pour relire une trace de
plantage. Pour fabriquer à la main : `./gradlew assembleRelease` dans `android-app/`,
ou ouvrez ce dossier avec Android Studio.

**Clé de signature.** Elle n'est pas dans le code : elle est gardée dans les secrets
GitHub du dépôt (**Settings > Secrets and variables > Actions**) :

| Secret | Contenu |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | le fichier de clé (PKCS12, alias `appli`), encodé en base64 |
| `ANDROID_KEYSTORE_PASSWORD` | son mot de passe (le même pour la clé) |

Pour votre propre copie du projet, créez votre clé puis ces deux secrets :

```
keytool -genkeypair -keystore appli.p12 -storetype PKCS12 -alias appli \
        -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 appli.p12    # à coller dans ANDROID_KEYSTORE_BASE64
```

Sans ces secrets, l'appli est signée avec la clé de test d'Android : elle s'installe,
mais pas par-dessus une version signée avec une autre clé.
