# Cabas

App Android de liste de courses : une liste par magasin, rangée par catégorie, à cocher en rayon, en touchant ou en glissant. Les catégories se créent, se modifient et s'ordonnent à la main, comme les magasins et les produits. Elle fonctionne hors ligne, sans compte. Toutes les données s'exportent dans un fichier et s'importent depuis les Réglages, où se choisissent aussi le thème et des écrans colorés ou sobres, et où se trouve un mode d'emploi court.

## Installer

Les APK sont dans les [versions publiées](https://github.com/Idoz-etienne/Cabas/releases) :

- `Cabas-x.y.z.apk` : l'app.
- `Cabas-x.y.z-debug.apk` : la version de test, « Cabas test ». Elle s'installe à côté de l'app, avec ses propres données.

Android 10 ou plus récent. Chaque version s'installe par-dessus la précédente et garde les données.

## Développer

Il faut un JDK 21 et le SDK Android.

```
./gradlew :core:test :app:testDebugUnitTest   # tests unitaires et tests système sur JVM
./gradlew :app:connectedDebugAndroidTest      # mêmes tests système, sur émulateur ou téléphone
./gradlew :app:assembleDebug                  # APK de debug
```

- `core` : règles métier en Kotlin pur. `Catalogue.kt` : catégories et produits fournis, copiés une seule fois dans la base du téléphone.
- `app` : interface (Jetpack Compose), un dossier par écran sous `ui`, et données (Room) sous `data`.
- `app/src/sharedTest` : tests système, joués sur la JVM et sur émulateur.
- `app/schemas` : structure de chaque version de la base. Toute modification demande une migration.
- `app/.../data/BackupFile.kt` : format du fichier exporté. Toute évolution augmente son numéro et garde la lecture des anciens.
- [Traçabilité des tests et des user stories](docs/tracabilite.md).

Les images des écrans sont produites par `ScreenshotsTest` dans `app/build/ecrans`.

## Publier

Augmenter `cabas.version` dans `gradle.properties` et compléter `CHANGELOG.md`. À la fusion dans `main`, la CI publie la version avec ses APK.

L'APK de release est signé avec les secrets GitHub `CABAS_KEYSTORE_BASE64` et `CABAS_KEYSTORE_PASSWORD` (alias `cabas`). La clé de debug du dépôt est volontairement publique : elle ne signe que « Cabas test ».

## Licences

Le nom « Cabas » est écrit en [Fredoka](https://github.com/hafontia/Fredoka-One), sous [SIL Open Font License](app/src/main/assets/licences/Fredoka-OFL.txt).
