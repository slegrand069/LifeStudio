# LIFE08A — Rapport pour Stefan et Gepetto

## Résultat

| Référence | Intervention |
|---|---|
| ANO-0016 | Le bilan enregistrait l’unité de durée dans `numericUnit`. La réouverture la transmettait au validateur avec les heures et minutes. L’écriture du bilan sépare désormais les mesures numériques et les durées. La réouverture et la duplication ignorent uniquement l’unité redondante des anciennes durées sans valeur numérique. Les données existantes restent intactes jusqu’à une modification explicite. Les contrôles de conflit restent actifs. |
| ANO-0017 | Le menu FAB reçoit une largeur de 196 dp, un fond teinté avec la couleur primaire, une élévation de 12 dp et des lignes tactiles d’au moins 48 dp. Les trois actions restent disponibles. La zone de navigation Android est réservée. |
| ANO-0022 | Le tri quotidien utilisait l’heure de début enregistrée pour tous les jours. Le segment reporté commence désormais à 00:00 pour son affichage et son tri. Les jours intermédiaires sont pris en compte. Les heures enregistrées et la fiche détaillée restent inchangées. Les règles hebdomadaires, mensuelles et de regroupement sans horaire sont conservées. |
| EVO-0006 | La liste des activités disponibles utilise la collation française sur le libellé, accents compris et casse ignorée. |
| EVO-0007 | Le même tri s’applique aux catégories proposées dans l’ajout de questions. Les listes configurées gardent leur ordre. La limite d’affichage de 100 résultats a été retirée. |

## Audit des événements

L’inventaire technique automatisé de la compétence d’analyse n’a pas pu être exécuté avec l’interpréteur Python disponible. L’examen a utilisé les fichiers sources et le catalogue suivis par Git. Le tableau du catalogue est généré directement depuis le JSON embarqué.

La création et l’édition passent par `EventInputValidator`. Les mesures entières, décimales et durées ont des validations distinctes. Les valeurs sémantiques sont référencées par `valueId` et restent indépendantes de la mesure. La saisie générique exige une unité lorsqu’une valeur est fournie. Les catégories multivaluées demandent un choix explicite dans le bilan. Les événements récurrents sont projetés depuis une règle et des exceptions à masque de champs. Les changements de portée passent par le dépôt. La réouverture et les deux parcours de duplication utilisent la même conversion de durée historique.

Les tests ajoutés couvrent la réouverture de durées historiques, la conservation des unités numériques, les segments de nuit et une occurrence déplacée, ainsi que la collation. Un test Room instrumenté couvre les enregistrements répétés du bilan et le rejet d’une mesure incompatible. La fiche conserve les dates et heures d’origine. Les tests existants couvrent également les règles de récurrence, les priorités mensuelles et les événements sans horaire.

## EVO-0005 — Audit préparatoire

Le [tableau exhaustif du référentiel initial](LifeStudio_LIFE08A_EVO0005_Tableau.md) contient les 311 catégories de 22 familles, les choix sémantiques et les 86 mesures déclarées. Les exemples sont illustratifs et les unités proviennent du JSON. Le script `tools/life08a-audit.ps1` régénère le tableau.

### Modèle et affichage actuel

`CategoryEntity` fournit `measureType`, `measureUnit` et `measureRequired`. `CategoryValueEntity` contient le libellé sémantique et l’emoji. `EventEntity` porte le titre libre, un `valueId`, un `numericValue` textuel, un `numericUnit`, un `measurementType` et des `durationMinutes` entières. Une mesure et une valeur sémantique peuvent coexister. Les champs d’exception récurrente reproduisent ces propriétés.

La vue Jour affiche le titre, avec une exception existante pour le temps d’écran automatique. La fiche affiche les durées en H:MM et les nombres avec leur unité. Le formulaire utilise les métadonnées de catégorie. Le bilan affiche des champs heures/minutes ou numériques et agrège certains événements indépendants selon `DailyReviewRules`. La saisie numérique est normalisée avec un point à l’enregistrement. Le référentiel ne définit pas de liste de mesures simultanées par catégorie. Plusieurs valeurs d’une catégorie représentent des choix alternatifs.

Les catégories personnalisées sont créées dans Room et peuvent être absentes du JSON. Le formulaire de création rapide ne leur attribue pas de mesure prédéfinie. Le formulaire d’événement permet alors une valeur numérique générique avec unité saisie. Les catégories personnelles et leurs valeurs réelles ne sont pas inventoriées ici, faute d’accès aux données personnelles. Le rendu futur peut exploiter les métadonnées présentes en base et le contenu de l’événement.

### Sources automatiques complémentaires

| Information attendue | Famille ou source | Champ | Type et unité | Format actuel et proposition |
|---|---|---|---|---|
| Temps d’écran | Vie numérique, événement automatique | `durationMinutes` | Entier, min | Déjà ajouté au titre en HhMM. Conserver ce rendu sans doublon. |
| Température | Météo Open-Meteo | `temperatureMin`, `temperatureMax` | Réel, °C | Bandeau min–max en degrés, détail en °C. Conserver les deux bornes ensemble. |
| Vent | Météo Open-Meteo | `windDirection`, `windSpeedMax`, `windGustsMax` | Réels, degrés pour la direction, km/h pour les vitesses | Direction en points cardinaux, vitesse maximale dans le bandeau, rafales en détail. |
| Précipitations | Météo Open-Meteo | `precipitationSum`, `precipitationProbabilityMax` | Réels, mm et % | Détail en mm et pourcentage entier. Probabilité indisponible pour l’historique utilisé. |
| Indice UV | Météo Open-Meteo | `uvIndexMax` | Réel, indice | Nombre décimal en détail, indisponible pour l’historique utilisé. |
| Ensoleillement | Météo Open-Meteo | `sunshineSeconds` | Réel, secondes | Bandeau et détail en HhMM. |
| État météo | Météo Open-Meteo | `weatherCode` | Code entier | Conditions et emoji selon `WeatherPresentation`, rapprochement avec certaines catégories météo du catalogue. |
| Soleil | Calcul astronomique | `sunrise`, `sunset` | Instants | Heures locales dans le bandeau. Calcul à la demande. |
| Lune | Calcul astronomique | `phaseIndex`, `illuminationPercent`, `moonrise`, `moonset` | Énumération, %, instants | Phase en emoji et libellé, illumination en %, heures locales en détail. Le coucher peut appartenir au lendemain. |

Ces données météo et astronomiques sont affichées dans des bandeaux ou détails spécifiques. Les mesures de `daily_weather` et les résultats astronomiques ne sont pas des champs supplémentaires de chaque événement du catalogue.

### Proposition et arbitrages

Un formateur générique pourrait recevoir l’événement, sa catégorie et sa valeur sémantique. Il choisirait la durée à partir de `durationMinutes`, le nombre et son unité à partir de `numericValue` et `numericUnit`, et la signification depuis `valueId`. Les métadonnées de catégorie aideraient à interpréter et valider le type. Le formatage français des décimales et des durées serait partagé. Une absence de valeur ne produirait aucun suffixe. Les bandeaux automatiques garderaient leurs formateurs propres. Aucun affichage supplémentaire n’est implémenté dans LIFE08A.

Stefan et Gepetto doivent décider si les valeurs sémantiques accompagnent systématiquement le titre, si le titre personnalisé doit être préservé sans répétition, et comment présenter plusieurs mesures simultanées dans une évolution future du modèle. La priorité, la troncature et l’accessibilité des suffixes longs restent à définir. Aucun schéma supplémentaire n’est introduit ici.

## Vérifications et statut

88 tests JVM réussis, sans échec ni test ignoré. `testDebugUnitTest`, `assembleDebug` et `assembleDebugAndroidTest` réussis. APK debug dans `app/build/outputs/apk/debug/app-debug.apk`. Aucun référentiel, schéma ou fichier de données personnelles modifié. Aucun commit, tag ou push réalisé.

Les tests instrumentés et captures restent à confirmer sur l’AVD. Le service Android de gestion des paquets a initialement renvoyé une erreur Broken pipe sur `emulator-5554`, AVD Pixel_8_Pro, marqueur `ro.kernel.qemu=1`, API 37. Le Xiaomi n’a reçu aucune commande.

Un second AVD indépendant, créé avec un disque neuf, est resté hors ligne pendant la tentative de démarrage. Aucun APK n’a été installé et aucun test instrumenté n’a été exécuté. Les captures réelles clair et sombre ne sont donc pas disponibles. Le test de capture `Life08AFabTest` et les tests Room ont été compilés.

**Statut provisoire NO GO pour LIFE08B**, en attente des captures réelles et de la vérification instrumentée. LIFE08A ne clôture pas LIFE08.
