# AK47Sports V1.6 — analyse fonctionnelle consolidée

Date de l'analyse : 17 décembre 2026  
APK examiné : `AK47Sports_(V1.6).apk`  
SHA-256 : `155c60abca8963de55d1c39d875b0defb331b948bd8c55c1ee2b7b2a65d66643`  
Package : `app.aksports.live` — versionName `1.6`, versionCode `7`

## 1. État des outils et limites

L'analyse GitHub Actions a terminé avec succès. Apktool a produit les ressources décodées et JADX a produit environ 5 400 fichiers source. JADX a néanmoins terminé avec le code 1 et 19 erreurs : le résultat est une décompilation partielle exploitable, pas une reconstruction parfaite du projet d'origine. Certains corps de méthodes, notamment une partie du démarrage, restent incomplets ou remplacés par des blocs « Method not decompiled ».

Cette analyse est statique. Aucune URL de flux n'a été appelée, aucun flux n'a été testé et aucun comportement réseau n'est présenté comme confirmé à l'exécution lorsqu'il n'est visible que dans les chaînes ou les ressources.

## 2. Lecteur vidéo intégré

### Éléments confirmés dans le code

- L'activité native `PlayerActivity` utilise les composants AndroidX Media3/ExoPlayer et une vue de lecture native.
- Le code construit une source DASH lorsque l'URL contient `.mpd` et qu'un paramètre de licence est fourni.
- Les paramètres de lecture sont transmis à partir des données de lancement : modèle de liens, URL, titre, position, indicateur d'encodage et paramètres DRM.
- Le code prépare des en-têtes HTTP, dont le User-Agent, pour les requêtes du lecteur.
- Le code contient des chemins de traitement Widevine et ClearKey. La présence de ces chemins dans le code ne prouve pas que chaque flux utilise effectivement ces systèmes.
- Une lecture distincte via une URL/Intent est également prise en charge.
- Le service `FloatingPlayer` gère un lecteur flottant au moyen d'une fenêtre superposée et d'un service de premier plan. Le code libère les lecteurs et retire les vues lors de la destruction du service.
- Le lecteur principal dispose aussi d'une logique Picture-in-Picture visible dans le manifeste et le code.

### Conséquence pour l'ajout demandé

L'option externe doit rester facultative : conserver le lecteur Media3 comme choix par défaut et proposer « Ouvrir avec un lecteur externe » uniquement lorsqu'une application compatible est installée. L'intégration devra transmettre l'URI et uniquement les en-têtes strictement nécessaires au fonctionnement autorisé du contenu. Si aucun lecteur externe n'est disponible, revenir proprement au lecteur intégré.

Il ne faut pas remplacer le moteur intégré ni modifier ses paramètres existants dans cette première évolution. Les flux protégés ou dépendant d'une session ne doivent pas être exportés vers un lecteur tiers si cela compromet leur sécurité ou leurs conditions d'accès.

## 3. Démarrage, configuration et catalogue

### Démarrage

- `SplashActivity` détecte si l'appareil est un téléviseur Android/Leanback et mémorise le résultat dans les préférences (`is_tv`).
- L'écran de démarrage contrôle la connectivité réseau avant de poursuivre.
- Le code initialise une valeur locale `api_host` avec une URL de secours `https://error_pro.com` dans certains chemins d'erreur.
- Une méthode de chargement concatène `app.txt` à l'hôte configuré et délègue la récupération à une couche réseau interne.
- Le corps décompilé de la méthode principale de configuration (`SplashActivity.x()`) n'est pas récupéré par JADX. La séquence exacte Firebase Remote Config / téléchargement / validation ne peut donc pas être affirmée à partir de cette sortie seule.

### Menu et navigation

- `MainActivity` construit une navigation avec tiroir, barre d'outils et navigation inférieure.
- Les éléments de menu identifiés incluent Playlists/IPTV, Network Stream, Football Score, Cricket Score et les réglages du lecteur flottant.
- Les entrées de scores sont masquées si les valeurs correspondantes dans l'objet de configuration ne commencent pas par `http`.
- Les vues Lottie JSON chargées par MainActivity sont des ressources d'animation/chargement ; elles ne constituent pas le catalogue des chaînes.
- `TvActivity` est l'activité distincte prévue pour le mode télévision.
- `WebActivity` charge dans une WebView l'URL passée dans l'Intent. JavaScript et DOM Storage y sont activés ; le mode de contenu mixte est permissif. Il faudra examiner ce point avant toute publication modifiée.

### Ce qui n'est pas encore établi

- La source exacte du catalogue IPTV et le format de son fichier de données.
- La liste réelle des hôtes contactés en fonctionnement normal.
- Si Firebase Remote Config fournit directement l'hôte, s'il ne fournit que des valeurs par défaut, ou si une autre couche intervient.
- Le rôle effectif de chaque URL codée en dur. Une chaîne présente dans l'APK ne prouve pas qu'elle est appelée.

Ces points nécessitent une trace réseau de fonctionnement sur un environnement et des contenus autorisés, ou une inspection complémentaire des méthodes réseau décompilées. Aucune URL de flux non vérifiée ne doit être considérée comme une source active.

## 4. Diagnostic réseau local — conception retenue

Créer un fichier local `network_diagnostics.log` dans l'espace privé de l'application, avec export volontaire par l'utilisateur.

Champs autorisés :
- horodatage local ;
- domaine (pas l'URL complète par défaut) ;
- type de requête (GET, POST, autre) ;
- catégorie fonctionnelle (configuration, catalogue, image, lecture, autre) ;
- code HTTP si disponible ;
- durée ;
- type d'erreur technique si échec.

Exclusions obligatoires :
- aucun corps de requête ou de réponse ;
- aucun mot de passe, cookie, jeton, clé API ou en-tête d'autorisation ;
- aucune URL contenant des paramètres sensibles ;
- aucune donnée personnelle ou identifiant de compte ;
- aucun enregistrement audio/vidéo ni contenu de flux.

Prévoir rotation de taille, limite de rétention, bouton « Exporter le diagnostic » et action « Effacer le journal ». Le journal doit rester local et ne doit jamais être envoyé automatiquement à un serveur.

## 5. Architecture de modification recommandée

1. Garder l'APK original inchangé comme référence.
2. Préserver Media3/ExoPlayer et ses chemins actuels.
3. Ajouter une classe isolée `ExternalPlayerLauncher` qui vérifie les applications compatibles, présente le sélecteur Android et gère le retour en cas d'échec.
4. Ajouter une couche `NetworkDiagnostics` indépendante, avec filtrage des données sensibles et écriture asynchrone.
5. Ajouter une page de diagnostic simple dans les réglages : état du réseau, taille du journal, exporter, effacer.
6. Ne pas modifier les URL de configuration, le catalogue, les clés Firebase, les vérifications d'intégrité ou les règles d'accès de l'application dans cette étape.
7. Construire une APK de test séparée, puis vérifier installation, navigation, lecture intégrée, PiP, lecteur flottant, mode TV, export et absence de régression.

## 6. Points de prudence

- Le manifeste autorise le trafic HTTP non chiffré (`usesCleartextTraffic=true`) ; cela ne prouve pas qu'un endpoint HTTP est utilisé. La nouvelle fonction de diagnostic ne doit pas affaiblir la sécurité réseau.
- L'application contient des contrôles d'intégrité/anti-altération. Cette évolution ne cherchera pas à les contourner ; si ces contrôles empêchent une reconstruction autorisée, il faudra une source de projet ou une autorisation technique du développeur pour procéder proprement.
- L'application affiche une mention indiquant qu'elle ne diffuse pas elle-même les chaînes et renvoie vers des sources tierces. La modification ne doit ni extraire ni redistribuer des flux non autorisés et ne doit pas contourner DRM, restrictions géographiques ou accès payants.

## 7. Conclusion et prochaine étape technique

Le lecteur intégré est identifié avec une confiance élevée : Media3/ExoPlayer, prise en charge DASH et mécanismes de lecture intégrés. Le démarrage repose sur un hôte de configuration stocké localement et un chargement de `app.txt`, mais le corps de la méthode centrale n'a pas été correctement décompilé. La source du catalogue n'est donc pas encore prouvée.

La meilleure prochaine étape est d'inspecter plus finement les classes réseau et les ressources de configuration, puis d'implémenter les deux ajouts indépendants (lancement du lecteur externe facultatif et journal réseau local). Aucune APK modifiée n'est déclarée prête tant qu'une reconstruction reproductible et les tests de non-régression n'ont pas réussi.
