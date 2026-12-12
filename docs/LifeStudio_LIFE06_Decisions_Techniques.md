# LifeStudio — LIFE06 — Décisions techniques

## État

LIFE06 a été validé par Stefan et clôturé le 12 décembre 2026. Référence initiale : `6169087` (`0.6.0`). Version de clôture : `0.7.0` (`versionCode` 7). Les mécanismes de mise à jour et de consolidation météo/temps d’écran restent sous observation en utilisation réelle. Aucune donnée personnelle n’a été réinitialisée et aucun téléphone physique n’a été utilisé.

## Astronomie

- Bibliothèque retenue : Astronomy Engine Kotlin `2.1.19`, distribuée via JitPack, licence MIT. Elle fournit les levers/couchers, la phase et la fraction illuminée, fonctionne localement et ne requiert aucun service réseau.
- Kastro a été évaluée comme alternative ; la version observée `0.6.0` est pré-1.0. Astronomy Engine a été retenue pour son API Kotlin directe couvrant tous les calculs demandés.
- La date civile et ses bornes sont établies avec le fuseau IANA de la localisation ; les instants sont convertis en UTC pour le moteur puis en heure locale pour l’interface. Aucun résultat quotidien n’est enregistré dans Room.
- La phase est calculée à midi local. L’angle normalisé est classé en huit secteurs : indice `floor((angle + 22,5°) / 45°) mod 8`, soit des centres à 0°, 45°, 90°, 135°, 180°, 225°, 270° et 315°. La fraction d’illumination fournie par la bibliothèque est arrondie au pourcentage entier.
- Le lever solaire et le coucher solaire sont recherchés séparément dans la journée civile. Pour la Lune, le premier coucher est cherché après le lever trouvé et jusqu’à la fin du lendemain ; s’il n’y a pas de lever ce jour-là, le coucher est cherché dans la seule journée civile.
- Le Soleil et la Lune ont des interrupteurs indépendants, désactivés par défaut. Une ancienne préférence agrégée, si elle existe, initialise les deux interrupteurs pour éviter de perdre une sélection antérieure.

## Météorologie

- Open-Meteo reste l’unique fournisseur, sans clé ni serveur intermédiaire. Les coordonnées, pays/région et fuseau sont conservés dans l’historique des localisations.
- Les prévisions sont demandées pour hier et sept jours de prévision, avec le fuseau local, Celsius, km/h et millimètres. Les prévisions non consolidées restent des caches locaux et ne sont pas incluses dans l’archive LIFE07.
- L’API historique est appelée à la demande pour une date passée non consolidée et au traitement de la veille. Les champs `precipitation_probability_max` et `uv_index_max` ne sont pas disponibles dans le schéma historique Open-Meteo vérifié et restent donc `null` ; l’interface les présente comme indisponibles.
- L’historique de localisation prend effet à la date locale d’enregistrement. Avant la première localisation, la plus ancienne est utilisée comme convention de référence. Un changement de ville invalide ses prévisions futures non consolidées sans supprimer les données historiques.
- Correspondance WMO utilisée : 0 ciel dégagé ; 1 principalement dégagé ; 2 partiellement nuageux ; 3 couvert ; 45/48 brouillard ; 51–57 bruine ; 61–67 pluie ; 71–77 et 85–86 neige ; 80–82 averses ; 95–99 orage. Les autres codes ont un libellé et un pictogramme génériques. Les emojis de bandeau réutilisent une valeur existante du catalogue lorsqu’une clé correspondante est présente.
- Les résultats historiques sont affichés comme historique modélisé et non comme mesures de station. Les erreurs ne suppriment pas les dernières données valides.

## Temps d’écran Android

- Source : `UsageStatsManager` et événements `SCREEN_INTERACTIVE` / `SCREEN_NON_INTERACTIVE`. Les intervalles sont découpés à minuit dans le fuseau local ; le résultat est enregistré en minutes comme événement `AUTOMATIC_SCREEN_TIME`, au plus un par date. Aucun détail par application n’est demandé ou conservé.
- Une absence de transitions utilisables est distincte d’un zéro. La durée est une estimation Android, non une mesure certifiée ; l’historique d’événements est limité par Android. Les statistiques d’événements de session ne sont pas exploitables avec la même précision quotidienne, d’où le calcul par transitions.
- Les transitions `SCREEN_INTERACTIVE` apparaissent à partir de l’API 28. Avec le `minSdk` actuel 26, Android 26–27 ne fournit donc pas une collecte équivalente et la fonction reste indisponible sur ces versions. La permission spéciale d’accès aux données d’utilisation est contrôlée au retour dans l’application.
- Le référentiel contient déjà `vie-numerique.temps-d-ecran` (📱). Arbitrage de Stefan : cette catégorie est conservée dans sa famille actuelle « Vie numérique », qui convient. Elle n’est ni créée, déplacée ni renommée.

## Actualisation, données et calendrier

- Room v9 ajoute `automatic_locations` et `daily_weather` par migration additive `8→9`. Les données d’écran sont des événements existants et la configuration reste dans DataStore.
- WorkManager planifie une tâche périodique unique, différable, initialement visée à 6 h. Aucune contrainte réseau commune n’est ajoutée : chaque source échoue indépendamment. Les actualisations à l’ouverture/retour, manuelles et historiques restent asynchrones. Aucune tâche astronomique n’est planifiée.
- Les sources automatiques commencent désactivées. Le mode démonstration n’accède ni aux données automatiques personnelles ni aux statistiques réelles du téléphone. Désactiver une source masque ses données sans effacer l’historique.
- La présentation des lignes d’événements n’est pas refondue. Le temps d’écran est un événement non modifiable dans Jour, Semaine et Mois. Les deux bandeaux contextuels sont limités à Jour ; l’en-tête du Jour reste centré et les en-têtes Semaine réservent une zone de note identique dans les sept colonnes.

## Sauvegarde LIFE07

- Le schéma Room passe à 9. `data.json` reçoit les listes optionnelles `automaticLocations` et `consolidatedWeather` ; leurs valeurs par défaut vides permettent de relire les archives LIFE07 précédentes sans ces champs. Les données d’écran sont déjà incluses dans la liste des événements, et les préférences automatiques dans le snapshot DataStore portable.
- Seule la météo consolidée et l’historique de localisation sont exportés. Les prévisions, résultats astronomiques, autorisations Android, mode démo et caches restent exclus. Les autorisations sont revérifiées sur l’appareil restauré.
- Le format reste `1.0` car les champs ajoutés sont optionnels et l’import de l’ancien format est couvert par un test. Le lecteur de la version courante refuse toujours les versions de format inconnues.
- Résultat de l’audit des données LIFE06 dans l’archive :

| Type | Source | Archive | Restauration | Résultat |
|---|---|---|---|---|
| Historique des localisations | Room `automatic_locations` | `data.json` → `automaticLocations` | `BackupData.toRoom()` puis insertion dans Room, identifiants et dates d’effet conservés | Correspondance d’export/import vérifiée dans le code ; aller-retour instrumenté non exécuté |
| Météo consolidée | Room `daily_weather` filtrée sur `isConsolidated` | `data.json` → `consolidatedWeather` | Réinsérée après les localisations, marquée historique et consolidée | Correspondance vérifiée dans le code ; archive effective non inspectée |
| Historique du temps d’écran | Événements `AUTOMATIC_SCREEN_TIME` dans `events` | `data.json` → `events` | Restauré comme événement avec source, date et durée conservées | Couverture par le mapping générique des événements ; comparaison instrumentée non exécutée |
| Activation des sources automatiques | DataStore `SettingsStore` | `preferences.json` → `values` (astronomie, Soleil, Lune, météo, temps d’écran) | `restorePortable()` restaure les préférences portables | Clés et mécanisme vérifiés dans le code ; aller-retour instrumenté non exécuté |
| Résultats astronomiques | Calcul local à partir de la date et de la localisation applicable | Exclus | Recalculés après restauration | Non stockés ; identité de restitution attendue à partir de l’historique des localisations, non mesurée par un aller-retour d’archive |
| Prévisions et caches météo | Room `daily_weather` non consolidée | Exclus conformément à AUTO05 | Non restaurés | Conforme au périmètre |

Un test instrumenté LIFE06 a été ajouté pour fabriquer un ZIP réel avec plusieurs localisations, des lignes météo consolidées, un événement de temps d’écran et les préférences automatiques, puis relire et restaurer ses contenus. Il a été compilé, mais n’a pas été exécuté par Codex : le serveur ADB échouait et l’AVD n’a pas pu être isolé. Aucune archive empirique n’a été produite par cette exécution ; le code est prêt à ce contrôle si une exécution instrumentée ultérieure est demandée.

## Vérifications

- Tests JVM dédiés : calcul de jour astronomique local, phase connue, décodage de réponse météo historique avec champs absents, codes WMO, découpage d’une session d’écran à minuit, distinction du zéro et de l’absence de données, compatibilité d’un ancien `data.json`.
- Les résultats astronomiques sont contrôlés par plages pour Paris au solstice d’été et par la phase pleine lune du 23 avril 2024. Une comparaison éphéméride indépendante plus large reste à compléter lors de la recette.
- Le test instrumenté LIFE06 utilise une base Room en mémoire isolée et produit des captures sur émulateur ; il ne lit ni n’écrit la base personnelle.

## Vérification de livraison avant recette

- Arbitrage complémentaire de Stefan : le bandeau météo montre la durée d’ensoleillement à la place de l’indice UV maximal. Le champ UV reste disponible dans le détail météo et les données de sauvegarde ; lorsqu’il manque dans l’historique Open-Meteo, il est affiché comme indisponible.

- 83 tests JVM réussis, aucun échec.
- 1 parcours Compose instrumenté réussi. ADB n’exposait que `emulator-5554` ; `ro.kernel.qemu=1` et API 37 ont été vérifiés avant l’installation et l’exécution. Aucun téléphone physique n’a été ciblé.
- Les assertions Compose couvrent les bandeaux Jour, les interactions de détail, le temps d’écran, la configuration, les résultats de recherche, l’état sans données, ainsi que les vues Semaine et Mois. Les captures utilisent une base Room en mémoire et des données de test déterministes, jamais la base personnelle.
- `:app:testDebugUnitTest`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest` et `:app:compileDebugAndroidTestKotlin` réussis. APK debug : `app/build/outputs/apk/debug/app-debug.apk`.
- Captures réelles de l’application, en clair et sombre, sur l’émulateur 360 dp : [Jour clair](captures/LIFE06/day-light.png), [Jour sombre](captures/LIFE06/day-dark.png), [Jour sans données automatiques](captures/LIFE06/day-no-automatic-data.png), [détail lunaire](captures/LIFE06/moon-detail.png), [détail météo](captures/LIFE06/weather-detail.png), [détail temps d’écran](captures/LIFE06/screen-time-detail.png), [Semaine](captures/LIFE06/week-light.png), [Mois](captures/LIFE06/month-light.png), [paramètres](captures/LIFE06/settings-location.png), [recherche de ville](captures/LIFE06/city-search.png).

## Limites connues à surveiller

- Les transitions `SCREEN_INTERACTIVE` / `SCREEN_NON_INTERACTIVE` ne fournissent pas une collecte équivalente sur API 26–27 ; l’accès aux données d’utilisation Android est également soumis à l’autorisation spéciale de l’utilisateur.
- Les variables de probabilité de pluie et d’indice UV ne sont pas présentes dans la réponse historique Open-Meteo utilisée ; l’interface les présente comme indisponibles, sans les remplacer par zéro.
- Les captures de paramètres et de calendrier proviennent de fixtures de test sur émulateur. Elles vérifient le rendu de l’application mais ne constituent pas une recette avec des données météorologiques ou d’usage personnelles.
- Stefan a validé la recette LIFE06. Aucun appareil physique n’a été utilisé par Codex.

## Limites techniques

- Couverture API historique incomplète pour UV et probabilité de pluie.
- Disponibilité des transitions d’écran variable selon le fabricant, les restrictions de confidentialité et la rétention Android ; non disponible sous API 28.
- Le fournisseur météo peut limiter l’historique récent ou ne pas répondre ; les données existantes sont conservées.
- La compatibilité du traitement automatique avec des fournisseurs SAF distants dépend du fournisseur et n’est pas garantie par un connecteur dédié.
- La catégorie Temps d’écran reste dans « Vie numérique », conformément à l’arbitrage de Stefan ; le référentiel n’a pas été modifié.

## Surveillance après clôture

- Surveiller en utilisation réelle l’actualisation météo, la consolidation quotidienne de la veille et le respect de la localisation historique après les changements de ville.
- Surveiller l’actualisation et la consolidation quotidienne du temps d’écran, notamment l’accès UsageStats, les transitions disponibles selon la version Android et les restrictions des constructeurs.
