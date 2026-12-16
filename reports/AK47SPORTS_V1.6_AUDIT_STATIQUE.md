# Résultats d'audit statique — AK47Sports V1.6

Date : 16 décembre 2026

## Identification du fichier analysé

- Nom : `AK47Sports_V1.6.apk`
- Taille : 12 147 246 octets
- SHA-256 : `155c60abca8963de55d1c39d875b0defb331b948bd8c55c1ee2b7b2a65d66643`
- DEX : `classes.dex`, 6 178 344 octets
- Ressources Android : 1 168 entrées recensées dans l'inventaire ZIP
- Bibliothèques natives : 20 fichiers répartis sur arm64-v8a, armeabi-v7a, x86 et x86_64.

## Nouveaux constats confirmés par lecture statique

### Moteur multimédia

Le DEX contient des noms et ressources associés à AndroidX Media3 / ExoPlayer, notamment :
- `androidx.media3.exoplayer`
- `androidx.media3.exoplayer.hls`
- `androidx.media3.exoplayer.dash`
- `PlayerView`, `PlayerControlView`
- `activity_player`
- `floating_player`, `dialog_floating_player`
- `exo_player_view`
- `#EXTM3U`, `m3u8`

**Conclusion limitée :** l'APK embarque des composants compatibles avec un lecteur Media3/ExoPlayer et des ressources d'interface de lecture. Il reste à identifier les classes de l'application qui les initialisent, les sources médias qu'elles reçoivent et les paramètres de lecture. La présence de ces chaînes ne confirme pas à elle seule qu'une fonction donnée est active dans l'application.

### Firebase / configuration distante

Le DEX contient notamment :
- `com.google.firebase.remoteconfig.FirebaseRemoteConfig`
- `firebaseremoteconfig.googleapis.com`
- `firebaseremoteconfigrealtime.googleapis.com`
- `Fetching remote configuration`
- `remote_config_defaults`, `api_url`, `web_url`, `telegram_url`

**Conclusion limitée :** le SDK et des composants Firebase Remote Config sont présents dans le binaire. Leur présence ne prouve pas encore qu'un appel Remote Config est réellement effectué au lancement ni que les clés `api_url` ou `web_url` sont effectivement alimentées à distance. Il faut retrouver les appels d'initialisation et de lecture dans le code décompilé.

### Autres indices

- Des chaînes RootBeer sont présentes ; le comportement et l'activation d'une vérification root ne sont pas déterminés.
- Des chaînes VLC et des options M3U relatives aux en-têtes HTTP sont présentes. Cela ne permet pas d'affirmer que l'application lance VLC externe.
- Une URL M3U8 trouvée dans le DEX : `https://khhjjshv.com/pro.m3u8`. Elle n'a pas été validée comme source fonctionnelle et ne doit pas être considérée comme adresse actuelle.
- Des domaines et liens supplémentaires figurent dans les ressources compilées ; voir les constats antérieurs dans le document principal.

## Méthode et limites

L'outil `tools/apk_audit.py` a été ajouté au dépôt. Il :
1. calcule le SHA-256 du fichier ;
2. inventorie les entrées ZIP, DEX et bibliothèques natives ;
3. lit la table de chaînes DEX ;
4. relève les URL et mots-clés présents dans le DEX.

Il s'agit d'un inventaire statique reproductible, **pas d'une décompilation Java/Kotlin**. Les chaînes peuvent provenir de bibliothèques tierces et être inutilisées. Aucun code de l'APK n'a été exécuté et aucun serveur n'a été contacté.

## Étape technique suivante

Installer un décompilateur JADX et un décodeur de ressources Android dans un environnement de travail, puis produire une carte des classes applicatives :
- activités et fragments ;
- classe(s) qui construisent le lecteur Media3 ;
- code qui consomme `api_url`, `web_url` et `telegram_url` ;
- initialisation effective de Firebase ;
- source des données de catalogue et de matchs.

Les noms de classes et relations ne seront ajoutés comme faits qu'après lecture des résultats de décompilation.


## Décodage d'une ressource XML compilée — 16 décembre 2026

Le fichier res/xw.xml a été décodé au niveau de sa table de chaînes et de ses nœuds texte Android. Il contient un élément racine defaultsMap et trois entrées clé/valeur :

| Clé | Valeur décodée |
|---|---|
| api_url | https://zerohazaarop.store/ |
| telegram_url | https://t.me/ak47sportstvapk |
| web_url | https://t.me/ak47sportstvapk |

Ce que cela établit : ces valeurs sont présentes comme valeurs par défaut dans une ressource compilée, avec les associations exactes ci-dessus.

Ce que cela n'établit pas : que api_url est contactée au démarrage, que le domaine répond encore, que l'URL est une source de flux, ou que Firebase Remote Config remplace effectivement ces valeurs. Il faut identifier les appels qui chargent defaultsMap, initialisent Remote Config et lisent les clés dans le code applicatif.

Le test local sur l'APK identifiée par le SHA-256 du rapport a reproduit les trois associations. Le décodeur est limité à cette structure et ne constitue pas un décodeur complet des ressources Android.