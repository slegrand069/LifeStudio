# LifeStudio — Suivi des lots

## LIFE01 — Socle applicatif et navigation calendaire

**Statut : clôturé**  
**Validation fonctionnelle et graphique :** recette Xiaomi validée à 100 % par Stefan.  
**Clôture :** approuvée par Gepetto.

Le lot couvre le socle Android, le Design System Compose fondé sur FIGMA01, la persistance Room, les données de démonstration explicitement activables, la navigation et les vues Jour, Semaine et Mois. LIFE01 est livré sous le tag local `0.1.0` et le commit `feat: LIFE01 - Calendar foundation and validated Figma UI`.

## Dettes techniques reportées

| Référence | Point | Traitement prévu | Échéance / condition |
|---|---|---|---|
| TECH-TEST01 | Isolation des appareils pour les tests instrumentés ADB. Les 8 et 9 décembre 2026, la tâche Gradle `connectedDebugAndroidTest` a inclus le Xiaomi connecté malgré le paramètre `android.injected.device.serial`. Le 9 décembre, UTP a lancé zéro test sur ce téléphone mais a tenté le retrait du paquet de test ; Stefan a ensuite constaté la désinstallation de LifeStudio et la perte de sa configuration. Le manifeste définit `allowBackup=false`; aucune récupération automatique Android n’est prévue. | N’utiliser aucune tâche Gradle multi-appareils lorsqu’un téléphone personnel est connecté. Tester par invocation ADB explicitement ciblée sur un émulateur identifié (`ro.kernel.qemu=1`) ; aucune opération d’installation, de désinstallation ou de test sur Xiaomi. | Chantier transversal avant le prochain cycle instrumenté. |
| LIFE-TECH01 | Calcul complet des jours fériés mobiles et régionaux. | Étendre le calcul des jours fériés au-delà des dates fixes actuellement prises en charge. | À traiter avant la livraison V1. |

Aucune fonctionnalité LIFE02 n’est ouverte par cette clôture. Les arbitrages D01 à D15 du modèle de données restent suivis progressivement dans les lots concernés.

## LIFE02A — Gestion des événements non récurrents

**Statut : clôturé le 8 décembre 2026.** Stefan a validé définitivement la recette fonctionnelle et graphique sur Xiaomi pour LIFE02A, LIFE02A.1 et LIFE02A.2 ; Gepetto a approuvé la clôture. L’accès effectif à FIGMA02 a été utilisé pour l’implémentation. Le socle LIFE01 est conservé ; les évolutions Room ont été réalisées par migrations additives non destructives. Le commit de clôture est `feat: LIFE02A - Event management and complete category catalog`, avec le tag local `0.2.0`.

**Qualification Gepetto initiale du référentiel : GO pour la recette Xiaomi.** À cette étape, les 21 familles et les 25 catégories vérifiables étaient présentes ; les compteurs suivaient les lignes de catégorie réelles en base, hors filtre de recherche. Les tests JVM (19) et instrumentés (7) étaient réussis. Cette qualification initiale autorisait la recette sans valoir clôture ; le référentiel a ensuite été remplacé dans LIFE02A.1.

Le périmètre ouvert comprend le référentiel initial, les sélecteurs catégorie/emoji, le formulaire, la consultation détaillée et le cycle de vie des événements non récurrents. Les choix d’implémentation LIFE02A relatifs à D01–D04 sont consignés dans `LifeStudio_LIFE02A_Decisions_Techniques.md`. D05–D14 et les fonctions LIFE02B restent exclus ; D15 reprend l’orientation portrait V1.

La liste des familles, catégories et la provenance du catalogue Unicode sont consignées dans `LifeStudio_LIFE02A_Catalogue_Initial.md`. Les valeurs proposées par l’implémentation pour les catégories dont les libellés/valeurs n’étaient pas visibles dans les cadres FIGMA02 consultés y sont signalées comme provisoires.

**Arbitrage Gepetto :** le total de 74 catégories affiché à titre illustratif dans FIGMA02 n’est pas une exigence. Le blocage relatif aux 49 libellés supposés manquants est levé. Le seed vérifiable de 25 catégories est conservé sans enrichissement artificiel ; les compteurs sont issus des catégories réellement présentes en base, et les 21 familles restent visibles, y compris à zéro catégorie. Le référentiel pourra être complété avant la livraison V1.


## LIFE02A.1 — corrections de recette et référentiel

État : **clôturé le 8 décembre 2026** dans LIFE02A après validation fonctionnelle et graphique finale par Stefan et approbation de Gepetto. Le référentiel JSON fourni est validé à 22 familles, 311 catégories, 20 catégories multi-valeurs et 86 mesures ; une copie hors ligne est intégrée aux assets. Les catégories/valeurs initiales sont semées de façon idempotente dans les bases personnelle et de démonstration. Le schéma Room passe de v2 à v3 par migration additive. Aucune migration destructive ni réinitialisation de base n’a été implémentée.

Corrections codées : sélecteur sobre sans cards individuelles, familles repliées, dialogue depuis les familles vides, conservation du brouillon de catégorie lors du choix ou de l’annulation des emojis, retour après création avec famille déployée et catégorie sélectionnée, navigation semaine/mois vers Jour, cellules mensuelles alignées, insets système, mesures pilotées par catégorie et durées H:MM en minutes. Les fixtures de démonstration utilisent le catalogue validé ; leurs anciens événements ont été reclassés sans suppression de leur contenu. La base personnelle reste séparée et préservée.

**Vérifications LIFE02A.1 :** tests JVM réussis (22) ; tests instrumentés réussis (12/12) sur Pixel_8_Pro (Android 17), dont le test Compose de brouillon et le test Room de collision utilisateur ; `assembleDebug` réussi. Le parcours a également été exercé manuellement : le nom et la famille restent présents au retour du sélecteur d’emojis et aucune catégorie n’est créée à l’annulation. Six captures réelles de l’application, en clair et sombre pour Jour, Semaine et Mois, sont disponibles dans `docs/captures/LIFE02A1/`. L’APK se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

**Résolution :** le premier lancement de recette sur Xiaomi avait révélé une collision entre la catégorie personnelle « Anniversaire » et le catalogue ; le seed ignore uniquement l’entrée en conflit, conserve la catégorie et ses relations et poursuit l’initialisation. Le correctif et les évolutions LIFE02A.1 ont ensuite été validés par Stefan dans la recette Xiaomi définitive du 8 décembre 2026.

**Vérifications LIFE02A.2 et clôture :** saisie numérique Heures/Minutes, grille catégorie à cinq colonnes à 360/393 dp et six à partir de 432 dp, libellés courts d’affichage sans changement des libellés stockés, capacité mensuelle de six ou neuf emojis selon la hauteur mesurée. Aucun changement de schéma Room n’a été nécessaire pour les durées. Tests JVM finaux réussis (27/27), tests instrumentés finaux réussis (14/14) sur Pixel_8_Pro (Android 17), compilation et APK debug réussis. La suite instrumentée a aussi été exécutée par erreur sur le Xiaomi lors d’un lancement Gradle multi-appareils ; cet incident est suivi dans TECH-TEST01. Stefan a ensuite confirmé que les données de développement n’étaient pas importantes et a validé la recette Xiaomi finale à 100 %.

## LIFE02B — Récurrences manuelles, occurrences et exceptions

**Statut : clôturé le 8 décembre 2026.** Stefan a validé à 100 % la recette fonctionnelle et graphique sur Xiaomi ; les 22 points de recette, dont l’avertissement non bloquant sur les chevauchements, sont validés. Gepetto approuve la clôture définitive de LIFE02B et de l’ensemble du lot LIFE02. LIFE02B ne modifie pas les fonctionnalités LIFE01/LIFE02A validées. Les choix d’identification, de persistance, de scission et de conservation des exceptions sont consignés dans `LifeStudio_LIFE02B_Decisions_Techniques.md`.

Le schéma Room est passé de v3 à v4 par migration additive. Les événements existants sont conservés ; les nouvelles tables de règles et d’exceptions sont exportées dans `app/schemas/com.studiostefan.lifestudio.core.data.AppDatabase/4.json`.

**Vérifications techniques réalisées avant la recette Xiaomi :** 39 tests JVM réussis ; 16 tests instrumentés réussis sur l’émulateur `emulator-5554` après vérification des appareils ADB (aucun appareil Xiaomi n’était connecté) ; compilations `assembleDebug` et `assembleDebugAndroidTest` réussies. Aucun test supplémentaire n’a été lancé sur le Xiaomi pendant la clôture. L’APK debug est dans `app/build/outputs/apk/debug/app-debug.apk`.

**Évolution non bloquante à arbitrer :** permettre de retirer la récurrence d’une série existante depuis son formulaire. Le comportement métier (devenir des occurrences passées, futures et exceptions individualisées) doit être défini avant implémentation. Ce point n’affecte pas la clôture LIFE02 et n’ouvre pas LIFE03.

LIFE02 est clôturé. Aucun travail LIFE03 n’est commencé.
## LIFE02C — Consolidation des calendriers et évolution des événements

**Statut : clôturé le 9 décembre 2026.** Stefan a validé la recette fonctionnelle et graphique sur Xiaomi pour LIFE02C ainsi que les corrections LIFE02C.1 et LIFE02C.2. Le lot conserve le référentiel existant et apporte l’alignement des colonnes hebdomadaires, la fréquence lundi-vendredi, la priorité mensuelle des catégories/événements et la localisation textuelle. Le schéma Room v5 est issu d’une migration additive depuis v4 ; aucune réinitialisation de base ni modification du référentiel n’a été effectuée.

**LIFE02C.1 — Horaires récurrents :** correction du rendu des horaires sur les jours intermédiaires d’une occurrence récurrente multijour. Le test instrumenté vérifie l’interface Compose avec une série ancrée avant la date affichée, un événement simple simultané et le pictogramme de récurrence. Capture réelle : `docs/captures/LIFE02C1-day-recurring-times.png`.

**LIFE02C.2 — Isolation des modifications :** les tests instrumentés vérifient le parcours de sélection d’une occurrence, de choix de portée, de modification d’horaire, de conservation des exceptions et de relecture Room. Les tests de données couvrent les attributs modifiables, les trois portées et les cinq fréquences. Le scénario contrôlé « cette occurrence uniquement » conserve la définition racine et toutes les occurrences voisines. L’anomalie rapportée sur Xiaomi n’a pas été reproduite dans ce parcours ; son événement historique exact n’a donc pas pu être attribué à une régression LIFE02C. Le chemin de persistance des portées existe depuis LIFE02B.

**Vérifications de clôture :** 44 tests JVM réussis ; 6 tests instrumentés réussis par ADB explicitement ciblé sur `emulator-5554` (aucun test sur Xiaomi) ; compilation et APK debug réussis. L’incident de sélection multi-appareils est consigné sous TECH-TEST01. Les décisions LIFE02C, LIFE02C.1 et LIFE02C.2 figurent dans `LifeStudio_LIFE02C_Decisions_Techniques.md`. LIFE03 n’est pas commencé.

## LIFE03A — Bilan quotidien (UX05)

**Statut : clôturé le 9 décembre 2026.** Stefan a validé intégralement, sans réserve, la recette fonctionnelle et graphique sur Xiaomi. LIFE03A couvre uniquement le bilan quotidien UX05. LIFE03B (notes Markdown) est désormais ouvert ; son implémentation est en cours dans le périmètre UX06. Le référentiel existant reste la source métier ; les valeurs visibles dans FIGMA03/03.1 ne sont pas injectées dans les données.

L’écran de bilan, la configuration des questions et activités, la provenance des réponses générées et le rappel local sont intégrés. Room passe de v5 à v6 par migration additive. Les détails d’architecture, décisions de conservation des données et limites de notification sont consignés dans `LifeStudio_LIFE03A_Decisions_Techniques.md`.

**Vérifications techniques avant la recette :** 47 tests JVM réussis. 27 tests instrumentés réussis sur le Pixel 8 Pro AVD (Android 17), après confirmation ADB qu’il était le seul appareil connecté et vérification `ro.kernel.qemu=1`. Le test Compose du bilan, le test Room de mise à jour et de préservation des événements indépendants, l’initialisation idempotente des 4 questions et 12 activités, l’obligation de choisir explicitement une valeur pour une activité multivaluée, les tests de migration et de navigation passent. Compilation de l’application et des tests Android réussie ; APK debug produit. Captures réelles claires/sombres et contrôle à 360 dp sous `app/build/reports/life03a/screenshots/`. Aucun accès ni aucune opération sur le Xiaomi physique.

La configuration initiale pointe vers quatre questions et douze activités par les `seedKey` du référentiel existant. La version applicative de clôture est `0.5.0` (`versionCode` 5), identifiée par le tag local `0.5.0`. Le commit de clôture est `feat: LIFE03A - Daily review and configurable questionnaire`. Aucun push n’a été effectué.

## LIFE03B — Notes quotidiennes Markdown (UX06)

**Statut : LIFE03B et LIFE03B.1 clôturés le 9 décembre 2026 avec une réserve mineure non bloquante.** Stefan a validé la recette fonctionnelle et graphique sur Xiaomi. La réserve concerne uniquement la restitution des tableaux Markdown en mode Aperçu, reportée en V2 sous LIFE-ANO-001. La correction de l’en-tête quotidien issue du dernier arbitrage est appliquée : le pictogramme de bilan n’y apparaît plus, tandis que le bilan, son indicateur FAB contextuel et le pictogramme de note sont conservés. LIFE03A et LIFE03B étant clos, le lot global LIFE03 est clôturé.

**Vérifications LIFE03B.1 :** 63 tests JVM réussis (0 échec) ; les 8 tests UI Compose de `DailyNoteUiTest` réussissent sur le Pixel 8 Pro AVD Android 17. Ils couvrent l’édition au curseur, la continuation numérotée, les actions natives de sélection/collage, les checklists persistées, l’aperçu ordonné et espacé, et les calendriers à 360 dp. La compilation `testDebugUnitTest` et `assembleDebug` est réussie. ADB ne présentait que `emulator-5554`, avec `ro.kernel.qemu=1`. Aucune opération sur le Xiaomi physique.

Captures réelles d’application, produites par les tests Compose sur l’émulateur : [éditeur sombre avec curseur](captures/LIFE03B/LIFE03B1_editeur_sombre_curseur.png), [aperçu structuré](captures/LIFE03B/LIFE03B1_apercu_structure.png), [vue Jour avec note et sans pictogramme de bilan](captures/LIFE03B/LIFE03B1_jour_note_sans_indicateur_bilan.png) et [vue Mois à 360 dp](captures/LIFE03B/LIFE03B1_mois_note_jour_actuel_360.png). L’APK debug est dans `app/build/outputs/apk/debug/app-debug.apk`.

Le modèle Room passe de v6 à v7 par migration additive des métadonnées `createdAt` et `updatedAt` de `daily_notes`. Le schéma v7 est exporté ; les notes existantes et les deux bases sont préservées. Les décisions, la provenance du moteur Markdown et les limites sont consignées dans `LifeStudio_LIFE03B_Decisions_Techniques.md`.

La version applicative de clôture est `0.6.0` (`versionCode` 6). Le commit de clôture est `feat: LIFE03B - Daily Markdown notes and interactive checklists`, accompagné du tag local `0.6.0`.

### Anomalie ouverte reportée

| Référence | Gravité | Priorité | Statut | Lot cible | Description |
|---|---|---|---|---|---|
| LIFE-ANO-001 | Mineure | Basse | Correctif implémenté, en attente de validation Xiaomi | LIFE04B | En mode Aperçu, les tableaux Markdown ne restituaient pas leur structure tabulaire ; correction LIFE04B en attente de validation finale. |

## LIFE04B — Tableaux Markdown et images des notes

**État : implémentation préparée à la recette, lot ouvert.** LIFE04B corrige le rendu tabulaire de LIFE-ANO-001 et ajoute l’import d’images depuis le sélecteur Android, les références Markdown relatives privées, l’affichage dans l’aperçu et la visionneuse. Le référentiel métier, les contenus des notes antérieures, les événements, les bilans et les préférences sont préservés. Room évolue de v7 à v8 avec `MIGRATION_7_8` additive ; aucun commit de clôture, tag ou push n’a été effectué.

**Vérifications avant recette :** 75 tests JVM réussis. Sur le Pixel 8 Pro AVD `emulator-5554` uniquement : 11 tests Compose `DailyNoteUiTest`, 3 tests `NoteImageStorageTest` et 1 test `RoomMigrationTest` réussis. L’inventaire ADB confirmait le seul émulateur connecté ; aucune intervention sur le Xiaomi physique. `testDebugUnitTest` et `assembleDebug` réussis. Deux tests de non-régression préexistants `DurationFieldsUiTest` échouent en clair et en sombre parce que `duration-hours` n’est pas affiché dans leur fixture ; ils ne concernent pas les images/tableaux et aucun code de durée n’a été changé.

Captures réelles de l’application sur émulateur : `app/build/outputs/life04b/screenshots/preview-table-missing-image.png`, `preview-image-caption.png` et `image-viewer.png`. L’APK debug est `app/build/outputs/apk/debug/app-debug.apk`. La recette FIGMA04, les deux thèmes et le rendu sur Xiaomi restent à valider par Stefan. Les formats acceptés, l’optimisation et la stratégie de cycle de vie des fichiers sont consignés dans `LifeStudio_LIFE04B_Decisions_Techniques.md`.

**Correction résiduelle de la visionneuse :** le détecteur multi-touch est stable durant les recompositions et utilise l’état de zoom courant. Le test Compose simule un pincement continu et vérifie un agrandissement important en un geste. Les 12 tests `DailyNoteUiTest`, les 75 tests JVM et la compilation debug réussissent après ce correctif. Le geste de dézoom sera confirmé pendant la recette de Stefan ; le Xiaomi n’a pas été utilisé.

## LIFE07 — Sauvegarde et restauration intégrales

**Statut : validé par Stefan le 12 décembre 2026.** La recette fonctionnelle et graphique est acceptée ; LIFE07 est clôturé. Les sauvegardes personnelles portables ZIP v1.0 couvrent les données Room, les préférences portables et les images de notes. Le lot comprend les sauvegardes manuelles et automatiques, la vérification des archives, la restauration complète avec sauvegarde de sécurité, la récupération après interruption et l’annulation unique de la dernière restauration.

Le contrat de format, le contenu de l’archive et les limites sont décrits dans `LifeStudio_LIFE07_Format_Sauvegarde_V1.md`. Les DTO d’échange sont indépendants des entités Room. Le schéma reste en v8 : aucune migration ni suppression de données n’a été nécessaire. Le mode démo, sa base et ses images ne sont pas inclus dans le jeu personnel ; le mode démo et les autorisations URI locales sont exclus de l’import/export portable.

**Vérifications techniques :** 77 tests JVM réussis ; compilation des sources de tests instrumentés réussie, mais leur exécution et les captures d’émulateur n’ont pas été possibles car l’inventaire ADB ne répondait pas. `assembleDebug` est réussi. Aucun test ni aucune opération n’a été effectué sur le Xiaomi par Codex ; la recette Xiaomi a été validée par Stefan. Les fournisseurs SAF distants, notamment Google Drive, restent dépendants de leurs capacités propres et aucun connecteur spécifique n’est inclus.

## LIFE06 — Astronomie, météorologie, temps d’écran et ajustements ergonomiques

**Statut : clôturé et validé par Stefan le 12 décembre 2026.** Base de travail issue de `6169087` (`0.6.0`). Version de clôture : `0.7.0` (`versionCode` 7), tag local `0.7.0`. Commit de clôture : `feat: LIFE06 - Automatic data and calendar integration`.

Implémentation LIFE06 réalisée : calcul astronomique hors ligne, géocodage et météo Open-Meteo, collecte approximative du temps d’écran Android, paramètres à activation indépendante, migration Room 8→9 et extension additive du payload LIFE07 v1.0. Les données météo sont isolées des données de démonstration ; le mode démo ne consulte pas les statistiques personnelles du téléphone. Le calendrier conserve la présentation existante des événements, avec bandeaux contextuels réservés à Jour et temps d’écran projeté comme événement dans les trois vues.

Le référentiel n’a pas été modifié. Arbitrage de Stefan : la catégorie existante `vie-numerique.temps-d-ecran` reste dans la famille « Vie numérique », ce qui est souhaité. La collecte par transitions d’écran est indisponible de manière équivalente sous Android API 26–27, même si LifeStudio supporte API 26.

Les paramètres sont désactivés par défaut. `data.json` conserve les localisations et les journées météo consolidées ; les caches de prévision, résultats astronomiques et autorisations d’appareil sont exclus. Les deux nouvelles propriétés de sauvegarde sont optionnelles et les anciens payloads LIFE07 v1.0 sont testés en lecture.

**Vérifications LIFE06 :** 83 tests JVM réussis (0 échec). Le test Compose LIFE06 réussit sur `emulator-5554` (Android 17 / API 37), après confirmation que c’était l’unique cible ADB et vérification `ro.kernel.qemu=1`. Il couvre les bandeaux Jour, les détails Soleil/Lune et météo, le temps d’écran, les thèmes clair et sombre, les vues Semaine/Mois, l’écran de configuration, la recherche de ville, l’état sans données automatiques et des captures issues d’une base Room en mémoire isolée. Les captures sont de véritables rendus de l’application sur l’émulateur, à 360 dp ; les données métier de la capture sont des fixtures de test déterministes. Aucun téléphone physique n’a été connecté ni utilisé. `testDebugUnitTest`, `assembleDebug`, `assembleDebugAndroidTest` et `compileDebugAndroidTestKotlin` réussissent. APK : `app/build/outputs/apk/debug/app-debug.apk`.

**Arbitrages et limites de recette :** Stefan confirme le maintien de la catégorie Temps d’écran dans sa famille actuelle « Vie numérique ». Le bandeau météo affiche désormais la durée d’ensoleillement à la place de l’indice UV maximal. Les transitions Android nécessaires au calcul du temps d’écran ne sont pas disponibles de manière équivalente sur API 26–27. L’accès aux données d’utilisation doit être autorisé dans les réglages Android. Les champs UV et probabilité de pluie sont indisponibles pour l’API historique Open-Meteo utilisée et sont signalés comme tels dans le détail météo.

Les choix techniques, les écarts et les captures sont consignés dans `LifeStudio_LIFE06_Decisions_Techniques.md` et `docs/captures/LIFE06/`.

**Surveillance en utilisation réelle :** contrôler la bonne actualisation météo et la consolidation quotidienne de la veille, en particulier après un changement de ville et lors de la consultation d’une date passée ; contrôler la disponibilité, les autorisations et la cohérence de la consolidation quotidienne du temps d’écran selon les versions Android et les restrictions constructeur. Ces observations ne constituent pas un blocage de clôture.

**Audit des sauvegardes LIFE07 :** les sources, propriétés JSON et mécanismes de restauration des localisations, de la météo consolidée, des événements de temps d’écran et des préférences automatiques sont consignés dans `LifeStudio_LIFE06_Decisions_Techniques.md`. L’analyse du code et les tests JVM de compatibilité des anciens payloads sont concluants. Le test instrumenté d’archive aller-retour enrichi avec des données LIFE06 a été ajouté et compilé, mais n’a pas été exécuté par Codex : ADB ne permettait pas de vérifier une cible émulateur isolée. Aucune archive de test réelle n’a donc été produite par cette exécution ; ce résultat est documenté sans être présenté comme un test réussi. Stefan a validé le lot.

Les choix techniques détaillés, les hypothèses, les limites d’API et les écarts sont consignés dans `LifeStudio_LIFE06_Decisions_Techniques.md`.

## LIFE08A — Améliorations ergonomiques

**État : préparé pour arbitrage de Stefan et Gepetto.** ANO-0016, ANO-0017 et ANO-0022 ont été corrigées. EVO-0006 et EVO-0007 utilisent une collation française commune. L’audit préparatoire EVO-0005 est disponible dans [le tableau](LifeStudio_LIFE08A_EVO0005_Tableau.md). Les causes, vérifications et réserves figurent dans [le rapport](LifeStudio_LIFE08A_Rapport.md).

88 tests JVM réussis et APK debug compilé. Aucun changement de schéma ni du référentiel. La validation de LIFE08A reste à effectuer par Stefan. LIFE08B, LIFE05 et EVO-0008 restent hors périmètre. LIFE08 demeure ouvert.

## LIFE08B — Affichage quotidien des valeurs

**État : implémentation préparée pour recette de Stefan.** Stefan a validé sur Xiaomi ANO-0016, ANO-0017, ANO-0022, EVO-0006 et EVO-0007. Les arbitrages EVO-0005 sont validés par Stefan et Gepetto. Le formateur générique applique R01 à R07 uniquement en vue Jour. Voir [le rapport](LifeStudio_LIFE08B_Rapport.md).

92 tests JVM et 5 tests instrumentés ciblés réussis sur l’AVD isolé. APK debug compilé et captures claires et sombres disponibles dans `docs/captures/LIFE08B/`. Recette finale validée par Stefan le 17 décembre 2026. **LIFE08 est clôturé.** LIFE05 et EVO-0008 restent hors périmètre.
