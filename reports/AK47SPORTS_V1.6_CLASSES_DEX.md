# Inventaire des classes DEX — AK47Sports V1.6

Date : 16 décembre 2026

## Résumé

- 5 537 définitions de classes dans classes.dex.
- 15 classes déclarées dans le package applicatif app.aksports.live.
- Les classes de bibliothèques tierces constituent la majorité du DEX.
- Plusieurs méthodes internes de l'application sont obfusquées (noms courts A/B/C, w/x/y/z, etc.).

## Classes applicatives et méthodes déclarées

| Classe | Méthodes visibles |
|---|---|
| app.aksports.live.CustomLayoutManager | <init>, Y |
| app.aksports.live.activities.LandscapeActivity | <init>, onCreate, onDestroy, onPause, onResume |
| app.aksports.live.activities.MainActivity | <init>, w, A, B, C, D, E, onCreate, onCreateOptionsMenu, x, y, z |
| app.aksports.live.activities.PlayerActivity | <init>, C, A, B, D, E, F, G, dispatchKeyEvent, onConfigurationChanged, onCreate, onDestroy, onNewIntent, onPause, onPictureInPictureModeChanged, onResume, onUserLeaveHint, w, x, y, z |
| app.aksports.live.activities.SplashActivity | <init>, A, onCreate, onResume, w, x, y, z |
| app.aksports.live.activities.SupportActivity | <init>, onCreate, onDestroy, onResume, w, x, y, z |
| app.aksports.live.activities.TvActivity | <init>, onCreate, w, x, y, z |
| app.aksports.live.activities.WebActivity | <init>, onCreate, onPause, onResume |
| app.aksports.live.app.IGlideModule | <init>, t |
| app.aksports.live.app.ProApplication | <init>, onCreate |
| app.aksports.live.firebase.PushService | <init>, c, d |
| app.aksports.live.room.db.AppDatabase | <init>, r, q |
| app.aksports.live.room.db.AppDatabase_Impl | <init>, d, e, h, k, l, q |
| app.aksports.live.services.FloatingPlayer | <init>, a, onBind, onCreate, onDestroy, onStartCommand |
| app.aksports.live.view.HeightWrappingViewPager | <init>, onMeasure |

## Interprétation

Les méthodes de cycle de vie Android permettent d'identifier des points d'entrée utiles. Les noms courts des méthodes internes sont compatibles avec l'obfuscation. Cette extraction ne fournit pas le corps des méthodes et ne suffit donc pas à attribuer une fonction précise à A/B/C ou aux autres noms courts.

## Ordre d'analyse recommandé

1. PlayerActivity : appels Media3/ExoPlayer, intents et PiP.
2. FloatingPlayer : démarrage du service et réception du média.
3. MainActivity et SplashActivity : initialisation et navigation.
4. ProApplication : initialisation Firebase et SDK.
5. AppDatabase : cache et données locales.

Aucun code n'a été exécuté. L'analyse porte sur les tables de définitions DEX, pas sur une décompilation Java/Kotlin complète.
