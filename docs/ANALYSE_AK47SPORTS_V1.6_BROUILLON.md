# mhanusfls — brouillon d'analyse AK47Sports V1.6

> **Statut : brouillon de travail — 16 décembre 2026**
>
> Ce document sépare les éléments vérifiés des hypothèses et des tâches non terminées. Il ne prétend pas être le code source original d'AK47Sports.

## Objectif

Reconstruire progressivement **mhanusfls** à partir de l'analyse de l'APK fournie **AK47Sports V1.6**, en travaillant avec GitHub et GitHub Actions (sans Android Studio ni Cloudflare).

Préserver autant que possible les fonctions légitimement réutilisables : navigation, écrans, catalogue, matchs, chaînes, lecteur, paramètres et expérience utilisateur. Les flux et services utilisés devront être autorisés.

## État réel du dépôt

- Dépôt : https://github.com/juubiaede-byte/mhanusfls
- Cette branche de brouillon : `draft/analyse-ak47sports-v1.6`
- Le dépôt contenait déjà un squelette Android/Gradle, une interface WebView de démonstration et un workflow GitHub Actions.
- Une fonction d'ouverture d'une URL saisie par l'utilisateur dans VLC avait été ajoutée.
- L'APK générée précédemment est un **prototype de démarrage**, pas une copie fonctionnelle d'AK47Sports.
- Aucun code Java/Kotlin original n'a encore été extrait et réintégré dans mhanusfls.

## APK source examinée

- Fichier : `AK47Sports_V1.6.apk`
- Emplacement de travail : bibliothèque ChatGPT, dossier `Projets/mhanusfls`
- Taille observée : **12 147 246 octets** (environ 12 Mo)
- Archive APK inspectée comme archive ZIP.

### Éléments vérifiés dans l'archive

- `classes.dex` présent, taille observée : **6 178 344 octets**.
- Bibliothèques natives présentes pour plusieurs architectures Android : arm64-v8a, armeabi-v7a, x86 et x86_64.
- Parmi les noms de bibliothèques observés : `libdav1dJNI.so`, `libffmpegJNI.so`, `libnative-lib.so`, `libtoolChecker.so`.
- Des ressources XML compilées sont présentes, dont `res/xw.xml`.

Ces éléments montrent que l'application embarque du code Android et des composants multimédias. Ils ne suffisent pas, à eux seuls, à reconstituer le fonctionnement complet du lecteur ou des sources de contenus.

## Chaînes et domaines repérés — non validés comme services actifs

Les chaînes suivantes ont été repérées dans les fichiers de l'APK :

- `https://khhjjshv.com/pro.m3u8`
- `https://zerohazaarop.store/`
- `https://t.me/ak47sportstvapk`

**Important :** l'adresse M3U8 repérée n'a pas été validée comme flux fonctionnel. Son échec lors d'un essai VLC ne permet pas de conclure sur la configuration complète de l'application. La présence d'une URL dans l'APK ne prouve ni qu'elle est utilisée actuellement, ni qu'elle est la source principale des contenus.

Dans les chaînes de ressources compilées, les noms suivants ont aussi été repérés :

- `api_url`
- `web_url`
- `telegram_url`
- `defaultsMap`
- `entry`
- `key`
- `value`

Cela suggère qu'une configuration par clés/valeurs pourrait exister. Le décodage de la structure et l'association exacte des valeurs restent à faire.

## Dépendances et mécanismes : niveau de preuve

- Des chaînes et classes liées à Firebase Remote Config ont été repérées dans le DEX. **Son initialisation et son utilisation effective ne sont pas confirmées.**
- Des chaînes liées à M3U/EXTM3U sont présentes. Elles ne prouvent pas qu'une playlist complète est embarquée.
- Des éléments associés à RootBeer apparaissent dans une bibliothèque native. Le mécanisme précis, son activation et son rôle dans l'application restent inconnus.
- Aucun mécanisme précis de détection de PCAPdroid n'a été confirmé.
- La source réelle du catalogue, des matchs et des chaînes n'a pas encore été identifiée.

## Outils de décompilation

Au dernier contrôle, `jadx`, `apktool`, `aapt` et `aapt2` n'étaient pas disponibles dans l'environnement de travail. La décompilation complète n'a donc **pas encore été réalisée**.

Étapes prévues :
1. Installer ou récupérer une version officielle de JADX et APKTool dans l'environnement de travail.
2. Extraire le manifeste, les ressources et les classes décompilées.
3. Examiner les activités, fragments, services, receivers, préférences et composants du lecteur.
4. Cartographier les appels réseau et les clés de configuration sans tenter de contourner les contrôles d'accès.
5. Documenter chaque constat avec le fichier et la classe d'origine.
6. Réimplémenter progressivement les fonctions autorisées dans le projet mhanusfls.
7. Compiler avec GitHub Actions et vérifier chaque étape.

## Registre de vérification

| Sujet | État |
|---|---|
| APK ZIP et taille | Vérifié |
| Présence de classes.dex | Vérifié |
| Présence de bibliothèques multimédias natives | Vérifié |
| Quelques domaines et chaînes URL | Repérés, usage actif non confirmé |
| Structure exacte de api_url/web_url | À décoder |
| Activités et navigation originales | À décompiler |
| Lecteur vidéo et son intégration | À analyser |
| Source des matchs, chaînes et catalogue | Non identifiée |
| Configuration distante active | Non confirmée |
| Détection PCAPdroid | Non confirmée |
| Réutilisation du code original dans mhanusfls | Pas encore effectuée |
| APK mhanusfls fidèle à l'original | Pas encore construite |

## Règles de travail

- Ne jamais présenter une hypothèse comme un fait vérifié.
- Ne pas écraser ni modifier l'APK originale.
- Conserver les résultats d'analyse et les modifications dans cette branche de brouillon avant intégration dans la branche principale.
- Ne pas publier de code décompilé complet ni de ressources propriétaires sans autorisation claire.
- Ne pas extraire, redistribuer ou contourner des protections pour accéder à des flux sportifs non autorisés.
- Préférer des API, flux et serveurs dont l'utilisation est autorisée.

## Journal des prochaines modifications

Ajouter ici, à chaque étape, la date, les fichiers examinés, les constats confirmés, les changements apportés au code et le résultat de compilation GitHub Actions.


## Mise à jour du code mhanusfls — 16 décembre 2026

### Code ajouté dans la branche de brouillon

Deux fichiers ont été mis à jour/ajoutés dans cette branche :

- `app/src/main/java/com/mhanusfls/app/ExternalPlayer.java`
  - Validation stricte des URL saisies : HTTP ou HTTPS uniquement.
  - Refus des URL vides, trop longues, contenant des caractères de contrôle ou des identifiants intégrés dans l'URL.
  - Tentative d'ouverture dans VLC (`org.videolan.vlc`).
  - Repli vers le sélecteur Android si VLC n'est pas installé.
  - Retour d'un état explicite (`OPENED_VLC`, `CHOOSER_SHOWN`, `INVALID_URL`, `NO_PLAYER`).
  - Cette classe ne recherche pas de flux et ne contourne aucun contrôle d'accès.

- `app/src/main/java/com/mhanusfls/app/MainActivity.java`
  - Délègue désormais l'ouverture du lecteur à `ExternalPlayer`.
  - Affiche les messages d'erreur utiles.
  - Retire le pont JavaScript et détruit la WebView à la fermeture de l'activité.

### Architecture cible à reconstruire après décompilation

Cette architecture est une proposition de reconstruction, pas une description confirmée des classes internes d'AK47Sports :

| Module mhanusfls | Responsabilité cible | État |
|---|---|---|
| `MainActivity` | Cycle de vie et navigation racine | Prototype existant |
| `ExternalPlayer` | Ouverture d'une URL autorisée dans un lecteur externe | Code ajouté, compilation à vérifier |
| `HomeRepository` | Chargement du catalogue depuis une source autorisée | À créer |
| `MatchRepository` | Données de matchs depuis une API autorisée | À créer |
| `ChannelRepository` | Liste des chaînes autorisées | À créer |
| `PlayerScreen` | Écran de lecture intégré, si la licence et les formats le permettent | À étudier |
| `AppSettings` | Préférences locales et paramètres | À créer |
| `NetworkStatus` | Gestion des erreurs réseau et états hors ligne | À créer |

### Contrôles techniques à effectuer ensuite

1. Lancer GitHub Actions sur cette branche et corriger toute erreur de compilation.
2. Vérifier le comportement avec VLC installé puis absent.
3. Tester les URL invalides et les schémas non HTTP(S).
4. Installer JADX/APKTool depuis leurs sources officielles et effectuer une décompilation locale de l'APK source.
5. Identifier les noms réels des packages, activités, services et composants du lecteur.
6. Comparer les résultats aux modules proposés ci-dessus et remplacer les hypothèses par des constats sourcés.

### Limites de cette mise à jour

Le lecteur ajouté est un lanceur externe pour une URL fournie par l'utilisateur. Ce n'est pas le lecteur intégré d'AK47Sports et il ne récupère pas automatiquement le catalogue, les chaînes ou les liens vidéo de l'application originale. Aucune source de diffusion n'a été déclarée fonctionnelle. Le code ajouté n'a pas encore été compilé ni testé sur appareil au moment de cette mise à jour.

### Journal

- 2026-12-16 : vérification de l'existence de cette branche et du document sur GitHub.
- 2026-12-16 : ajout de `ExternalPlayer.java`.
- 2026-12-16 : refactorisation de `MainActivity.java` pour utiliser le helper et nettoyer la WebView.
- 2026-12-16 : compilation de cette version et décompilation complète de l'APK originale encore à effectuer.


## Audit statique complémentaire — 16 décembre 2026

Le fichier original a été rematérialisé et relu localement avec un script Python standard-library ajouté au dépôt : `tools/apk_audit.py`.

- SHA-256 de l'APK : `155c60abca8963de55d1c39d875b0defb331b948bd8c55c1ee2b7b2a65d66643`.
- L'inventaire confirme un DEX de 6 178 344 octets, 20 bibliothèques natives et 1 168 entrées de ressources dans l'archive.
- Nouvel indice important : le DEX contient des références à AndroidX Media3 / ExoPlayer, y compris les modules HLS et DASH, des ressources `PlayerView`, ainsi que des noms de ressources pour un lecteur flottant.
- Le DEX contient également des classes/chaînes Firebase Remote Config et ses points de terminaison. Cela confirme la présence du SDK et de ses composants, mais pas encore l'initialisation ni les appels effectifs de l'application.
- Des références RootBeer et VLC sont présentes ; leur rôle exact reste non confirmé.

Le rapport détaillé est dans `reports/AK47SPORTS_V1.6_AUDIT_STATIQUE.md`. L'outil est dans `tools/apk_audit.py`.

**Conséquence pour la reconstruction :** le lecteur Media3/ExoPlayer est désormais une piste technique concrète à examiner avant de choisir une implémentation. Il ne faut pas remplacer arbitrairement ce lecteur par VLC externe : VLC reste uniquement une fonction prototype d'ouverture d'une URL fournie par l'utilisateur.

**Limite inchangée :** JADX n'a pas encore été exécuté avec succès dans cet environnement. Les classes Java/Kotlin de l'application et les appels exacts à Remote Config ne sont donc pas encore identifiés.


## Décodage des valeurs par défaut — 16 décembre 2026

Le fichier compilé res/xw.xml a maintenant été décodé (table de chaînes + événements XML binaires). La structure defaultsMap donne les associations exactes suivantes :

- api_url → https://zerohazaarop.store/
- telegram_url → https://t.me/ak47sportstvapk
- web_url → https://t.me/ak47sportstvapk

Cela confirme que le domaine est intégré comme valeur par défaut et que les deux clés de liens pointent vers le même lien Telegram dans cette ressource. Cela ne confirme pas que le domaine est appelé au lancement, ni qu'une configuration distante est effectivement récupérée. La présence des classes Firebase Remote Config dans le DEX reste un indice de dépendance, pas une preuve d'exécution.

Le test local sur l'APK originale a reproduit les trois couples clé/valeur. Le décodeur est limité à la table de chaînes et aux nœuds texte de cette ressource ; il ne remplace pas JADX/APKTool.

### Registre de vérification — mise à jour

| Sujet | État |
|---|---|
| Valeurs exactes du defaultsMap dans res/xw.xml | Vérifiées |
| api_url utilisé effectivement au démarrage | Non confirmé |
| Remplacement des valeurs par Firebase Remote Config | Non confirmé |
| Domaine actuel / disponibilité du serveur | Non testé |
| Source effective des flux | Non identifiée |

## Lecture du manifeste Android compilé — 16 décembre 2026

Le manifeste binaire Android a été décodé par lecture statique. Identité et composants déclarés :

- Package : app.aksports.live
- Version : 1.6 (versionCode 7)
- Application : app.aksports.live.app.ProApplication
- Écrans : SplashActivity, MainActivity, WebActivity, SupportActivity, TvActivity, LandscapeActivity et PlayerActivity, tous dans app.aksports.live.activities.
- Service de lecture flottante : app.aksports.live.services.FloatingPlayer.
- Service de notifications : app.aksports.live.firebase.PushService.
- PlayerActivity est déclarée avec supportsPictureInPicture=true.
- Firebase Remote Config est référencé dans les métadonnées ComponentDiscoveryService, via RemoteConfigRegistrar et FirebaseRemoteConfigKtxRegistrar.

Permissions / paramètres à noter :

- SYSTEM_ALERT_WINDOW (superposition), INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE, POST_NOTIFICATIONS, FOREGROUND_SERVICE_MEDIA_PLAYBACK et WAKE_LOCK.
- REQUEST_INSTALL_PACKAGES et QUERY_ALL_PACKAGES sont également déclarées.
- usesCleartextTraffic=true est déclaré sur application : le manifeste autorise donc le trafic HTTP non chiffré au niveau de la politique Android, mais cela ne prouve pas qu'un appel HTTP précis est effectué.

Interprétation prudente : le manifeste confirme les noms de composants, les capacités déclarées et l'enregistrement des composants Firebase. Il ne prouve pas que chaque écran/service est effectivement utilisé dans tous les parcours, ni que Remote Config effectue un fetch. La prochaine étape consiste à retrouver dans les classes DEX les références à ces noms et les appels d'initialisation.

## Registre de vérification — manifeste

| Sujet | État |
|---|---|
| Package et version APK | Vérifiés dans le manifeste |
| Noms des activités | Vérifiés dans le manifeste |
| Service FloatingPlayer | Déclaré dans le manifeste |
| PlayerActivity PiP | Déclaré dans le manifeste |
| Firebase Remote Config registrar | Déclaré dans les métadonnées |
| Permission overlay et HTTP cleartext | Déclarées, usage réel non déterminé |
| Logique interne des écrans/services | À décompiler |

## Inventaire des classes applicatives DEX — 16 décembre 2026

Lecture des tables DEX type_ids et class_defs : 5 537 définitions de classes au total, dont 15 avec des descripteurs appartenant au package app.aksports.live.

| Classe applicative | Méthodes déclarées visibles dans le DEX |
|---|---|
| CustomLayoutManager | <init>, Y |
| activities.LandscapeActivity | <init>, onCreate, onDestroy, onPause, onResume |
| activities.MainActivity | <init>, w, A, B, C, D, E, onCreate, onCreateOptionsMenu, x, y, z |
| activities.PlayerActivity | <init>, C, A, B, D, E, F, G, dispatchKeyEvent, onConfigurationChanged, onCreate, onDestroy, onNewIntent, onPause, onPictureInPictureModeChanged, onResume, onUserLeaveHint, w, x, y, z |
| activities.SplashActivity | <init>, A, onCreate, onResume, w, x, y, z |
| activities.SupportActivity | <init>, onCreate, onDestroy, onResume, w, x, y, z |
| activities.TvActivity | <init>, onCreate, w, x, y, z |
| activities.WebActivity | <init>, onCreate, onPause, onResume |
| app.ProApplication | <init>, onCreate |
| firebase.PushService | <init>, c, d |
| room.db.AppDatabase | <init>, r, q |
| room.db.AppDatabase_Impl | <init>, d, e, h, k, l, q |
| services.FloatingPlayer | <init>, a, onBind, onCreate, onDestroy, onStartCommand |
| view.HeightWrappingViewPager | <init>, onMeasure |
| app.IGlideModule | <init>, t |

Plusieurs méthodes internes ont des noms très courts (A/B/C, w/x/y/z, etc.), ce qui est compatible avec une obfuscation. Les méthodes de cycle de vie Android restent reconnaissables. Cette liste décrit les méthodes déclarées, pas leur comportement.

### Priorités de traçage

1. PlayerActivity : examiner les appels Media3/ExoPlayer, les intents et le cycle PiP.
2. FloatingPlayer : identifier comment le service est démarré et comment il reçoit le média.
3. MainActivity et SplashActivity : suivre l'initialisation, la navigation et la lecture des valeurs par défaut.
4. ProApplication : vérifier l'initialisation Firebase et les autres SDK.
5. AppDatabase : déterminer si des données de catalogue sont mises en cache localement.

Le détail des méthodes obfusquées devra être établi par lecture des instructions DEX ou une décompilation complète. Aucun comportement n'est déduit de leur seul nom.

## Traçage statique des méthodes DEX — lecteur, démarrage et lecteur flottant (16 décembre 2026)

Cette étape lit les tables de méthodes et les instructions Dalvik des corps de méthodes ciblés. Elle ne lance pas l'APK. Les appels aux classes obfusquées sont rapportés sous leur nom DEX exact ; leur fonction n'est pas devinée.

### PlayerActivity : lecteur intégré

Le corps de PlayerActivity.onCreate() lie un PlayerView Media3 à l'interface et installe les commandes d'interface. Il vérifie aussi la présence de la fonctionnalité Android PiP et appelle le gestionnaire interne de chargement d'intent.

La méthode PlayerActivity.A(String, String, String, String, Map) est le point de construction/configuration du lecteur :

- prépare une configuration de lecture et des préférences vidéo ;
- traite les en-têtes HTTP reçus sous forme de Map, avec une normalisation particulière de user-agent ;
- construit un DashMediaSource.Factory et crée une source DASH ;
- installe la source dans le moteur de lecture interne et attache le moteur à androidx.media3.ui.PlayerView ;
- configure notamment le maintien de l'écran allumé et des contrôles du lecteur ;
- contient une construction de configuration DRM avec UUID et une structure de paramètres ; les noms Widevine/ClearKey apparaissent dans la méthode de préparation des liens, mais les conditions d'activation et la licence effective restent à établir.

La méthode PlayerActivity.y(Intent) lit des données d'Intent et des préférences, puis appelle la méthode A(...) pour initialiser la lecture. Elle traite aussi des paramètres de lien, du titre, d'une liste de liens, de la position et d'indicateurs de lecture. Les chaînes observées incluent links_model, api_host, app.txt, drmlicense, drmscheme, widevine, clearkey, isEncoded, links et player_called.

Conclusion vérifiée : l'APK contient un lecteur Android Media3/ExoPlayer intégré, et pas seulement un renvoi vers un lecteur externe. Les instructions observées montrent aussi une prise en charge du chemin DASH et des paramètres d'en-têtes. La prise en charge effective de chaque protocole/DRM ne doit pas être déduite de la seule présence de chaînes.

### FloatingPlayer : lecteur flottant

FloatingPlayer.onStartCommand() démarre un service foreground avec une notification, récupère le WindowManager, gonfle une vue de lecteur flottant, construit des WindowManager.LayoutParams, ajoute la vue à la fenêtre et conserve les objets de lecteur dans une liste. FloatingPlayer.onDestroy() retire les vues de la fenêtre, libère le moteur de lecture interne et vide la liste.

Conclusion vérifiée : le composant est un lecteur flottant superposé à l'interface Android, distinct du PiP système déclaré pour PlayerActivity. Son usage dépend des permissions et conditions Android correspondantes.

### MainActivity : écran principal et navigation

MainActivity.onCreate() gonfle l'interface, configure une Toolbar, un DrawerLayout et une NavigationView, installe un écouteur de sélection d'onglets et des éléments de menu. Des fragments sont ensuite ajoutés/remplacés par les méthodes internes A/B/C/D.

Dans le même onCreate(), l'application lit une ressource brute via Resources.openRawResource(), assemble son contenu, le convertit en JSONObject et enregistre/consulte des préférences locales. La chaîne is_tv est utilisée pour distinguer le mode TV. Le contenu exact de la ressource brute n'est pas encore associé à une source de catalogue certaine.

Conclusion vérifiée : MainActivity gère une navigation à fragments et charge au moins une ressource JSON locale. L'origine distante des données de catalogue n'est pas encore déterminée.

### SplashActivity : configuration distante et démarrage

SplashActivity.x() vérifie l'état de connectivité, prépare une tâche asynchrone, lit un XML de valeurs par défaut et construit une Map/JSONObject. La méthode utilise ensuite un service de configuration obfusqué (types tc/* et sc/* dans le DEX), consulte un SharedPreferences et enchaîne plusieurs tâches asynchrones. Les chaînes FirebaseRemoteConfig, minimum_fetch_interval_in_seconds, api_host et https://error_pro.com sont présentes dans ce chemin.

SplashActivity.z(String) enregistre une chaîne sous une préférence locale puis relance le chemin x()/w().

Conclusion prudente : le code de démarrage contient un chemin de configuration asynchrone compatible avec l'utilisation de Firebase Remote Config et une valeur par défaut api_host. Les appels obfusqués n'ont pas encore été résolus jusqu'aux méthodes Firebase précises (fetch, activate ou getString). Il est donc prématuré d'affirmer quelle URL est réellement téléchargée ou utilisée.

### Conséquences concrètes pour mhanusfls

1. Pour reconstruire le lecteur, utiliser Media3 avec une architecture explicite : MediaItem, MediaSource DASH/HLS selon les flux autorisés, gestion des en-têtes, lifecycle, PiP et contrôles.
2. Construire le lecteur flottant comme une fonctionnalité optionnelle et transparente, avec permission overlay expliquée à l'utilisateur ; ne pas recopier automatiquement les permissions intrusives de l'APK.
3. Garder le catalogue et la configuration séparés : le menu/fragments appartient à l'interface ; la source de données doit être définie séparément et documentée.
4. Ne pas reprendre les domaines, clés DRM, licences ou liens de flux de l'APK comme sources de contenu. Utiliser uniquement des API et flux pour lesquels l'utilisateur détient les droits.
5. Conserver une configuration distante propre, documentée et sécurisée dans mhanusfls, sans copier le mécanisme opaque de l'application originale.

### Ce qui reste à confirmer

- Identifier le contenu de la ressource brute ouverte dans MainActivity et ses champs JSON.
- Résoudre les classes obfusquées tc/* et sc/* utilisées par SplashActivity pour confirmer les appels Firebase exacts.
- Identifier les paramètres d'Intent qui alimentent PlayerActivity, sans tester ni contourner de protections de flux.
- Faire compiler le projet mhanusfls après intégration des fonctions reconstruites ; aucune compilation n'est revendiquée dans ce rapport.

## Correction de l'identification JSON de MainActivity — 16 décembre 2026

Une analyse croisée du bytecode DEX de `MainActivity.onCreate()` et de la table de ressources `resources.arsc` a permis d'identifier les ressources candidates passées à `Resources.openRawResource()`.

| Nom de ressource | ID Android | Fichier APK | Identification |
|---|---:|---|---|
| `load` | `0x7f120003` | `res/f2.json` | Animation Lottie « Loading » |
| `live_anim` | `0x7f120002` | `res/tP.json` | Animation Lottie « Live Icon Lottie » |

Les champs statiques correspondants sont déclarés sous le type DEX obfusqué `Lo5/n;` avec les noms `load` et `live_anim`. Le code charge les deux identifiants, construit une collection, en sélectionne un, lit le JSON puis crée un `JSONObject`. La condition exacte de sélection reste à tracer.

**Correction de l'hypothèse précédente :** le JSON lu par cette partie de `MainActivity` correspond à une animation locale, pas au catalogue des chaînes ou des matchs. Le catalogue n'est donc toujours pas identifié. Cette correction est également reportée dans `reports/AK47SPORTS_V1.6_TRACE_METHODES.md`.

Aucune ressource de diffusion, licence DRM ou URL de flux n'a été extraite ou testée dans cette étape.


## Cartographie des fragments et du modèle des chaînes — 16 décembre 2026

Le traçage DEX du gestionnaire de menu `Lp5/d;` et des fragments associés a permis de confirmer :

- **Playlists/IPTV** ouvre le fragment `Lv5/r;` (`fragment_playlist`). Celui-ci lit une collection locale sauvegardée dans SharedPreferences sous la clé `list`; les éléments enregistrés sont séparés par le caractère `*`.
- **Network Stream** ouvre le fragment `Lv5/p;` (`fragment_ns`). Son interface comporte des champs URL, User-Agent, Referer, Origin, Cookie, un sélecteur DRM et un bouton de lecture.
- **Football Score** et **Cricket Score** sont aussi des entrées de menu.
- Un réglage du lecteur flottant est présent dans le menu.

Le fragment `Lv5/i;` gonfle le layout `fragment_channel` et traite un JSONArray. Les champs JSON observés sont `channel`, `visible`, `name`, `logo`, `links`, `is_playlist` et `link_names`. Ses arguments de fragment incluent les clés `api` et `type`.

Le DEX contient également un avertissement de copyright déclarant que l'application ne diffuse pas elle-même les chaînes et que les liens sont disponibles sur des sites tiers. Cette déclaration est rapportée comme texte présent dans l'application, sans validation indépendante de la légalité des sources.

**Ce qui est établi :** menu, fragments associés, stockage local des playlists et structure JSON attendue pour les objets chaîne.

**Ce qui reste à identifier :** l'API ou le mécanisme qui fournit le JSONArray, la provenance des valeurs `api` et `type`, et la façon dont le catalogue est actualisé. Les URL et licences de flux ne sont ni testées ni réutilisées.


## Parcours des playlists et réponses du fragment chaînes — 16 décembre 2026

Le traçage DEX complémentaire a confirmé trois parcours de données :

1. **Import local M3U/M3U8 :** le sélecteur de fichier `Lv5/q;` vérifie le nom et le type MIME, lit le fichier choisi via `ContentResolver` et transmet son contenu au fragment `Lv5/r;`. Les extensions reconnues comprennent `.m3u` et `.m3u8`.
2. **Ajout par API de playlist :** le gestionnaire `Lq5/o;` construit une requête de type Xtream Codes avec le chemin standard `/get.php` et le paramètre `type=m3u`, puis transmet les arguments `api` et `type` au fragment `Lv5/i;`. Un autre parcours `Lb6/c;` construit également un argument `api` à partir de la préférence `api_host`.
3. **Traitement des réponses :** le callback `Lod/a;.b(String, boolean)` distingue le type `m3u`. Selon le type, il appelle `Lv5/i;.W(String)` ou convertit le texte reçu en `JSONArray` puis appelle `Lv5/i;.S(JSONArray)`.

Cela confirme des mécanismes d'import et de parsing, pas l'accès à un serveur particulier. L'API catalogue globale, la destination effective de `api_host`, la disponibilité des serveurs et les droits des contenus restent non vérifiés. Aucun lien de flux ni identifiant n'a été testé ou réutilisé.
