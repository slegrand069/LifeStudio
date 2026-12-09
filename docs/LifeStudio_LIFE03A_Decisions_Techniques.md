# LifeStudio — LIFE03A — Décisions techniques

État : clôturé le 9 décembre 2026 après validation intégrale, sans réserve, de la recette fonctionnelle et graphique sur Xiaomi par Stefan.

## Références et périmètre

- Mission : bilan quotidien UX05 uniquement. LIFE03B et les notes Markdown restent hors périmètre.
- Figma UX05 effectivement consulté : vues Daily Review Light et Dark, états de largeur 360 dp, formulaire avec clavier, choix de réponse, activité sélectionnée, mesure retirée, rappel et écrans de configuration. Le prototype UX05 a été parcouru pour les chemins questionnaire, configuration, activité/mesure et rappel.
- Les catégories, valeurs, emojis et mesures proviennent exclusivement du référentiel Room déjà présent. Les 4 questions et 12 activités initiales sont résolues par `seedKey`; les libellés/exemples des maquettes ne sont pas semés.
- Les arbitrages UX05 du prompt LIFE03A priment sur les mentions antérieures du MDD, notamment C6.2 concernant la création libre de questions et C6.5 concernant le sens de l’absence de réponse.

## Modèle Room effectif — version 6

Migration additive 5 → 6, sans réinitialisation ni suppression de ligne :

- `daily_reviews` : une ligne par date, créée même si le bilan est enregistré sans réponse ; cette ligne permet au rappel de savoir que la journée a été traitée.
- `daily_review_config` : catégorie, section (`QUESTION`/`ACTIVITY`), ordre et activation ; FK restrictive vers la catégorie et unicité de `categoryId` empêchant de proposer deux fois la même catégorie dans les deux sections.
- `events.reviewDate` + `events.reviewItemId` : provenance structurée des événements appartenant au bilan ; index unique `(reviewDate, reviewItemId)` empêche un doublon de réponse générée pour une catégorie donnée et une journée.
- Le schéma exporté est `app/schemas/com.studiostefan.lifestudio.core.data.AppDatabase/6.json`.

Le stockage effectif réutilise `events` comme réponses matérialisées et ajoute une table de configuration. Il n’introduit pas les tables conceptuelles `REVIEW_QUESTION`, `REVIEW_OPTION` ou `REVIEW_ANSWER` du MDD. Cette adaptation convient au besoin LIFE03A et à la projection calendrier, mais devra être prise en compte lors d’une future évolution du format de sauvegarde ou de la gestion avancée du questionnaire.

## Enregistrement, provenance et conservation

- L’enregistrement du bilan, des réponses et des événements générés s’effectue dans une transaction Room.
- Chaque réponse du bilan est un événement `source=REVIEW`, horodaté sans horaire, portant `reviewDate` et `reviewItemId`. Les UUID déjà créés sont conservés à la modification.
- Une suppression explicite de réponse ne supprime que l’événement portant ces deux marqueurs. Les événements manuels/importés/automatiques ne sont jamais modifiés ou supprimés par le bilan.
- Une réponse retirée de la configuration est désactivée, pas supprimée ; ses événements historiques restent conservés. Une catégorie désactivée n’est pas assimilée à une réponse retirée dans un ancien bilan.
- Les enregistrements successifs actualisent la même réponse et ne créent pas de doublon. Une erreur de validation ou d’écriture conserve le brouillon en mémoire.
- La configuration initiale est idempotente et ne crée aucune catégorie : quatre catégories de questions et douze activités sont appariées par les clés du seed déjà chargé.

## Événements indépendants et récurrences

- Les événements de la date sont obtenus via la projection calendrier commune, ce qui inclut les occurrences récurrentes et les événements multijours effectivement présents ce jour-là.
- Les événements `TODO`, `CANCELLED` et ceux possédant une provenance de bilan sont exclus des activités indépendantes réalisées.
- Les réponses sémantiques indépendantes sont affichées comme issues du calendrier. En cas de plusieurs valeurs distinctes, elles sont toutes conservées et présentées avec un avertissement ; elles ne sont ni fusionnées ni supprimées. Une valeur déjà présente ne peut pas être recopiée à l’identique par une réponse du bilan.
- Les mesures provenant d’événements indépendants restent en lecture seule. La somme est limitée aux durées et aux distances compatibles (`km`, `m`, `mi`) avec unité identique ; poids, température et autres mesures ne sont pas additionnés.
- L’événement généré par un bilan ne porte pas de règle de récurrence et ne modifie ni série ni exception.

## Configuration et brouillon

- Le brouillon du bilan est conservé dans le `CalendarViewModel` partagé lors de la navigation vers les paramètres et des recréations ordinaires de l’activité. Il n’est pas écrit sur disque avant la validation explicite du bouton Enregistrer.
- Les catégories ne peuvent apparaître qu’une fois entre Questions et Activités. La personnalisation active/désactive, ajoute et réordonne les catégories existantes.
- Le type de saisie est dérivé des valeurs et mesures de la catégorie ; la saisie décimale française est normalisée avant stockage. La durée reste en minutes entières, saisie par champs Heures et Minutes.
- Les réponses en cours sont préremplies depuis les événements du bilan. Les questions désactivées restent invisibles dans l’interface et leurs réponses historiques ne sont pas supprimées.

## Rappel local

- Les préférences (activation, heure, jours) sont conservées dans DataStore.
- Un `AlarmManager` local inexact programme le prochain créneau actif. Le receiver vérifie le jour sélectionné et l’absence de ligne `daily_reviews` avant d’afficher la notification ; le clic ouvre le bilan du jour.
- Le receiver de démarrage reprogramme la prochaine alarme sans rattraper les jours passés.
- Limite : `setAndAllowWhileIdle` est inexact ; le mode Doze et les restrictions propres au constructeur Android peuvent retarder une notification. Android 13+ demande l’autorisation `POST_NOTIFICATIONS`. Aucun service distant, GPS ou permission de localisation n’est utilisé.

## Tests et recette technique

- Tests JVM dédiés : agrégation des mesures compatibles, exclusions d’état/source, format H:MM et calcul du prochain rappel.
- Tests instrumentés : interaction Compose sélectionner/enregistrer ; Room mise à jour successive, identité de provenance et conservation d’un événement indépendant ; migration et navigation existantes.
- Le test initial idempotent des 4 + 12 catégories est ajouté à `DailyReviewConfigurationTest`.
- Contrôle visuel réel exécuté sur l’émulateur Pixel 8 Pro AVD, dimensions d’écran 448 dp de large, thèmes clair et sombre. Captures dans `app/build/reports/life03a/screenshots/` (artefacts de build, non suivis par Git).
- Aucun test, installation, désinstallation ou changement de données n’a visé le Xiaomi physique.

## Vérifications techniques avant recette Stefan

- Suite JVM : 47 tests réussis.
- Suite instrumentée : 27 tests réussis sur `Pixel_8_Pro(AVD) - 17`, dont l’initialisation idempotente de 4 questions et 12 activités et le choix explicite d’une valeur pour une activité multivaluée ; zéro échec et zéro test ignoré.
- `assembleDebug` et compilation des tests instrumentés : réussis ; APK debug produit.
- Capture réelle à 360 dp claire ; captures réelles claire et sombre à 448 dp. Le formulaire défile sous un bouton Enregistrer fixe et les zones système restent visibles.
- La recette fonctionnelle et graphique sur Xiaomi a été validée intégralement par Stefan. Aucune action automatisée ni installation n’a visé l’appareil physique.

## Clôture

- Version applicative : `0.5.0` (`versionCode` 5).
- Tag local : `0.5.0`.
- Commit : `feat: LIFE03A - Daily review and configurable questionnaire`.
- Aucun push ; LIFE03B n’est pas commencé.
