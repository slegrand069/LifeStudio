# LifeStudio — Modèle et dictionnaire de données V0.1

**Date :** 6 décembre 2026  
**Statut :** accepté comme référence de conception ; LIFE01 clôturé après validation fonctionnelle et graphique. Les décisions D01 à D15 restent traitées progressivement dans les lots concernés.  
**Référence :** LifeStudio_Cadrage_V1.0.md.

Le cadrage fonctionnel est validé ; le présent modèle est accepté comme référence de conception. Les décisions D01 à D15 restent ouvertes et seront traitées progressivement dans les lots concernés. Les détails techniques non encore arbitrés ne doivent pas être considérés comme décisions définitives.

## 1. Principes

- Android natif, stockage Room, référentiel local mono-utilisateur.
- Identifiants UUID indépendants des libellés, pour la portabilité des sauvegardes. Identifiants système prédéfinis stables.
- Un événement logique n'est pas dupliqué pour chaque jour de présence ni pour chaque occurrence récurrente.
- Les emojis sont dérivés des valeurs de catégories, non copiés dans chaque événement.
- Séparation entre données importées, enrichissements locaux et données calculées.
- Les données numériques restent numériques ; ne jamais déduire une mesure d'un titre formaté.
- Les données métier et préférences sont exportables en JSON versionné ; données lunaires calculées à la demande.

### Conventions proposées

| Type logique | Représentation |
|---|---|
| UUID | TEXT canonique, non vide |
| DATE | TEXT ISO 8601 YYYY-MM-DD (LocalDate) |
| TIME | TEXT HH:mm[:ss] (LocalTime) |
| INSTANT | INTEGER millisecondes UTC |
| ZONE | TEXT identifiant IANA (ex. Europe/Paris) |
| BOOL | INTEGER 0/1 |
| ENUM | TEXT, codes stables indépendants de la langue |
| DECIMAL | REAL, nombre fini ; validation par domaine |
| TEXT | Chaîne UTF-8 ; limites de longueur à définir |
| DURATION | INTEGER, secondes pour les données d'usage, minutes pour les saisies si unité explicitée |

Dans les tables ci-dessous : O = obligatoire, F = facultatif. PK = clé primaire, FK = clé étrangère, UQ = unicité, IDX = index. Les contraintes métier traversant plusieurs tables sont à garantir dans une transaction et par validation applicative, pas uniquement par annotation Room.

## 2. Vue d'ensemble du modèle logique

```mermaid
erDiagram
    FAMILY ||--o{ CATEGORY : regroupe
    CATEGORY ||--|{ CATEGORY_VALUE : autorise
    CATEGORY_VALUE ||--o{ EVENT : represente
    EVENT ||--o| RECURRENCE : suit
    EVENT ||--o{ OCCURRENCE_EXCEPTION : possede
    EVENT ||--o{ EVENT_MEASURE : mesure
    CALENDAR_SOURCE ||--o{ IMPORTED_EVENT : fournit
    EVENT ||--o| IMPORTED_EVENT : origine
    CALENDAR_SOURCE ||--o{ IMPORT_IGNORE : ignore
    CATEGORY_VALUE ||--o{ IMPORT_RULE : cible
    IMPORT_RULE ||--|{ IMPORT_KEYWORD : contient
    DAILY_REVIEW ||--o{ REVIEW_ANSWER : contient
    REVIEW_QUESTION ||--o{ REVIEW_ANSWER : definit
    REVIEW_QUESTION ||--o{ REVIEW_OPTION : propose
    CATEGORY_VALUE ||--o{ REVIEW_OPTION : produit
    REVIEW_ANSWER ||--o| EVENT : genere
    WEATHER_DAY ||--o| EVENT : represente
    SCREEN_DAY ||--o{ SCREEN_APP : detaille
    SCREEN_DAY ||--o| EVENT : represente
    CATEGORY ||--o{ VALUE_THRESHOLD : configure
    CATEGORY_VALUE ||--o{ VALUE_THRESHOLD : associe
```

Les liens entre sources et événements représentent une possibilité de projection persistée. Une vue de lecture unifiée peut aussi construire les entrées météo/temps d'écran à partir des enregistrements sources, sans événement physique redondant. Ce choix devra être arrêté avant le schéma Room. La Lune n'a pas d'entité événement persistée par défaut. Les notes sont indépendantes des événements et liées uniquement à une date.

## 3. Référentiel des catégories (C2)

### FAMILY — Famille

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| name | TEXT | O | Non vide ; unicité normalisée proposée |
| systemCode | TEXT | F | UQ ; identifie une famille système |
| sortOrder | INTEGER | O | Ordre configurable proposé |

### CATEGORY — Catégorie

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| familyId | UUID | O | FK FAMILY ; famille « Autre » proposée |
| name | TEXT | O | Non vide ; UQ(familyId, nom normalisé) proposée |
| systemCode | TEXT | F | UQ ; non nul pour catégorie système |
| sortOrder | INTEGER | O | Ordre global, non négatif |
| showWeekly | BOOL | O | Défaut true proposé |
| showMonthly | BOOL | O | Défaut true proposé |

Pas de suppression ni archivage en V1. Les familles système et les valeurs nécessaires aux sources automatiques doivent être préservées. Les attributs système modifiables (nom, emoji, ordre, visibilité) restent à confirmer. Une catégorie « Autre » est prévue ; une catégorie technique « Événement importé » est distincte afin de permettre le reclassement.

### CATEGORY_VALUE — Valeur autorisée

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| categoryId | UUID | O | FK CATEGORY, IDX |
| label | TEXT | O | Signification stable (ex. Bonne journée) |
| emoji | TEXT | O | Une séquence emoji Unicode complète, pas un seul caractère UTF-16 |
| systemCode | TEXT | F | UQ ; stable pour valeurs automatiques |
| sortOrder | INTEGER | O | Ordre dans la catégorie |

Une catégorie possède au moins une valeur. Une valeur appartient à exactement une catégorie. Un événement référence une valeur et en déduit la catégorie ; éviter la redondance categoryId dans EVENT (ou imposer FK composite). Le changement d'emoji est rétroactif ; changement du sens ou retrait d'une valeur utilisée à arbitrer. Proposition V1 : pas de suppression de valeur utilisée ou système. Une valeur supplémentaire dans une catégorie peut être créée depuis les paramètres.

### CATEGORY_RECENT — Historique des sélections

| Champ | Type | O/F | Règle |
|---|---|---|---|
| categoryId | UUID | O | PK/FK CATEGORY |
| lastUsedAt | INSTANT | O | Mise à jour après saisie réussie |

Nombre de catégories récentes et comportement des sélections automatiques à préciser. Proposition : compter les sélections manuelles uniquement.

## 4. Événements et récurrences (C3, C5)

### EVENT — Événement logique / tâche / série

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| title | TEXT | O | Non vide après trim |
| startDate | DATE | O | IDX |
| endDate | DATE | F | >= startDate ; absent = un jour |
| startTime | TIME | F | Absent = sans horaire |
| endTime | TIME | F | Nécessite startTime ; cohérence temporelle |
| timeZone | ZONE | F | Nécessaire pour événement horaire à fuseau explicite |
| categoryValueId | UUID | O | FK CATEGORY_VALUE, IDX |
| description | TEXT | F | Description locale, libre |
| source | ENUM | O | MANUAL, REVIEW, CALENDAR, WEATHER, SCREEN_TIME |
| taskStatus | ENUM | F | TODO, DONE, CANCELLED ; null = événement |
| numericValue | DECIMAL | F | Mesure principale ; liée à numericUnit |
| numericUnit | TEXT | F | Code d'unité stable ; liée à numericValue |
| createdAt | INSTANT | O | Date technique |
| updatedAt | INSTANT | O | >= createdAt |

La source LUNAR est proposée dans le modèle de lecture, pas dans les lignes EVENT persistées. Une entrée importée conserve son titre et ses dates sources ; sa description personnelle est séparée de la description d'origine. Une tâche non récurrente possède son état dans EVENT. Les états des tâches récurrentes sont individualisés via les exceptions (proposition), pour éviter que terminer une tâche ne termine toute la série.

**Convention proposée :** dates de début/fin inclusives dans LifeStudio. Convertir les fins exclusives des événements calendaires importés (notamment toute la journée) ; conserver aussi les dates/instants originaux. Les événements horaires finissant exactement à minuit ne doivent pas apparaître artificiellement le lendemain si aucun temps n'y est occupé ; à valider. Pour une entrée multijour, la vue quotidienne indique les heures de bord uniquement aux dates concernées (présentation à arbitrer).

### EVENT_MEASURE — Mesures complémentaires (extension de C3.6)

| Champ | Type | O/F | Règle |
|---|---|---|---|
| eventId | UUID | O | FK EVENT |
| measureCode | TEXT | O | Code stable ; PK composite (eventId, measureCode) |
| value | DECIMAL | O | Nombre fini |
| unit | TEXT | O | Code stable |

Proposition : réserver cette table aux événements génériques qui nécessitent plusieurs mesures ; ne pas recopier des mesures déjà stockées dans WEATHER_DAY/SCREEN_DAY. Éviter la double source de vérité avec numericValue. On peut remplacer les deux champs de mesure principale d'EVENT par cette table seule avant implémentation ; arbitrage ouvert.

### RECURRENCE — Règle de série

| Champ | Type | O/F | Règle |
|---|---|---|---|
| eventId | UUID | O | PK/FK EVENT |
| ruleText | TEXT | O | Règle RRULE compatible iCalendar proposée |
| origin | ENUM | O | MANUAL ou IMPORTED |
| untilDate | DATE | F | Fin inclusive côté saisie manuelle ; dérivée de la règle |
| originalRDate | TEXT | F | Dates additionnelles source, si disponibles |
| originalExDate | TEXT | F | Exclusions source, si disponibles |

Ne pas maintenir deux fins divergentes : untilDate est un champ dérivé ou doit être généré à partir d'une représentation unique. V1 manuel : fréquence DAILY/WEEKLY/MONTHLY/YEARLY, intervalle 1, fin facultative. Pas de matérialisation illimitée. Générer les occurrences sur la fenêtre de consultation en incluant les événements multijours qui la chevauchent. Règles de fin de mois (31) et 29 février à arbitrer : proposition compatible RRULE, ignorer les dates inexistantes plutôt que décaler silencieusement. Règles importées conservées sans réduction ; moteur et exceptions à qualifier.

### OCCURRENCE_EXCEPTION — Exception / état d'occurrence

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| seriesEventId | UUID | O | FK EVENT |
| originalOccurrenceKey | TEXT | O | Identifie le départ d'origine, non la date déplacée |
| kind | ENUM | O | OVERRIDE, CANCELLED |
| replacementEventId | UUID | F | FK EVENT ; obligatoire si OVERRIDE |
| origin | ENUM | O | LOCAL ou IMPORTED |

UQ(seriesEventId, originalOccurrenceKey, origin) proposée. Clé canonique : date seule pour toute la journée, instant d'origine pour horaire avec fuseau ; conventions à valider. Une occurrence déplacée garde sa clé d'origine. L'événement de remplacement ne peut appartenir à deux exceptions ni être une série. Exclure les remplacements du parcours autonome pour éviter double affichage. Supprimer une série doit traiter ses exceptions. Priorité des exceptions locales/importées et devenir des exceptions après modification globale à arbitrer.

## 5. Import des calendriers (C7)

### CALENDAR_SOURCE — Calendrier sélectionnable

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK interne |
| providerCalendarKey | TEXT | O | Identité externe, à qualifier |
| accountType | TEXT | F | Information de rattachement source |
| accountName | TEXT | F | Information locale ; donnée personnelle |
| displayName | TEXT | O | Libellé de présentation |
| enabled | BOOL | O | Calendrier sélectionné |

Les identifiants locaux du Provider peuvent changer après restauration/réinstallation. Ne pas les traiter comme stables entre appareils sans qualification. Prévoir réassociation explicite si nécessaire.

### IMPORTED_EVENT — Données d'origine

| Champ | Type | O/F | Règle |
|---|---|---|---|
| eventId | UUID | O | PK/FK EVENT |
| calendarSourceId | UUID | O | FK CALENDAR_SOURCE |
| externalEventKey | TEXT | O | Identité logique source qualifiée |
| externalOccurrenceKey | TEXT | F | Identifiant d'origine d'une exception |
| originalTitle | TEXT | F | Valeur source exacte, même vide |
| originalDescription | TEXT | F | Description source en lecture seule |
| originalStart | INSTANT | O | Valeur source |
| originalEnd | INSTANT | F | Valeur source |
| originalDuration | TEXT | F | Durée source, si disponible |
| allDay | BOOL | O | Sémantique journée entière |
| originalZone | ZONE | F | Fuseau source |
| originalEndZone | ZONE | F | Fuseau de fin source si disponible |
| sourceFingerprint | TEXT | F | Détection des modifications, format à choisir |
| categoryOverridden | BOOL | O | Protection du reclassement manuel |
| lastImportedAt | INSTANT | O | Dernière lecture réussie |

Unicité sur identité source canonique calendrier/événement/occurrence (ne pas compter sur UNIQUE avec NULL pour les séries). Les titres absents à la source doivent recevoir un libellé de présentation de secours (à valider). Source originale et projection EVENT sont modifiées atomiquement ; aucune écriture Android Calendar. Conservation des enrichissements à la réimportation. Politique de reclassification des entrées non corrigées lors d'une modification de règle à arbitrer. Absence d'une entrée dans une requête ne prouve pas sa suppression ; conservation locale conformément à C7.9.

### IMPORT_IGNORE — Suppression locale persistante

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| calendarSourceId | UUID | O | FK CALENDAR_SOURCE |
| externalEventKey | TEXT | O | Référence source |
| externalOccurrenceKey | TEXT | F | Occurrence précise le cas échéant |
| ignoredAt | INSTANT | O | Date de suppression locale |

Même identité canonique que IMPORTED_EVENT. L'enregistrement d'ignorance et la suppression doivent être atomiques. Suppression de série vs occurrence et possibilité d'annuler l'ignorance à arbitrer. Inclure ces références dans les sauvegardes.

### IMPORT_RULE et IMPORT_KEYWORD — Catégorisation

| Table | Champ | Type | O/F | Règle |
|---|---|---|---|---|
| IMPORT_RULE | id | UUID | O | PK |
| IMPORT_RULE | targetValueId | UUID | O | FK CATEGORY_VALUE |
| IMPORT_RULE | priority | INTEGER | O | Ordre total configurable |
| IMPORT_RULE | enabled | BOOL | O | Activation proposée |
| IMPORT_KEYWORD | id | UUID | O | PK |
| IMPORT_KEYWORD | ruleId | UUID | O | FK IMPORT_RULE, IDX |
| IMPORT_KEYWORD | keyword | TEXT | O | Non vide |

Au moins un mot-clé par règle. Correspondance OR après normalisation des accents et de la casse. Ne pas imposer une correspondance sous-chaîne non arbitrée. La règle pointe vers une valeur précise, ce qui résout la catégorisation des catégories à plusieurs emojis ; le choix de cette valeur doit être prévu dans l'UI. Priorité sans égalité, première correspondance gagnante. Fallback vers valeur système import générique. Création d'une règle après correction sur confirmation seulement.

### IMPORT_RUN — Résumé d'import

Proposition : conserver le dernier résultat seulement (pas d'historique complet requis).

| Champ | Type | O/F | Règle |
|---|---|---|---|
| startedAt / finishedAt | INSTANT | O/F | Début et fin |
| trigger | ENUM | O | MANUAL, ON_OPEN |
| result | ENUM | O | SUCCESS, PARTIAL, FAILURE |
| inserted / updated / unchanged / ignored | INTEGER | O | Compteurs >= 0 |
| categorized / uncategorized / errors | INTEGER | O | Compteurs >= 0, axes distincts |
| errorSummary | TEXT | F | Message sans secrets |

Périmètre et comptage des séries/occurrences à définir. Import relançable et idempotent. Aucun événement existant ne doit disparaître sur erreur ou révocation de permission.

## 6. Bilan quotidien (C6)

### REVIEW_QUESTION — Question prédéfinie

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK stable |
| systemCode | TEXT | O | UQ, code stable |
| label | TEXT | O | Texte de question |
| type | ENUM | O | SINGLE, MULTIPLE, NUMERIC |
| enabled | BOOL | O | Activation configurable |
| sortOrder | INTEGER | O | Ordre configurable |
| numericUnit | TEXT | F | Pour NUMERIC |
| numericTargetValueId | UUID | F | FK CATEGORY_VALUE si NUMERIC |

Les questions ne sont ni créées ni supprimées librement en V1. Pour une question numérique, la valeur cible unique est une proposition ; un choix de seuils spécifique au bilan n'a pas été validé. Prévoir validations de plage et unité selon question.

### REVIEW_OPTION — Réponse autorisée

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| questionId | UUID | O | FK REVIEW_QUESTION |
| targetValueId | UUID | O | FK CATEGORY_VALUE |
| label | TEXT | O | Libellé de réponse |
| eventTitle | TEXT | O | Titre généré |
| sortOrder | INTEGER | O | Ordre |

La réponse conserve une identité stable et l'emoji courant de la valeur. Exemples : qualité journée, humeur, forme, sommeil subjectif, activités (voir cadrage). Durée de sommeil manuelle est un exemple de question numérique à confirmer.

### DAILY_REVIEW — Bilan

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| date | DATE | O | UQ, date du bilan |
| createdAt | INSTANT | O | Création |
| updatedAt | INSTANT | O | Modification |

Un bilan par jour. Définir si enregistrer un bilan vide signifie « bilan effectué » pour la notification (à arbitrer). Proposition : aucune réponse = aucun événement ; possibilité de marquer explicitement le bilan effectué si souhaité.

### REVIEW_ANSWER — Réponse individuelle

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| reviewId | UUID | O | FK DAILY_REVIEW |
| questionId | UUID | O | FK REVIEW_QUESTION |
| optionId | UUID | F | FK REVIEW_OPTION pour SINGLE/MULTIPLE |
| numericValue | DECIMAL | F | Pour NUMERIC |
| generatedEventId | UUID | F | FK EVENT, UQ si renseigné |
| existingEventId | UUID | F | FK EVENT, éventuel lien activité préexistante |

SINGLE : une réponse max par question/bilan. MULTIPLE : une par option. NUMERIC : une valeur max. Option doit appartenir à la question. Un événement REVIEW sans horaire par réponse, sauf activité déjà existante. Proposition : en cas de présélection, référencer l'activité externe sans en prendre la propriété ; décocher une activité ne supprime que l'éventuel événement généré par le bilan. Définir le comportement si l'événement lié est supprimé ou si un événement REVIEW est modifié directement depuis sa fiche. Enregistrement du bilan et des entrées dérivées dans une seule transaction. Garder les anciennes réponses à une question désactivée (proposition). Réouverture rétroactive préremplie.

## 7. Notes Markdown (C9)

### DAILY_NOTE

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | PK, immuable |
| markdown | TEXT | O | Source Markdown UTF-8 non vide |
| createdAt | INSTANT | O | Création |
| updatedAt | INSTANT | O | Modification |

Une note par jour. Enregistrement explicite, sauf action de case à cocher en lecture qui modifie le marqueur Markdown ciblé. Ne jamais modifier les autres éléments du texte. Suppression d'une note vide à l'enregistrement. Pas d'images ni pièces jointes V1. V2 : prévoir NOTE_IMAGE (UUID, date FK, chemin relatif, MIME, taille, hash), sans créer de table vide obligatoire en V1. Les liens images seront portables dans la future archive ZIP. Aucune migration effective anticipée avant validation V2.

## 8. Sources météo, temps d'écran, Lune (C8)

### LOCATION — Localité

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| displayName | TEXT | O | Ville et éventuellement pays/région |
| latitude | DECIMAL | O | -90 à 90 |
| longitude | DECIMAL | O | -180 à 180 |
| zoneId | ZONE | O | Fuseau de la localité |

### DAY_LOCATION — Surcharge journalière

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | PK |
| locationId | UUID | O | FK LOCATION |

Localité par défaut dans les paramètres. Proposition : conserver la localité des données historiques déjà enregistrées, même si la ville par défaut change ; remplacement explicite seulement. Déterminer le comportement d'un jour sans donnée après changement de ville et le fuseau de rattachement des données météo.

### WEATHER_DAY — Météo quotidienne

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | PK proposée : une météo retenue par jour |
| locationId | UUID | O | FK LOCATION |
| providerCode | TEXT | O | Source stable |
| weatherCode | TEXT | F | Code brut du fournisseur |
| kind | ENUM | O | FORECAST, HISTORICAL ; précision du jour courant à définir |
| tempMinC / tempMaxC | DECIMAL | F | °C ; min <= max si présents |
| precipitationMm | DECIMAL | F | >= 0 |
| windMaxKmh | DECIMAL | F | >= 0 |
| sunrise / sunset | INSTANT | F | Instants localisables |
| fetchedAt | INSTANT | O | Dernière récupération |

Aucune valeur manquante remplacée par zéro. Mapping code météo → valeur de catégorie système à établir. Pour le stockage, données sources distinctes de la présentation ; si projection EVENT persistée, lien unique par date, actualisé atomiquement. Sinon projection dynamique. Conservation historique ; remplacement de prévision seulement après récupération réussie. Couverture et délai de consolidation à qualifier.

### SCREEN_DAY — Usage quotidien des applications

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | PK |
| zoneId | ZONE | O | Fuseau utilisé au calcul |
| totalSeconds | INTEGER | O | >= 0 ; définition du total à qualifier |
| fetchedAt | INSTANT | O | Date de mesure/import |
| completeness | ENUM | O | PARTIAL, COMPLETE, UNKNOWN (proposition) |

### SCREEN_APP — Détail par application

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | FK SCREEN_DAY |
| packageName | TEXT | O | PK composite (date, packageName) |
| displayName | TEXT | F | Nom mémorisé pour historique |
| foregroundSeconds | INTEGER | O | >= 0 |

Distinguer durée d'usage en premier plan et écran réellement allumé ; plusieurs applications simultanées peuvent affecter l'agrégation. Ne pas affirmer l'équivalence avec le compteur Xiaomi avant qualification. Utiliser une méthode stable, documentée, et conserver les jours complets déjà acquis. Aucune ligne si permission/donnée indisponible ; zéro seulement s'il est établi. Remplacer le détail d'un jour en transaction. Pas de stockage d'icônes d'applications en V1 proposé.

### VALUE_THRESHOLD — Seuils personnalisés

| Champ | Type | O/F | Règle |
|---|---|---|---|
| id | UUID | O | PK |
| categoryId | UUID | O | FK CATEGORY |
| valueId | UUID | O | FK CATEGORY_VALUE de la même catégorie |
| lowerInclusive | DECIMAL | O | Borne inférieure |
| unit | TEXT | O | Unité homogène par catégorie |

Proposition : bornes inférieures ordonnées, première = 0 pour les durées, intervalles sans trou ni chevauchement, dernière sans borne haute. Choisir la plus grande borne <= valeur. V1 uniquement temps d'écran ; valeurs/seuils initiaux à valider. Les changements de seuils recalculent la représentation de l'historique (à confirmer, distinct de C2.5 changement d'emoji).

### LUNAR_DAY — Objet calculé, non persisté

| Champ | Type | O/F | Règle |
|---|---|---|---|
| date | DATE | O | Date locale de consultation |
| phaseCode | ENUM | O | NEW, WAXING_CRESCENT, FIRST_QUARTER, WAXING_GIBBOUS, FULL, WANING_GIBBOUS, LAST_QUARTER, WANING_CRESCENT |
| illuminationPercent | DECIMAL | O | 0 à 100 |
| lunarAgeDays | DECIMAL | O | Âge depuis dernière nouvelle Lune |
| nextMajorPhases | liste | O | Type et instant des prochaines phases |
| moonrise / moonset | INSTANT | F | Si calcul disponible et phénomène présent ce jour |

Pas d'événements lunaires en base ni dans les sauvegardes. Projection vers une catégorie/valeur système stable avec identifiant de lecture déterministe. Calcul local, dépend de la localité pour lever/coucher et du fuseau pour les dates. Pour l'option quatre phases, utiliser les dates locales des instants astronomiques exacts, pas seulement une classification par âge. Instant d'évaluation de la phase quotidienne (midi local proposé) à confirmer. Les événements principaux peuvent tomber en dehors du jour sélectionné selon le fuseau. Bibliothèque à qualifier et précision à documenter.

## 9. Paramètres et sauvegarde (C4, C6–C10)

Proposition : ensemble de préférences typées, stockées en Room ou dans un stockage de préférences exportable. Une instance par installation ; inclure les valeurs métier dans la sauvegarde, sans sauvegarder les autorisations du système ni les URI non portables comme si elles étaient réutilisables.

| Clé logique | Type | Défaut proposé / règle |
|---|---|---|
| lastView | ENUM | DAY ; WEEK, MONTH possibles |
| reviewReminderEnabled | BOOL | false avant configuration |
| reviewReminderTime | TIME | 21:30 (illustratif) |
| reviewReminderDays | ensemble 1–7 | Tous les jours ; lundi=1 |
| calendarImportEnabled | BOOL | false avant permission/sélection |
| calendarImportStart | DATE | À choisir |
| calendarImportEnd | DATE? | Facultatif |
| weatherEnabled | BOOL | false avant choix ville |
| defaultLocationId | UUID? | FK LOCATION |
| screenTimeEnabled | BOOL | false avant permission |
| lunarEnabled | BOOL | À confirmer |
| lunarMajorOnly | BOOL | false proposé |
| backupAutoEnabled | BOOL | false avant emplacement autorisé |
| backupFrequency | ENUM | DAILY ou WEEKLY ; DAILY proposé |
| backupRetentionCount | INTEGER | 7 ; minimum 1 proposé |
| backupDestinationUri | TEXT? | Référence locale, à reconfigurer après restauration si nécessaire |
| backupScheduleTime / Day | TIME / ENUM? | À arbitrer (heure, jour hebdomadaire) |
| lastBackupAt | INSTANT? | Date du dernier résultat |
| lastBackupResult | ENUM? | SUCCESS, FAILURE |
| lastBackupSizeBytes | INTEGER? | Facultatif, >= 0 |

Les paramètres spécifiques sont complétés par les tables de catégories, règles, questions et calendriers. La dernière date de référence n'est pas restaurée au démarrage (C4.9). Ne pas confondre historique des sauvegardes et liste des fichiers à purger : distinguer clairement fichiers automatiques, manuels et de sécurité ; jamais de purge par simple motif de nom risquant de supprimer une sauvegarde manuelle.

## 10. Modèle de lecture des calendriers

Objet non persistant `CalendarEntryView` proposé : identifiant logique, date d'affichage, titre, catégorie/valeur, emoji courant, source, heure(s) affichable(s), état de tâche, référence détail, mesure(s), provenance et indicateurs.

Construction :
1. Sélection des événements ordinaires chevauchant la période ; calcul des occurrences récurrentes et application des exceptions.
2. Projection multijour sur chaque date concernée.
3. Ajout des entrées automatiques météo, temps d'écran et Lune sans doublon avec d'éventuelles projections persistées.
4. Jointure catégorie/valeur courante ; ajout de l'indicateur de note par date, indépendamment du nombre d'emojis.
5. Jour : exhaustif, sans horaire puis horaires chronologiques. Proposition de départage stable par priorité de catégorie, titre et identifiant.
6. Semaine : filtre showWeekly, sept colonnes, état de tâche, détails au clic, sans limite de six.
7. Mois : filtre showMonthly, sélection des six entrées selon ordre de catégorie (départage stable à valider), aucun clic sur emoji, date et note cliquables.

Les calculs de récurrence sont bornés par fenêtre de consultation, jamais par limite arbitraire globale sur les dates de saisie. Prévoir requêtes indexées sur dates et identités source.

## 11. Sauvegarde JSON proposée (C10)

Exemple de structure, non format contractuel figé :

```json
{
  "format": "LifeStudio",
  "formatVersion": 1,
  "appVersion": "1.0.0",
  "createdAt": "2026-12-30T22:00:00Z",
  "payload": {
    "families": [], "categories": [], "categoryValues": [],
    "categoryRecents": [], "events": [], "recurrences": [],
    "occurrenceExceptions": [], "eventMeasures": [],
    "calendarSources": [], "importedEvents": [], "importIgnores": [],
    "importRules": [], "importKeywords": [], "lastImport": null,
    "reviewQuestions": [], "reviewOptions": [], "dailyReviews": [],
    "reviewAnswers": [], "dailyNotes": [], "locations": [],
    "dayLocations": [], "weatherDays": [], "screenDays": [],
    "screenApps": [], "valueThresholds": [], "settings": {}
  }
}
```

Le schéma exact suivra la décision projection persistée/dynamique. Ajouter une empreinte d'intégrité avec méthode de canonicalisation explicitement définie si retenue ; un hash non signé détecte la corruption accidentelle mais ne protège pas de la modification malveillante. Ne jamais présenter le JSON comme chiffré.

### Algorithme de restauration proposé

1. Lire le fichier sans toucher aux données existantes ; contrôler format, version, taille raisonnable, syntaxe et intégrité.
2. Migrer en mémoire/espace temporaire si version antérieure ; vérifier IDs uniques, relations, champs obligatoires, règles métier et cohérence des séries.
3. Présenter un résumé du contenu et confirmer le remplacement intégral.
4. Produire une sauvegarde de sécurité des données actuelles et vérifier sa réussite ; arrêter si échec.
5. Remplacer toutes les tables métier et préférences dans une transaction Room ou par bascule atomique d'un stockage préparé. Si préférences hors Room, assurer une stratégie de rollback cohérente ; ne pas promettre l'atomicité sans test.
6. Réinitialiser caches, reconfigurer notifications et tâches de sauvegarde ; revalider permissions et accès externes. Éviter de restaurer un ancien résultat de sauvegarde comme preuve d'un nouveau succès.
7. En cas d'échec, préserver les données initiales et produire un message explicite. Tester les interruptions et fichiers incomplets.

V2 : conteneur ZIP réutilisant le payload JSON et fichiers images à chemins relatifs sûrs. Ce mécanisme reste une anticipation, pas une fonctionnalité V1.

## 12. Matrice de contraintes transversales

| Objet | Contrainte essentielle | Contrôle proposé |
|---|---|---|
| Catégorie | Au moins une valeur ; famille existante | Transaction et validation |
| Valeur | Emoji autorisé et sens stable | FK + validation |
| Événement | Titre/date/valeur/source non vides ; dates et heures cohérentes | Validation domaine + DB |
| Tâche | État parmi trois valeurs, ou null | Enum + validation |
| Récurrence | Une règle par série, clé d'occurrence d'origine stable | PK/FK + moteur |
| Exception | Une exception de même origine par occurrence | UQ + contrôle cycle |
| Import | Identité source unique ; enrichissement local préservé | UQ + upsert transactionnel |
| Ignore | Référence persistante, même identité que source | UQ + transaction |
| Bilan | Un par jour, réponses compatibles, pas de duplication | UQ + transaction |
| Note | Une par date, date immuable, contenu non vide | PK + validation |
| Météo / écran | Une donnée quotidienne, actualisée sans doublon | PK + transaction |
| Seuils | Bornes ordonnées et valeur de même catégorie | Validation atomique |
| Sauvegarde | Intégrité, compatibilité, restauration intégrale ou aucune | Validation + tests d'échec |

## 13. Points ouverts à arbitrer pendant la relecture

Les propositions suivantes ne doivent pas être considérées comme validées par défaut.

| ID | Sujet | Proposition / question |
|---|---|---|
| D01 | Familles et catégories | Liste système, catégorie Autre, droits de renommage, valeur utilisée non supprimable |
| D02 | Valeurs numériques | Champ simple + mesures complémentaires ou table unique ; saisie manuelle et questions numériques exactes |
| D03 | Ordre des vues | Départage des événements d'une même catégorie ; ordre des entrées horaires en Semaine/Mois |
| D04 | Multijour | Convention inclusive, minuit, heures affichées, fuseaux et changements d'heure |
| D05 | Récurrences | Dates inexistantes, modifications globales avec exceptions, suppression série/occurrence et états individuels |
| D06 | Bilan | Effet du bilan vide, gestion des conflits de source et édition/suppression d'un événement généré |
| D07 | Moteur de règles | Correspondance mot entier/sous-chaîne, valeur cible, application rétroactive des nouvelles règles |
| D08 | Import | Identité stable entre restaurations, réassociation des calendriers, réactivation d'une référence ignorée |
| D09 | Météo | Historique après changement de ville, date locale, consolidation et récupération des jours manquants |
| D10 | Temps d'écran | Définition du total, conservation des jours partiels, seuils et recalcul rétroactif |
| D11 | Lune | Précision, instant quotidien, affichage des dates de phases exactes, lever/coucher |
| D12 | Projections | Événements automatiques persistés ou vues dérivées ; préférence : vues dérivées pour météo/écran/Lune |
| D13 | Notes | Confirmation lors d'une note vidée ; bibliothèque supportant réellement les cases interactives |
| D14 | Backup | Heure/jour, destination, nommage sans collision, rétention des sauvegardes de sécurité, migration et atomicité |
| D15 | UX et préférences | Orientation portrait retenue pour la V1 (arbitrage LIFE01) ; paysage éventuel, limites de saisie, valeurs initiales et préférences par défaut restent à préciser |

## 14. Qualification et recette de données

Cas minimaux proposés avant validation V1 :
- Modification d'un emoji répercutée sur anciennes entrées ; sélection de valeur non autorisée impossible.
- Événement de trois jours visible trois fois mais stocké une seule fois ; événement chevauchant la période visible.
- Série sans fin consultable sur une fenêtre bornée ; occurrence déplacée non dupliquée ; état DONE sur une occurrence ne modifie pas les suivantes.
- Import répété identique sans création supplémentaire ; événement déplacé actualisé, catégorie corrigée et description personnelle conservées ; suppression locale non réimportée ; suppression à la source conservée.
- Bilan édité deux fois sans doublon ; activité existante jamais supprimée par décochage ; réponse facultative vide sans événement.
- Jour à plus de six entrées : six en Mois, toutes les entrées admissibles en Semaine, toutes en Jour.
- Note unique, date immuable, cases interactives préservant le reste du Markdown.
- Données météo historiques distinctes d'une prévision ; absence de donnée écran distincte d'un zéro ; seuils testés exactement aux bornes ; jour sans lever/coucher lunaire traité normalement.
- Export/import aller-retour : mêmes données métier, références ignorées et règles préservées ; permission non restaurée ; fichier tronqué, version incompatible ou échec de restauration sans perte de la base initiale.

**Prochaine étape :** préciser les décisions D01–D15 progressivement dans les lots concernés, puis publier les versions consolidées correspondantes. Le présent modèle reste la référence de conception acceptée pour LIFE01.
