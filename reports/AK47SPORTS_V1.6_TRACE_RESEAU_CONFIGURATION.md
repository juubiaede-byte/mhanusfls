# Trace réseau et configuration — AK47Sports V1.6

## État
Analyse statique de l'APK original, SHA-256 `155c60abca8963de55d1c39d875b0defb331b948bd8c55c1ee2b7b2a65d66643`. Le workflow JADX a produit 5 400 fichiers avec 19 erreurs ; certaines méthodes restent donc incomplètes.

## Éléments confirmés dans le code décompilé

### Chargement de la configuration
- `SplashActivity.w(String)` vérifie d'abord l'état de connectivité avec `y()`.
- Si le réseau est disponible, il appelle `l5.a.m(this, str.concat("app.txt"), null, callback, !this.f1372c0)`.
- `SplashActivity.z(String)` écrit `https://error_pro.com` dans la préférence `api_host` lors d'un échec, puis relance la méthode de configuration au premier échec ; après d'autres tentatives, elle affiche un panneau d'erreur.
- `PlayerActivity` relit également `api_host` et demande `api_host + "app.txt"` lors de son initialisation.
- `MainActivity` lit des champs de configuration de l'objet de l'application pour afficher/masquer les entrées Football et Cricket selon que les URL correspondantes commencent par `http`.
- `WebActivity` reçoit une URL par Intent et la charge dans une WebView.

### Transport réseau
- La méthode `l5.a.m(...)` délègue à `l5.a.K(...)`.
- Dans `K`, le client construit une requête HTTP GET (ou POST selon le paramètre), affecte l'URL, puis l'exécute de façon asynchrone avec un callback.
- Les classes réseau décompilées utilisent un client de type OkHttp (packages obfusqués `kf`, `fd`).
- Le corps de réponse et son parsing sont traités dans des callbacks qui ne sont pas encore suffisamment reconstruits pour affirmer le schéma JSON exact de `app.txt`.

## Ce qui reste inconnu
- La valeur initiale exacte de l'hôte `str` dans le flux de démarrage.
- Le contenu réel et le schéma du fichier `app.txt`.
- La relation exacte entre la ressource XML `api_url` et la préférence `api_host`.
- La valeur distante exacte des URL de playlists et les éventuelles sources actives au moment de l'exécution.
- Le rôle précis de Firebase Remote Config : des classes et chaînes existent, mais l'utilisation effective n'est pas démontrée par les méthodes lisibles.

## Conséquence pour la réintégration
Ne pas remplacer le mécanisme original par une URL supposée. La prochaine étape sûre est de suivre les callbacks de `SplashActivity` et les classes de configuration obfusquées, puis de reconstruire les écrans originaux autour d'un adaptateur réseau transparent. Les diagnostics du prototype mhanusfls ne capturent que le trafic WebView ; ils ne journalisent pas encore le trafic HTTP du client réseau natif ni les requêtes Media3.

## Build du prototype
Le workflow GitHub Actions `49929585729` a terminé avec succès et a produit l'artefact `mhanusfls-debug-apk`. Ce build est un prototype WebView de test, pas une reconstruction de l'APK AK47Sports V1.6. Il ne doit pas être présenté comme une version finale qui conserve toutes les fonctions de l'original.

## Précision supplémentaire issue du callback de démarrage

Le callback de SplashActivity.w(...) est visible dans la classe décompilée androidx.fragment.app.d, branche interne 16 :
- En cas de succès, il traite la réponse comme un tableau JSON et lit le premier objet (new JSONArray(response).getJSONObject(0)).
- Cet objet est transmis à c6.c.p(...), qui le convertit en objet de configuration utilisé par l'application.
- Le champ app_versions est lu séparément, avec la valeur par défaut "3".
- En cas de JSON invalide ou de tableau vide, l'application déclenche le chemin d'échec z(str).
- En cas d'échec réseau, une réponse spéciale encodée est comparée à cHJvX2lzX3Bybw== ; si elle correspond, l'application affiche un état spécifique, sinon elle relance le chemin d'échec.

Cela confirme que app.txt contient vraisemblablement un tableau JSON dont le premier élément porte la configuration. Le nom des clés internes n'est pas encore entièrement établi : il faut encore examiner la méthode c6.c.p(...) et le modèle w5.a. Ne pas publier d'exemple de configuration avec des clés inventées.

## Clés JSON effectivement lues par le parseur de configuration

L'examen de c6.c.p(Context, ProApplication, JSONObject) permet maintenant d'établir les clés suivantes (ce sont les noms exacts présents dans le code) :
- Obligatoires : app_version, download_url, telegram_url, web_url, message, message_url, banner_ad, banner_ad_action, external_ad_enbled, external_ad_url, external_ad_repeat_after.
- Facultatives avec valeur par défaut : update_change_log, notice, email, start_ad, start_ad_action, foot_live_url, cric_live_url, tv_external_ad_enbled, external_ad_url2, supportAd, supportOpenTutorial, supportWaitSeconds, supportReopenHours.
- Le parseur convertit app_version et external_ad_repeat_after en entiers ; supportWaitSeconds et supportReopenHours sont aussi convertis en entiers.
- Les URL de football et cricket alimentent les champs de configuration que MainActivity utilise pour masquer/afficher les entrées correspondantes.
- Les paramètres external_ad_* sont conservés dans SharedPreferences et pilotent des fonctions de publicité externe.

Attention : le code contient le nom de clé orthographié external_ad_enbled (sans le deuxième « a »). Il faut conserver cette orthographe si l'on documente le format historique. Cette liste décrit les champs consommés par le parseur ; elle ne révèle pas la valeur actuelle du fichier distant app.txt.


## Nouvelle trace : chargement du catalogue et des playlists

Les classes `v5.i`, `q5.s`, `b6.c` et le callback `od.a` permettent de reconstituer le chemin de chargement des listes :

- L'écran de chaînes reçoit une adresse et un type via les arguments du fragment (`api` et `type`).
- Le fragment `v5.i` lance une requête asynchrone sur l'adresse reçue. Pour un type `m3u`, le corps de réponse est transmis au parseur `c6.c.q(String)`.
- `c6.c.q` essaie d'abord de traiter la réponse comme un tableau JSON. Si ce n'est pas du JSON valide, il passe à une lecture ligne par ligne du format M3U et regroupe les entrées par catégorie.
- Le parseur M3U reconnaît les métadonnées de chaîne (nom, groupe, logo) et certaines options de lecture. Les valeurs sensibles éventuelles présentes dans les playlists ne doivent pas être copiées dans les rapports ni dans les journaux de diagnostic.
- Après analyse, `v5.i.W(String)` transforme les éléments reconnus en objets de chaînes destinés à l'interface, puis met à jour la liste et les onglets de catégories.
- L'écran de gestion des playlists (`q5.s`) construit, lorsqu'un identifiant de compte de playlist est fourni, une adresse de type `get.php` avec des paramètres de compte et demande le chargement de cette liste. Les valeurs de compte ne sont pas reproduites ici.
- Le chemin des playlists personnalisées (`b6.c`) peut préfixer une adresse relative avec la préférence `api_host` lorsque le type de source est `custom`.

### Conclusion sur la provenance du catalogue

Le catalogue visible est alimenté par des réponses réseau de playlists ou par une réponse JSON, et non par le seul lecteur Media3. Le code statique identifie les mécanismes et les points d'entrée, mais ne permet pas de connaître les URL distantes réellement utilisées, leur contenu actuel, ni de prouver qu'une source donnée est active. Il faut donc éviter de figer une URL supposée dans la reconstruction.

### Conséquence pour les diagnostics

Le prototype actuel ne voit pas encore ces requêtes natives, car elles passent par le client réseau de l'application et non par la WebView. La prochaine intégration devra instrumenter les appels réseau autorisés au niveau du client applicatif, en ne conservant que l'hôte, la méthode, l'heure, le statut et le type de source. Ne pas enregistrer les paramètres de compte, cookies, jetons, en-têtes d'autorisation, URL complètes ou corps des playlists.


## Nouvelle trace : points de passage réseau natifs

L'examen complémentaire de `l5.a` confirme deux chemins distincts à prendre en compte pour une instrumentation complète :

1. **Requêtes applicatives** — `l5.a.K(...)` construit une requête GET ou POST, applique les en-têtes optionnels transmis par son appelant, puis l'exécute de façon asynchrone via le client réseau partagé obtenu par `l5.a.v()`. La méthode `l5.a.m(...)` passe par ce chemin après ses contrôles préalables.
2. **Chargement de ressources média** — `l5.a.j(...)` utilise une source de données distincte pour lire une ressource média et gère certaines redirections HTTP. Ce trafic ne doit pas être confondu avec les requêtes de configuration ou de catalogue.

Une autre méthode, `l5.a.t(JSONObject,...)`, lit les champs `channel` et `playlist` d'un objet JSON, puis délègue la récupération au chemin de requête applicatif. Cela confirme qu'une partie des informations utilisées au moment de la lecture est fournie par une réponse JSON et résolue par une requête séparée. Le rapport ne reproduit volontairement aucune adresse de flux ni valeur d'en-tête.

### Plan d'instrumentation proposé

- Ajouter une couche de diagnostic autour du point commun `l5.a.K(...)` pour les requêtes de configuration et de catalogue.
- Ajouter une catégorie distincte pour les requêtes de ressources média si elles doivent être comptabilisées, sans capturer leur contenu.
- Conserver uniquement : horodatage, hôte, méthode, catégorie fonctionnelle, statut HTTP et classe d'erreur.
- Exclure systématiquement : URL complète, chemins et paramètres, identifiants de playlist, cookies, jetons, en-têtes d'autorisation, corps de requête/réponse et données vidéo.
- Ne pas modifier le fonctionnement des requêtes ni leur politique de redirection dans le cadre de l'ajout des diagnostics.

La classe de client réseau est partagée par plusieurs chemins ; avant toute modification du code original, il faudra vérifier les constructeurs et les usages complets de `l5.a.v()` pour éviter de perturber les requêtes de lecture.


## Nouvelle trace : de la playlist à l'écran des chaînes

L'examen des fragments `v5.i`, `q5.s` et des callbacks associés précise le flux :

### 1. Ouverture d'une source
- Le fragment de chaînes `v5.i` reçoit deux arguments : `api` (adresse ou chemin de source) et `type` (type de source).
- Pour une source locale dont le chemin commence par `/storage`, le fragment démarre un traitement local dans un thread séparé.
- Pour une source distante, il sépare éventuellement l'adresse et les en-têtes encodés par un séparateur `|`, puis appelle le client HTTP applicatif `l5.a.m(...)`.
- Le code génère un identifiant de session interne pour le chargement, sans que cet identifiant soit une adresse de source.

### 2. Transformation de la réponse
- Le callback du fragment distingue une réponse de type JSON et le chemin de parsing M3U.
- Pour une réponse JSON, chaque élément peut contenir un champ `channel` qui est lui-même une chaîne JSON. Le code lit notamment `name`, `logo`, `links` et `link_names`, en ignorant les éléments dont `visible` vaut false.
- Pour une réponse M3U, `v5.i.W(String)` appelle `c6.c.q(String)`, puis convertit les entrées analysées en objets d'affichage. Les informations de nom, logo, métadonnées et liens sont transformées en objets internes destinés à la liste des chaînes.
- Les données obtenues sont conservées dans l'état de l'application pendant l'affichage et utilisées par l'adaptateur de liste.

### 3. Playlists enregistrées par l'utilisateur
- L'écran de gestion utilise une préférence partagée nommée `list` pour conserver un ensemble de playlists.
- Chaque entrée stockée représente un titre, une adresse de base et, le cas échéant, des champs de compte de playlist.
- À la sélection d'une playlist avec identifiants, l'application construit une requête de type `get.php` avec les paramètres nécessaires et passe le résultat au fragment de chaînes comme source M3U.
- Pour le type `custom`, le code ajoute le préfixe `api_host` à l'adresse relative enregistrée. Les valeurs réelles de ces entrées ne sont pas exposées dans ce rapport.

### 4. Résolution d'un lien au moment de la lecture
- Une entrée JSON de lecture peut fournir les champs `channel` et `playlist`.
- Le champ `playlist` peut contenir une adresse et des données d'en-tête séparées par un délimiteur ; le code reconstruit ces en-têtes, puis déclenche une requête via le client HTTP partagé.
- Le résultat est transmis au composant de lecture par un callback. En cas de données JSON manquantes ou invalides, le code utilise une valeur de repli d'erreur.
- Cela confirme que l'adresse présentée dans une playlist et la ressource finalement remise au lecteur peuvent être deux étapes différentes.

### 5. Architecture réseau à préserver
Le client HTTP partagé est construit dans `l5.a.v()`, puis utilisé par `l5.a.K(...)`. Il applique les en-têtes transmis, exécute la requête de façon asynchrone et remet le résultat au callback. Une reconstruction devra préserver ce contrat (GET/POST, en-têtes requis, callbacks, redirections) sans exposer les données de compte.

**Limite importante :** cette analyse décrit les mécanismes présents dans le code décompilé. Elle ne prouve pas quelles sources distantes sont actives aujourd'hui, ne donne pas de catalogue utilisable et ne constitue pas une autorisation d'accéder à des flux tiers.


## Nouvelle trace : persistance des playlists et interface

L'examen direct de `q5.s` confirme le stockage et l'ouverture des playlists enregistrées :

- Les playlists enregistrées sont conservées dans les préférences Android `DataPreferences`, sous la clé `list`, sous forme d'un ensemble de chaînes.
- Chaque entrée historique est sérialisée avec quatre champs séparés par `*` : titre, adresse de base, nom d'utilisateur et mot de passe. Ces données sont des secrets de compte : ne pas les écrire dans les journaux, rapports publics, captures ou diagnostics.
- Lorsqu'une entrée est sélectionnée, le code construit l'URL de type `get.php` si un identifiant de compte est présent, puis ouvre le fragment des chaînes avec le type `m3u`.
- L'édition d'une playlist remplace l'entrée correspondante dans l'ensemble enregistré. La liste affichée est également mise à jour dans l'état du fragment parent.
- Le fragment de chaînes permet l'actualisation manuelle, la recherche par nom de chaîne, le filtrage par catégories M3U et l'affichage d'un message lorsqu'aucune chaîne ne correspond.

## Sources locales et données de chaîne

- Le fragment de chaînes reconnaît les chemins commençant par `/storage` et les traite dans un thread distinct ; ce chemin doit être conservé dans une reconstruction si l'accès aux fichiers est autorisé par Android.
- Pour les sources distantes, une chaîne d'adresse peut inclure des en-têtes additionnels séparés par `|`. Le code transforme ces données en en-têtes HTTP avant l'appel réseau. Les valeurs d'en-tête ne sont jamais à journaliser.
- Le modèle d'affichage de chaîne conserve le nom, le logo, les liens et le type de source. Pour les réponses JSON, les éléments invisibles (`visible=false`) sont ignorés.
- Le parseur M3U construit des entrées de chaîne et des groupes. Le fragment transforme ensuite les entrées en éléments de liste et construit les onglets de catégories.

## Recommandation de reconstruction — ordre des modules

1. **Modèle Playlist + stockage** : lire/écrire une liste locale sans exposer les champs de compte ; prévoir une migration si le format historique est repris.
2. **Source loader** : gérer fichiers locaux autorisés et réponses réseau, avec erreurs explicites et annulation de requête.
3. **Parseur M3U/JSON** : tests sur exemples synthétiques, catégories, logos, métadonnées et éléments masqués.
4. **Interface catalogue** : liste, recherche, actualisation, catégories et états vide/chargement/erreur.
5. **Résolution de lecture** : traiter les liens et en-têtes en mémoire, sans les persister dans les logs.
6. **Adaptateur lecteur** : ne connecter le lecteur qu'après avoir validé le contrat des données et les formats autorisés.
7. **Diagnostics** : événements réseau minimisés (hôte, méthode, horodatage, statut, catégorie), sans URL complète ni données de compte.

Cette séquence permet de tester chaque couche indépendamment avant de toucher au lecteur. Le prototype WebView existant n'est pas la base de cette reconstruction native et ne remplace aucun de ces modules.


## Nouvelle trace : contrat de données transmis au lecteur

La classe Parcelable `w5.g` permet de confirmer le contrat entre la sélection d'une chaîne et `PlayerActivity`.

### Modèle de lien `w5.g`

Le modèle contient les champs suivants (noms JSON réellement lus par son parseur) :

- `name` : libellé du lien.
- `link` : valeur de lien transmise au lecteur.
- `api` : valeur facultative associée à la résolution du lien.
- `tokenApi` : valeur facultative associée à l'API de résolution.
- `audio` : paramètre audio, valeur par défaut historique `pronull`.
- `scheme` : entier, valeur par défaut 0.
- `secure_decoder` : booléen, valeur par défaut false.
- `visible` : propriété de filtrage du tableau, vraie par défaut ; les entrées explicitement invisibles sont ignorées.

Les valeurs de `link`, `api` et `tokenApi` peuvent contenir des adresses ou des informations d'accès : elles ne doivent pas être recopiées dans des journaux, des exemples publics ou des diagnostics.

### Passage à PlayerActivity

- L'activité reçoit normalement un extra Parcelable nommé `links_model`.
- Elle extrait le modèle, puis transmet ses champs au point d'initialisation du lecteur.
- Le chemin d'ouverture par URI externe est distinct : l'activité lit les données URI, déclenche aussi une récupération de configuration `app.txt`, puis traite certains paramètres de lecture.
- Le point d'initialisation du lecteur est une méthode volumineuse dont JADX n'a pas restitué le corps exécutable (868 instructions omises). Il serait donc imprudent de prétendre avoir reconstitué exactement toutes les branches de sélection de source, de DRM ou de décodeur.
- Le code lisible confirme néanmoins que l'activité s'appuie sur un `PlayerView` Media3 et qu'elle conserve le modèle de lien pour les changements de source.

### Transformation M3U

Le fragment `v5.i.W(String)` transforme les entrées analysées en objets de catalogue. Pour chaque entrée exploitable, il prépare un objet de chaîne et un tableau JSON de lien contenant notamment un libellé, un champ de chaîne, le lien et le schéma ; il transporte aussi les métadonnées d'API disponibles. Les groupes M3U deviennent des onglets de catégories. Cette transformation constitue un contrat de données utile pour écrire des tests de parseur indépendants.

### Tests de compatibilité à écrire avant l'intégration du lecteur

1. JSON valide avec un lien visible et les champs facultatifs absents.
2. JSON contenant plusieurs liens et une entrée `visible=false`.
3. Playlist M3U avec plusieurs groupes, logos et métadonnées.
4. Source locale lisible et source locale absente/refusée.
5. Réponse réseau vide, HTTP non réussi, JSON invalide et M3U mal formée.
6. Modèle de lecture incomplet : lien vide, schéma inconnu ou API absente.
7. Aller-retour Parcelable du modèle, sans fuite de ses champs sensibles dans les logs.

**Décision :** implémenter d'abord un modèle neutre de lien et un parseur de playlists avec jeux de données synthétiques. L'adaptateur vers le lecteur original devra rester en attente tant que le corps de la méthode d'initialisation (et ses dépendances exactes) n'est pas validé. Ne pas remplacer cette méthode par un appel Media3 simplifié qui pourrait casser les comportements historiques.


## Première implémentation isolée : parseur de playlists

Une première brique native indépendante du prototype WebView a été ajoutée sur la branche de travail :

- `PlaylistEntry.java` : modèle en mémoire contenant nom, catégorie, logo et URI.
- `PlaylistParser.java` : reconnaissance d'un sous-ensemble explicite de playlists M3U et JSON, avec validation des URI HTTP(S).
- `PlaylistParserTest.java` : tests unitaires couvrant métadonnées M3U, groupes, logos, exclusion des URI locales/non HTTP, chaînes JSON et entrées masquées.
- Dépendances de test JUnit 4 et JSON ajoutées au module Android.

### Limites volontaires de cette première version

Ce parseur est une base de compatibilité, pas encore un remplacement complet du parseur original :
- il ignore les directives de DRM et les métadonnées d'authentification ;
- il n'interprète pas les cookies, les jetons ni les en-têtes HTTP ;
- il accepte seulement les URI HTTP(S) dans cette première version ;
- il ne traite pas encore tous les formats imbriqués possibles du champ historique `links`.

Les données de test utilisent des domaines fictifs et ne contiennent aucun flux réel ni identifiant de compte.

### État de validation

Les fichiers sont enregistrés sur la branche `draft/analyse-ak47sports-v1.6`. Le lancement et le résultat du workflow de compilation/tests restent à confirmer ; aucun APK issu de cette nouvelle implémentation ne doit être considéré comme validé tant que GitHub Actions n'a pas terminé avec succès.


## Diagnostic réseau : repérage des serveurs Live TV (prototype)

Le journal local classe désormais les requêtes WebView par type :
- `LIVE_MANIFEST` : extensions de manifeste HLS/DASH (`.m3u8`, `.m3u`, `.mpd`).
- `MEDIA_SEGMENT` : segments (`.ts`, `.m4s`, `.cmfv`, `.cmfa`, `.aac`).
- `MEDIA_FILE` : fichiers vidéo (`.mp4`, `.m4v`, `.webm`).
- `OTHER_WEB_RESOURCE` : autres ressources HTTP(S).

Chaque événement conserve l'horodatage, le domaine, la méthode, la catégorie et, selon le cas, le statut HTTP ou l'erreur. Les chemins, paramètres de requête, fragments, en-têtes, cookies, jetons et contenus média ne sont pas enregistrés.

**Limite essentielle :** l'instrumentation actuelle est branchée sur les callbacks du WebView du prototype. Elle ne voit pas automatiquement les connexions natives de Media3/ExoPlayer ni les appels OkHttp du binaire d'origine. Elle ne permet donc pas encore d'affirmer qu'elle identifie tous les serveurs Live TV de l'application originale. Une prochaine intégration devra instrumenter explicitement les requêtes réseau du lecteur et du chargeur de catalogue, pour les flux autorisés, sans intercepter ni contourner les protections d'accès.


## Mise à jour du prototype — instrumentation Media3

Le prototype de reconstruction possède désormais un écouteur AnalyticsListener sur son lecteur Media3 :
- événement de début de chargement ;
- chargement terminé ;
- erreur de chargement ;
- hôte de la ressource et classification du type de données (manifeste, média/segment, DRM event ou autre).

Le journal n'enregistre ni le chemin de la ressource, ni les paramètres de requête, ni les en-têtes, ni le corps des réponses. Cette instrumentation est attachée à `PlayerActivity` du prototype `com.mhanusfls.app` uniquement. Elle ne s'injecte pas dans le lecteur original `app.aksports.live`.

Une correction de formatage de `PlayerActivity.java` a également été commitée après inspection du fichier généré : les séquences de saut de ligne littérales ont été remplacées par de vrais retours à la ligne et l'import dupliqué a été supprimé.

### Validation restante

Les commits récents n'ont pas de workflow GitHub Actions associé dans la vérification effectuée. Le code n'est donc pas déclaré compilé ou testé. Le workflow est configuré sur les événements push de la branche, mais aucun résultat n'a été retourné pour ces commits.

### Étape nécessaire pour le trafic natif de l'APK d'origine

Le rapport statique identifie le point de passage applicatif `l5.a.K(...)` et le chemin de ressource média `l5.a.j(...)`. L'instrumentation du prototype ne peut pas observer ces appels dans l'APK original. Pour les intégrer proprement, il faut reconstruire ou adapter le code source correspondant avec une couche de journalisation au niveau du client réseau partagé, puis tester avec des playlists et flux dont l'utilisateur détient l'autorisation. Il ne faut pas inventer de domaine serveur ni déduire qu'une URL statique trouvée dans le DEX est encore active.


## Extension du diagnostic — point d'instrumentation OkHttp

Le prototype contient maintenant une classe optionnelle `SafeNetworkInterceptor` destinée aux clients OkHttp contrôlés par la reconstruction :
- elle observe l'hôte et la méthode de chaque requête ;
- classe la ressource de manière grossière (manifeste, segment, fichier ou autre) sans écrire son chemin ;
- consigne le code HTTP ou la classe d'erreur ;
- laisse passer la requête et la réponse sans modifier leur contenu.

La dépendance OkHttp 4.12.0 et un point d'enregistrement dans `NetworkDiagnostics` ont été ajoutés.

**Limite de raccordement :** cet intercepteur n'est pas encore branché à un client OkHttp utilisé pour charger le catalogue dans le prototype. Et il ne peut pas être injecté à distance dans l'APK original. Pour observer le flux réseau natif d'AK47Sports, il faut intégrer cet intercepteur au client partagé de la reconstruction (ou modifier le code source original autorisé), en respectant les contrats de callbacks et les en-têtes nécessaires au fonctionnement normal. Il ne faut pas prétendre que le diagnostic voit déjà le catalogue d'AK47Sports.

Aucun workflow Actions n'a été retourné pour le commit de l'intercepteur au moment de cette vérification ; compilation et tests restent non confirmés.


## Raccordement OkHttp au lecteur Media3 du prototype

Le point d'instrumentation a été effectivement raccordé au lecteur du prototype `PlayerActivity` :
- ajout de `media3-datasource-okhttp` à la même version Media3 que les autres modules ;
- création d'un `OkHttpClient` local au lecteur, avec `SafeNetworkInterceptor` ;
- création d'un `OkHttpDataSource.Factory` et transmission à `DefaultMediaSourceFactory` ;
- le lecteur Media3 du prototype utilise désormais cette source de données pour ses requêtes HTTP(S), y compris les ressources HLS/DASH prises en charge.

Le journal peut donc maintenant corréler les événements Media3 avec les hôtes et résultats HTTP observés par OkHttp pour les lectures lancées dans ce prototype. Les chemins, query strings, en-têtes, cookies et corps restent exclus du journal.

**Périmètre exact :** cela observe le lecteur `com.mhanusfls.app` reconstruit, pas l'application installée `app.aksports.live`. Le chargeur de catalogue n'est pas encore reconstruit ni raccordé à ce client. Les serveurs réels ne seront connus qu'après une lecture de flux autorisés dans une version compilée et exécutée.

**Validation :** commits effectués sur `draft/analyse-ak47sports-v1.6`. La recherche de workflow associé au commit le plus récent n'a retourné aucun run ; la compilation et les tests ne sont donc pas confirmés.

## Amélioration du classement et mesure de latence

Le diagnostic du prototype distingue désormais explicitement :
- `APP_CONFIG` pour le fichier `app.txt` ;
- `M3U_PLAYLIST` pour les playlists `.m3u` ;
- `STREAM_MANIFEST` pour les manifestes HLS/DASH `.m3u8` et `.mpd` ;
- `MEDIA_SEGMENT` pour les segments audio/vidéo ;
- `MEDIA_FILE` pour les fichiers vidéo ;
- `OTHER_WEB_RESOURCE` pour les autres ressources.

L'intercepteur OkHttp mesure aussi la durée de chaque échange et journalise le résultat HTTP ou la classe d'erreur avec cette durée. Les valeurs de chemin, query string, en-têtes et contenus restent exclues.

Cette classification est indicative : une extension ne prouve pas à elle seule la fonction réelle d'une ressource. Elle évite notamment de confondre automatiquement une playlist `.m3u` avec un manifeste HLS.

## Vérification approfondie de `l5.a` depuis la décompilation

La lecture directe de `analysis/jadx/sources/l5/a.java` dans l'artefact de décompilation confirme le détail du client applicatif :

- `l5.a.K(...)` construit un objet de requête `fd.c`, lui affecte les en-têtes fournis par l'appelant (`pVar.c()` lorsqu'ils existent), choisit GET ou POST, affecte l'URL, obtient le client partagé via `l5.a.v()`, puis exécute un appel asynchrone avec callback.
- `l5.a.m(...)` est un wrapper autour de `K(...)` après des contrôles préalables liés à l'état de l'application.
- `l5.a.v()` crée le client OkHttp partagé à partir du constructeur `kf.u`, puis le transforme en client exécutable `kf.v`.
- `l5.a.j(...)` est un chemin distinct basé sur la source de données média AndroidX, avec gestion de redirections HTTP 307/308 limitée. Il ne passe pas par le même appel asynchrone de catalogue/configuration.
- `l5.a.t(JSONObject,...)` lit les champs `channel` et `playlist`, sépare éventuellement des métadonnées d'en-têtes, puis déclenche une requête applicative via `K(...)`.

### Contrôle de certificat observé

Le client partagé enveloppe le `X509TrustManager` système dans `x5.b`. Cette classe refuse les certificats dont le sujet contient certains noms associés à des outils d'interception TLS (HttpCanary, SSLCapture et Packet Capture), puis délègue les autres vérifications au gestionnaire système. C'est un contrôle anti-interception présent dans le code original. Il ne sera ni désactivé ni contourné dans ce projet.

### Ce que cela change pour la suite

Le point d'instrumentation conceptuel du trafic catalogue/configuration est bien le client partagé construit par `l5.a.v()` et utilisé dans `l5.a.K(...)`. Pour une reconstruction autorisée, le diagnostic peut être ajouté comme intercepteur applicatif à ce client tout en conservant la validation TLS d'origine et en ne journalisant que le domaine, la méthode, la catégorie, le statut et la durée. Le chemin média `l5.a.j(...)` doit être instrumenté séparément.

Le dépôt privé de référence contient l'APK et le workflow d'analyse, mais pas un projet Android source original prêt à modifier. La décompilation reste partielle (JADX a signalé 19 erreurs). La reconstruction actuelle ne peut donc pas être présentée comme une instrumentation déjà injectée dans `app.aksports.live`.

### Tests de classification

Les tests unitaires du prototype ont été mis à jour pour distinguer `APP_CONFIG`, `M3U_PLAYLIST` et `STREAM_MANIFEST`, en plus des segments et fichiers média. Leur exécution reste conditionnée au résultat du workflow Android en cours.


## Surveillance des lecteurs d'origine — périmètre et raccordement

### Oui, c'est techniquement possible dans une reconstruction dont nous contrôlons le code

La surveillance doit être raccordée aux transports effectivement utilisés par les lecteurs, et non seulement à l'écran WebView :

1. **Lecteur / résolution de lien — client OkHttp partagé** : placer l'intercepteur de diagnostic sur le client construit au point correspondant à `l5.a.v()`, utilisé par `l5.a.K(...)`. Cela permet de compter les appels de configuration, catalogue et résolution de lien qui passent réellement par ce client.
2. **Lecteur / ressources média — chemin distinct** : instrumenter le DataSource ou le composant média correspondant à `l5.a.j(...)`. Ne pas supposer que le trafic média traverse l'intercepteur OkHttp du catalogue.
3. **Événements du lecteur** : écouter les événements de chargement/début/fin/erreur du lecteur Media3/ExoPlayer et les associer aux événements réseau par horodatage et hôte. Cela aide à distinguer un manifeste, un segment, un fichier média et une erreur de lecture.
4. **Sources WebView** : conserver séparément les callbacks WebView, car une page intégrée peut effectuer ses propres requêtes.

### Données conservées

Uniquement : horodatage, hôte, méthode, catégorie technique, statut HTTP ou classe d'erreur, durée et événement du lecteur. Les chemins complets, paramètres d'URL, corps, cookies, en-têtes d'autorisation, jetons, identifiants de playlist et données audio/vidéo restent exclus. Les journaux restent locaux et exportables volontairement par l'utilisateur.

### Limite actuelle — ne pas confondre prototype et lecteur original

Le dépôt de reconstruction ne contient pas le projet Android source original prêt à compiler : il contient le prototype et les résultats d'une décompilation partielle de l'APK. Le lecteur original utilise des classes obfusquées et un chemin média distinct. Le moniteur actuel est déjà raccordé au lecteur Media3 du prototype, mais il n'est **pas injecté dans l'APK original installé**. Une application séparée ne peut pas observer directement les appels réseau internes d'une autre application Android.

Pour obtenir une surveillance réelle des lecteurs d'origine, il faut intégrer les points de journalisation au code reconstruit/autorisé du lecteur, ou disposer du projet source original puis y ajouter les mêmes hooks. Il ne faut ni désactiver le contrôle de certificats `x5.b`, ni intercepter/contourner TLS, ni chercher à récupérer des cookies, jetons ou secrets. La surveillance décrit les connexions et les erreurs ; elle ne contourne aucune restriction d'accès.

### Validation de compilation du prototype

Le workflow GitHub Actions `49939914194` sur `draft/analyse-ak47sports-v1.6` a terminé avec succès : étapes `Build debug APK` et `Upload APK` réussies. Artefact `mhanusfls-debug-apk`, ID `17064119257`, SHA-256 `23ef0c79faceaf01b2972928bca3ad50fbebb0061fa8e8471b1afb61a9ca1d25`. Cela valide la compilation du prototype à ce commit, pas l'instrumentation du binaire original ni l'identification de serveurs actifs.

### Prochaine étape technique

Construire un adaptateur natif de catalogue et de lecture dans la reconstruction, brancher le moniteur au client applicatif et au DataSource média, puis effectuer un test avec une playlist et des flux dont l'accès est autorisé. Un test doit montrer séparément les hôtes de catalogue, les hôtes de manifeste et les hôtes de segments, sans enregistrer les URL complètes. Les hôtes ne seront considérés comme serveurs réellement utilisés qu'après observation d'une session de lecture réussie.


## Reconstruction — chargeur natif de playlists autorisées

Une première voie native de catalogue est maintenant intégrée à la reconstruction :

- `AuthorizedPlaylistClient` charge uniquement l'adresse HTTP(S) fournie explicitement par l'utilisateur.
- Le téléchargement est asynchrone et limité à 2 Mio pour éviter de charger une réponse sans limite.
- Les entrées M3U/JSON passent par le parseur existant ; les URI doivent être HTTP(S), sans identifiants intégrés dans l'URL.
- Le catalogue affiche le nom et le groupe, puis permet d'ouvrir une entrée dans le lecteur Media3.
- Les échanges réseau passent par `SafeNetworkInterceptor`, enregistré comme network interceptor afin d'observer les échanges réseau individuels, y compris les redirections suivies par OkHttp.
- Le journal reste minimisé : hôte, méthode, catégorie, statut/classe d'erreur et durée. Les chemins, paramètres, en-têtes, cookies, jetons et corps ne sont pas conservés.
- Le client ne récupère pas les identifiants d'une autre application et ne recherche pas de listes/serveurs automatiquement.

### Périmètre et validation

Cette fonction permet de tester concrètement la chaîne « playlist autorisée → catalogue → lecteur Media3 → journal réseau » dans mhanusfls. Elle ne branche toujours pas les hooks dans l'APK AK47Sports d'origine. Le code source original complet n'étant pas disponible dans le dépôt, une surveillance interne de son lecteur ne peut pas être déclarée opérationnelle à ce stade.

Les commits de cette évolution ont déclenché les workflows Android GitHub Actions. La validation du commit de tête doit être vérifiée avant de distribuer l'APK correspondant.
