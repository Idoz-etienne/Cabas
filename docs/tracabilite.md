# Traçabilité des tests et des user stories

Les tests système (`SystemTest`) pilotent la vraie app. Ils passent sur la JVM et sur émulateur à chaque PR.

| US | Tests unitaires | Tests système |
| --- | --- | --- |
| US-01 Créer un magasin | `UniqueNamesTest` | `StoresSystemTest.us01_*` |
| US-02 Voir ce qu'il reste à acheter | `StoreRepositoryTest` | `ListSystemTest.us02_*` |
| US-03 Renommer, supprimer un magasin | `UniqueNamesTest`, `StoreRepositoryTest` | `StoresSystemTest.us03_*` |
| US-04 Ajouter des produits | `ShoppingListTest` | `ListSystemTest.us04_*` |
| US-05 Cocher, décocher | `ShoppingListTest`, `ItemRepositoryTest` | `ListSystemTest.us05_*` |
| US-06 Corriger, supprimer un produit | `ShoppingListTest`, `ItemRepositoryTest` | `ListSystemTest.us06_*` |
| US-07 Supprimer les cochés | `ItemRepositoryTest` | `ListSystemTest.us07_*` |
| US-08 Thème | | `SettingsSystemTest.us08_*` |
| US-09 Classement automatique | `ClassifierTest`, `ItemRepositoryTest` | `ListSystemTest.us09_*`, `DatabaseUpgradeTest` |
| US-10 Liste groupée | `ShoppingListTest`, `ClassifierTest`, `ItemRepositoryTest` | `ListSystemTest.us09_us10_*` |
| US-11 Choisir la catégorie | | `ListSystemTest.us11_*` |
| US-12 Catégorie terminée | `ShoppingListTest` | `ListSystemTest.us12_*` |
| US-13 Suggestions | `SuggestionsTest` | `ListSystemTest.us13_*` |
| US-14 Créer, modifier, supprimer une catégorie | `CategoryRepositoryTest`, `UniqueNamesTest` | `CategoriesSystemTest.us14_*` |
| US-15 Produits d'une catégorie | `CategoryProductsTest`, `ProductRepositoryTest` | `CategoryProductsSystemTest.us15_*` |
| US-16 Exporter | `BackupTest` | `BackupSystemTest.us16_*` |
| US-17 Importer | `BackupTest` | `BackupSystemTest.us17_*` |
| US-18 Ordre des magasins | `ReorderTest`, `StoreRepositoryTest`, `BackupTest` | `StoresSystemTest.us18_*`, `SmoothDragTest` |
| US-19 Déplacer un produit | `ReorderTest`, `ShoppingListTest`, `ItemRepositoryTest` | `MoveItemsSystemTest.us19_*`, `SmoothDragTest` |
| US-20 Changer de catégorie en déplaçant | `ShoppingListTest`, `ItemRepositoryTest` | `MoveItemsSystemTest.us20_*` |
| US-21 Cocher en glissant | `SlideTest` | `SlideSystemTest.us21_*` |
| US-22 Choisir comment cocher | `BackupTest` | `SlideSystemTest.us22_*`, `SettingsSystemTest.us22_*` |
| US-23 Ordre des catégories | `ReorderTest`, `CategoryRepositoryTest` | `CategoriesSystemTest.us23_*`, `SmoothDragTest` |
| US-24 Produits sans catégorie | `CategoryProductsTest`, `ProductRepositoryTest` | `CategoryProductsSystemTest.us24_*` |
| US-25 Écrans colorés ou sobres | `BackupTest` | `SettingsSystemTest.us25_*` |

Hors user stories :

| Sujet | Tests |
| --- | --- |
| Mode d'emploi dans les Réglages | `SettingsSystemTest.guide*` |
| Icône claire, même quand le téléphone est en sombre | `IconSystemTest` |
| Changer d'écran sans transition | `BackSystemTest` |
| Une mise à jour garde les données | `DatabaseUpgradeTest` (depuis chaque version de la base, et depuis la 0.7.0) |
| Un ancien export reste lisible | `BackupTest` (fichiers figés de la 0.5.0, au format 1, de la 0.9.0, au format 2, et de la 1.0.0, au format 3) |
| Les données restent après fermeture | `StoreRepositoryTest`, `ItemRepositoryTest`, `StoresSystemTest.storesSurviveRecreation`, `ListSystemTest.theListSurvivesRecreation` |
