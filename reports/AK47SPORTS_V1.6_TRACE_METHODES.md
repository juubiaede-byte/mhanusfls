# Traçage statique DEX — AK47Sports V1.6

Date : 16 décembre 2026  
APK analysée : AK47Sports_V1.6.apk  
SHA-256 : 155c60abca8963de55d1c39d875b0defb331b948bd8c55c1ee2b7b2a65d66643

## Méthode

Lecture des tables DEX et des instructions des corps de méthodes des classes applicatives ciblées. Analyse hors ligne, sans exécution de l'APK et sans requête réseau. Les classes obfusquées restent identifiées par leurs descripteurs DEX.

## 1. PlayerActivity — lecteur intégré

### Points d'entrée observés

- onCreate() instancie/lie la vue androidx.media3.ui.PlayerView et configure les contrôles.
- onCreate() vérifie la fonctionnalité système android.software.picture_in_picture.
- y(Intent) lit des données de l'intent et des préférences, puis appelle A(...).
- A(String, String, String, String, Map) configure le moteur et la source média.

### Appels et comportements vérifiés dans A(...)

- Construction de androidx.media3.exoplayer.dash.DashMediaSource$Factory.
- Création d'une source DASH via DashMediaSource.Factory.e(...).
- Attachement de la source au moteur de lecture interne.
- Attachement du moteur à PlayerView via PlayerView.setPlayer(...).
- Traitement d'une Map d'en-têtes, avec traitement explicite de la clé user-agent.
- Préférences de lecture, maintien de l'écran allumé et commandes du lecteur.
- Construction d'une configuration DRM à partir d'un UUID et de paramètres dédiés.

La méthode y(Intent) contient les chaînes de paramètres : links_model, api_host, app.txt, drmlicense, drmscheme, widevine, clearkey, title, isEncoded, links, position et player_called.

**Conclusion :** il s'agit bien d'un lecteur intégré Media3/ExoPlayer, avec un chemin DASH et un mécanisme de paramètres d'en-têtes. La présence de chaînes Widevine/ClearKey et d'une configuration DRM ne prouve pas que toutes les variantes sont actives ni qu'une licence particulière est accessible.

## 2. FloatingPlayer — lecteur flottant

onStartCommand() :
- démarre le service foreground avec une notification ;
- obtient le WindowManager ;
- gonfle une vue dédiée ;
- crée des WindowManager.LayoutParams ;
- ajoute la vue à la fenêtre Android ;
- conserve les composants du lecteur dans une liste.

onDestroy() :
- retire les vues de la fenêtre ;
- libère le moteur de lecture ;
- vide la liste des composants.

**Conclusion :** FloatingPlayer est un lecteur flottant basé sur une fenêtre superposée. Il est distinct du mode PiP système déclaré pour PlayerActivity.

## 3. MainActivity — navigation et données locales

onCreate() :
- gonfle l'interface ;
- configure Toolbar, DrawerLayout et NavigationView ;
- installe les écouteurs de navigation ;
- utilise des transactions de fragments ;
- ouvre une ressource brute avec Resources.openRawResource(), lit son contenu, puis construit un JSONObject ;
- utilise SharedPreferences ;
- tient compte de la clé is_tv pour le mode TV.

### Identification de la ressource JSON

Le croisement du bytecode DEX avec la table `resources.arsc` identifie deux ressources candidates référencées par les champs statiques obfusqués `Lo5/n;.load` et `Lo5/n;.live_anim` :

| Nom | ID Android | Fichier APK | Contenu identifié |
|---|---:|---|---|
| `load` | `0x7f120003` | `res/f2.json` | Animation Lottie « Loading » |
| `live_anim` | `0x7f120002` | `res/tP.json` | Animation Lottie « Live Icon Lottie » |

Le code charge les deux identifiants, construit une collection et en sélectionne un avant l'appel à `openRawResource()`. La condition exacte de sélection reste à tracer.

**Correction importante :** le JSON lu dans cette partie de `MainActivity` correspond à une animation locale, pas au catalogue des chaînes ou des matchs. Le catalogue n'est donc toujours pas identifié.

**Conclusion :** l'écran principal utilise une navigation à fragments et charge conditionnellement l'une de deux animations Lottie locales. La provenance des données du catalogue reste à identifier.

## 4. SplashActivity — configuration distante

La méthode x() :
- vérifie la connectivité ;
- prépare des tâches asynchrones ;
- lit un XML de valeurs par défaut et construit une Map/JSONObject ;
- appelle des classes de configuration obfusquées (tc/* et sc/*) ;
- consulte des SharedPreferences ;
- contient les chaînes FirebaseRemoteConfig, minimum_fetch_interval_in_seconds, api_host et https://error_pro.com.

La méthode z(String) écrit une valeur en SharedPreferences puis relance le chemin de démarrage.

**Conclusion prudente :** le code de démarrage contient un chemin de configuration asynchrone compatible avec Firebase Remote Config. Les appels exacts fetch/activate/getString ne sont pas encore attribués aux méthodes obfusquées. L'URL réellement récupérée et utilisée n'est donc pas confirmée.

## 5. Architecture recommandée pour mhanusfls

- Lecteur : AndroidX Media3, avec source DASH/HLS pour les contenus autorisés, en-têtes explicitement documentés, lifecycle et PiP.
- Lecteur flottant : optionnel, avec permission overlay demandée de façon transparente et uniquement si nécessaire.
- Catalogue : couche de données indépendante de l'interface et de la configuration.
- Configuration : service distant propre, documenté et sécurisé, sans réutiliser aveuglément les domaines ou paramètres opaques de l'APK.
- DRM et sources : ne pas réutiliser des licences, clés, liens ou flux extraits de l'application. Intégrer uniquement des flux et API dont les droits d'accès sont détenus.

## 6. Étapes encore ouvertes

1. Décoder le contenu de la ressource brute lue par MainActivity.
2. Résoudre les appels obfusqués tc/* et sc/* pour confirmer les opérations Remote Config.
3. Cartographier les extras d'Intent entre l'écran de catalogue et PlayerActivity.
4. Implémenter ces fonctionnalités autorisées dans mhanusfls et lancer une compilation GitHub Actions.

Aucune compilation du projet n'est revendiquée dans ce rapport.


## Cartographie complémentaire des fragments — 16 décembre 2026

Le traçage des écouteurs de menu et des fragments obfusqués permet de préciser la structure fonctionnelle de l'écran principal.

### Menu et fragments associés

- Le gestionnaire de menu `Lp5/d;` associe l'entrée **Playlists/IPTV** au fragment `Lv5/r;`.
- La même classe associe **Network Stream** au fragment `Lv5/p;`.
- Les entrées **Football Score** et **Cricket Score** sont également présentes dans le menu.
- Le gestionnaire `Lp5/d;` configure aussi un panneau de préférences du lecteur flottant.
- Un texte d'avertissement de copyright dans le DEX indique que l'application ne diffuse pas elle-même les chaînes et que les liens de diffusion proviennent de sites tiers. Ce texte est une déclaration de l'application, pas une vérification indépendante des droits de chaque source.

### Fragment des chaînes

Le fragment obfusqué `Lv5/i;` gonfle la ressource de layout `fragment_channel` et utilise un RecyclerView. Sa méthode `S(JSONArray)` lit les clés JSON suivantes :

| Clé JSON | Traitement observé |
|---|---|
| `channel` | chaîne obligatoire |
| `visible` | booléen facultatif |
| `name` | nom |
| `logo` | logo |
| `links` | liens |
| `is_playlist` | booléen facultatif |
| `link_names` | tableau facultatif |

La méthode `v(Bundle)` lit aussi les arguments `api` et `type` du fragment. Cela indique que le fragment reçoit au moins ces deux paramètres, mais ne révèle pas à lui seul quel serveur les fournit ni comment la réponse est obtenue.

### Playlists et saisie manuelle

- Le fragment `Lv5/r;` utilise le layout `fragment_playlist` et charge une collection sauvegardée dans les préférences partagées, sous la clé `list`. Les entrées sont découpées avec le séparateur `*`.
- Le fragment `Lv5/p;` utilise le layout `fragment_ns`. Les vues liées à ce layout comprennent des champs URL, User-Agent, Referer, Origin, Cookie, un sélecteur DRM et un bouton de lecture. Ce constat décrit l'interface présente dans l'APK ; il ne constitue pas une instruction de contournement de contrôle d'accès.

### Conclusion et limites

La structure du menu, les types de fragments et le schéma JSON attendu pour les objets chaîne sont désormais mieux identifiés. **La source réelle du catalogue, l'API qui fournit le JSONArray et la façon dont les arguments `api`/`type` sont construits restent à établir.** Aucune URL de flux ni licence n'a été testée ou réutilisée.


## Flux de données des playlists et du fragment chaînes — 16 décembre 2026

Un traçage supplémentaire des callbacks et des actions d'import précise plusieurs chemins d'entrée des données.

### Import de playlists locales

Le callback de sélection de fichier `Lv5/q;` :
- lit le type MIME et le nom du fichier sélectionné ;
- reconnaît les extensions `.m3u` et `.m3u8`, ainsi que les types MIME M3U usuels ;
- lit le fichier local via ContentResolver/InputStream ;
- transmet le texte au fragment de playlists `Lv5/r;` pour traitement.

Le fragment de playlists sauvegarde également les entrées dans les préférences locales. Cela confirme un parcours d'import de playlists locales, distinct du catalogue distant.

### Parcours de playlist avec identifiants

Le gestionnaire `Lq5/o;` construit une requête de type Xtream Codes à partir d'un hôte et de champs d'identification fournis par l'utilisateur, avec le chemin standard `/get.php` et le paramètre `type=m3u`. Il crée ensuite le fragment `Lv5/i;` et lui transmet les arguments `api` et `type`.

Un autre parcours, dans `Lb6/c;`, lit la préférence `api_host` (avec une valeur par défaut codée en dur dans le DEX), construit une valeur `api`, puis transmet aussi `api` et `type` au fragment `Lv5/i;`. La destination effective et la réponse serveur n'ont pas été testées.

### Traitement des réponses

Le callback `Lod/a;.b(String, boolean)` distingue le type `m3u`. Pour ce cas, il délègue à `Lv5/i;.W(String)`; sinon, il construit un JSONArray depuis le texte reçu et appelle `Lv5/i;.S(JSONArray)`, qui convertit les objets JSON en éléments de chaîne affichables.

### Conclusion

L'APK comprend au moins trois parcours distincts : import de fichiers M3U/M3U8 locaux, ajout de playlist via une API de type Xtream Codes, et alimentation du fragment de chaînes à partir d'un JSONArray. Cela clarifie le format et les chemins d'entrée, mais ne confirme ni l'API catalogue globale, ni la disponibilité des serveurs, ni les droits sur les contenus. Aucun endpoint réel ni identifiant n'a été utilisé ou testé.
