# Traçabilité des tests et des user stories

Les tests système (`SystemTest`) pilotent la vraie app. Ils passent sur la JVM et sur émulateur à chaque PR.

| US | Tests unitaires | Tests système |
| --- | --- | --- |
| US-01 Créer un magasin | `StoreNamesTest` | `StoresSystemTest.us01_*` |
| US-02 Voir ce qu'il reste à acheter | `StoreRepositoryTest` | avec les listes (0.2.0) |
| US-03 Renommer, supprimer un magasin | `StoreNamesTest`, `StoreRepositoryTest` | `StoresSystemTest.us03_*` |
| US-08 Thème | | `SettingsSystemTest.us08_*` |

Hors user stories :

| Sujet | Tests |
| --- | --- |
| Une mise à jour garde les données | `DatabaseUpgradeTest` (émulateur) |
| Les données restent après fermeture | `StoreRepositoryTest`, `StoresSystemTest.storesSurviveRecreation` |
