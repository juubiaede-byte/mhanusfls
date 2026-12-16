# Audit du manifeste — AK47Sports V1.6

Date : 16 décembre 2026

## Méthode

Lecture statique du fichier binaire AndroidManifest.xml à l'intérieur de l'APK. Les noms de chaînes, événements de balises et attributs typés ont été décodés. Aucun code de l'application n'a été exécuté.

## Identité

- Package : app.aksports.live
- Version : 1.6
- versionCode : 7
- Application : app.aksports.live.app.ProApplication

## Activités déclarées

| Activité | Exportée | Particularités |
|---|---:|---|
| app.aksports.live.activities.SplashActivity | Oui | Écran de démarrage |
| app.aksports.live.activities.MainActivity | Non | launchMode=singleTask |
| app.aksports.live.activities.WebActivity | Non | — |
| app.aksports.live.activities.SupportActivity | Non | — |
| app.aksports.live.activities.TvActivity | Non | — |
| app.aksports.live.activities.LandscapeActivity | Non | Orientation paysage |
| app.aksports.live.activities.PlayerActivity | Oui | PiP déclaré, excludeFromRecents=true |

## Services déclarés

- app.aksports.live.services.FloatingPlayer — service activé, non exporté, foregroundServiceType=mediaPlayback.
- app.aksports.live.firebase.PushService — service non exporté.
- Composants Firebase Messaging, Analytics, Sessions et DataTransport supplémentaires.

## Firebase Remote Config

Les métadonnées de ComponentDiscoveryService déclarent notamment :
- com.google.firebase.components:com.google.firebase.remoteconfig.FirebaseRemoteConfigKtxRegistrar
- com.google.firebase.components:com.google.firebase.remoteconfig.RemoteConfigRegistrar

Cela confirme que le manifeste enregistre les composants Firebase Remote Config. Cela ne prouve pas que l'application appelle fetch/fetchAndActivate ni qu'elle lit les clés api_url, web_url ou telegram_url.

## Permissions et politique réseau

Permissions observées :
- SYSTEM_ALERT_WINDOW
- INTERNET
- ACCESS_NETWORK_STATE
- ACCESS_WIFI_STATE
- POST_NOTIFICATIONS
- REQUEST_INSTALL_PACKAGES
- QUERY_ALL_PACKAGES
- FOREGROUND_SERVICE
- FOREGROUND_SERVICE_MEDIA_PLAYBACK
- WAKE_LOCK
- com.google.android.gms.permission.AD_ID
- permissions Android AdServices et Firebase/FCM associées.

L'attribut application usesCleartextTraffic=true est déclaré. Il indique que la politique Android de l'application autorise le trafic HTTP non chiffré ; il ne prouve pas qu'une requête HTTP particulière est réellement émise.

## Conséquences pour la reconstruction mhanusfls

- La présence de PlayerActivity et FloatingPlayer confirme des composants dédiés au parcours de lecture et au lecteur flottant.
- Le support PiP est déclaré et constitue une fonctionnalité à étudier pour une reconstruction propre.
- Les noms de classes constituent maintenant des cibles concrètes pour l'analyse des définitions de classes DEX.
- Les permissions sensibles doivent être réévaluées dans mhanusfls ; ne pas les recopier automatiquement. N'ajouter que celles requises par les fonctions effectivement retenues.

## Limites

Le manifeste décrit des composants déclarés, pas leur logique interne ni leur fréquence d'utilisation. Les activités, services et méthodes doivent être reliés aux définitions de classes et aux appels réels avant toute affirmation fonctionnelle.
