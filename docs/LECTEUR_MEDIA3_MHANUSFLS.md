# Lecteur intégré Media3 — mhanusfls

Date : 16 décembre 2026  
Branche : `draft/analyse-ak47sports-v1.6`

## Implémentation ajoutée

Le prototype dispose maintenant d'un écran natif `PlayerActivity` fondé sur AndroidX Media3 / ExoPlayer.

Dépendances Media3 utilisées :
- `media3-exoplayer`
- `media3-ui`
- `media3-exoplayer-hls`
- `media3-exoplayer-dash`

Version : `1.11.1`, dernière version stable indiquée dans les notes de publication AndroidX consultées le 16 décembre 2026.

## Parcours

1. La page WebView reçoit une URL saisie explicitement par l'utilisateur.
2. Le pont Android valide une URL HTTP(S) avec hôte, sans identifiants intégrés ni caractères de contrôle.
3. `PlayerActivity` crée un `ExoPlayer`, l'attache à `PlayerView`, charge le `MediaItem` et démarre la lecture.
4. Le lecteur est libéré dans `onStop()`; la vue est détachée avant la libération.
5. Le mode immersif masque les barres système pendant la lecture.
6. L'ouverture dans VLC reste disponible comme solution externe facultative.

## Limites

- Aucun catalogue, lien de diffusion ou identifiant n'est récupéré automatiquement.
- Aucun contrôle d'accès, DRM, géoblocage ou système de surveillance n'est contourné.
- Les URL doivent appartenir à l'utilisateur ou être autorisées pour lui.
- `usesCleartextTraffic=true` est activé afin de permettre les URL HTTP saisies par l'utilisateur. HTTP n'est pas chiffré : HTTPS est à privilégier, en particulier pour tout contenu privé.
- Les formats HLS et DASH sont explicitement inclus via les extensions Media3. La compatibilité réelle dépendra du flux fourni et devra être vérifiée sur appareil.

## Vérification

Le code vient d'être ajouté. La compilation GitHub Actions de ce commit et les tests sur un appareil Android restent à effectuer. Ne pas considérer cette version comme une release finale avant ces vérifications.


## Ajustement de compatibilité de compilation — 16 décembre 2026

Le premier build Media3 a échoué parce que Media3 1.11.1 requiert compileSdk 36 ou supérieur. Le projet a donc été ajusté comme suit :

- Android Gradle Plugin : 8.9.1
- Gradle : 8.11.1
- compileSdk : 36
- targetSdk : 35 (conservé séparément)
- JDK : 17

La documentation officielle Android indique AGP 8.9.1 comme version minimale pour API 36 et Gradle 8.11.1 comme version requise par la branche AGP 8.9. Le prochain workflow doit confirmer la compatibilité effective de cette configuration.
