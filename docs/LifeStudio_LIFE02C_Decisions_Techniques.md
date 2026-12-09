# LIFE02C — Décisions techniques

## Fréquence « Du lundi au vendredi »

La valeur de fréquence persistée est WEEKDAYS; son intervalle est fixé à 1. Les occurrences sont calculées directement à partir de la date d’ancrage, sans matérialisation en base. Les jours fériés ne sont pas filtrés.

Si l’ancrage tombe un samedi ou un dimanche, la première occurrence est reportée au lundi suivant. L’identifiant logique reste de la forme seriesId@ordinal, avec l’ordinal 0 pour cette première occurrence effective. La date d’ancrage d’origine reste celle stockée dans la règle. Cette convention évite toute occurrence de week-end et permet les consultations éloignées par calcul direct.

## Priorités d’affichage mensuel

La colonne categories.monthlyDisplayPriority porte les valeurs HIGH, NORMAL ou LOW; la migration initialise les catégories déjà présentes à NORMAL. La colonne nullable events.monthlyPriority est une surcharge. Une valeur nulle hérite dynamiquement de la priorité courante de la catégorie liée à la valeur de l’événement. Les priorités ne participent au tri que dans la vue mensuelle.

Le tri mensuel applique la priorité effective décroissante, puis l’absence d’horaire, l’heure de début, l’ordre existant des catégories et enfin le titre/identifiant comme départage stable. Le tri Jour/Semaine reste indépendant des priorités. Le filtrage de visibilité précède le tri; le plafond mensuel de six/neuf emojis et le calcul +N sont appliqués après celui-ci.

L’écran central de réglage observe les familles, catégories et valeurs réellement stockées. Aucun exemple Figma n’est utilisé pour créer, renommer ou modifier les entrées du référentiel. La priorité normale est le défaut des nouvelles catégories.

## Localisation et exceptions récurrentes

events.locationText est facultatif; une saisie vide est enregistrée comme NULL. Les exceptions utilisent le bit LOCATION pour distinguer l’héritage d’une localisation personnalisée ou effacée. Les opérations de scission conservent les champs de l’exception; la duplication reprend les données effectives de l’occurrence ou la définition de série, selon le choix utilisateur.

Le champ reste du texte libre et n’ajoute aucune permission Android.

## Heures des occurrences

L’inspection du projecteur confirme que les heures de la définition sont copiées vers chaque occurrence et ne sont remplacées que lorsqu’une exception porte le masque correspondant. Le rendu Jour utilise maintenant un formateur pur commun qui traite séparément le début, la fin et les événements couvrant plusieurs jours; il est couvert par un test de projection avec surcharge individuelle. L’écart signalé n’a pas été reproduit comme perte de données dans le moteur.

## Alignement hebdomadaire

Les sept colonnes utilisent une seule zone de défilement verticale. Chaque colonne reçoit la hauteur calculée à partir de la plus chargée des sept journées ou de la hauteur visible, selon la valeur la plus grande. L’en-tête et le trait inférieur restent fixes; le contenu reste entièrement accessible par le défilement commun.

## Migration et intégrité

Le schéma Room passe de la version 4 à la version 5 avec ajout de cinq colonnes facultatives/non destructives (priorité catégorie, surcharge événement, localisation événement, surcharge priorité d’exception, localisation d’exception). La migration ne modifie ni les familles/catégories/valeurs, ni les événements ou les exceptions déjà stockés. Les deux bases, personnelle et de démonstration, utilisent la même migration. Le schéma versionné est exporté dans app/schemas/com.studiostefan.lifestudio.core.data.AppDatabase/5.json.

## LIFE02C.1 — Horaires des occurrences multijours

La chaîne quotidienne compare la date affichée aux dates effectives de l’occurrence. Pour une occurrence récurrente occupant plusieurs jours, le libellé horaire était absent du jour intermédiaire, alors que la fiche affichait les heures portées par l’événement. Le formateur affiche désormais la plage horaire sur les jours intermédiaires d’une occurrence récurrente, en conservant le rendu des dates de début et de fin ainsi que le comportement des événements simples. Le test Compose contrôle la présence visuelle des horaires et du pictogramme ; la capture réelle est `docs/captures/LIFE02C1-day-recurring-times.png`.

## LIFE02C.2 — Portées et exceptions d’occurrence

La sélection conserve l’identité logique `(seriesId, ordinal)` depuis l’occurrence affichée jusqu’à l’appel du repository. `THIS_OCCURRENCE` écrit dans `occurrence_exceptions` les seuls champs modifiés, avec leur masque, dans une transaction ; la définition racine n’est pas modifiée. Le projecteur applique ensuite ces bits à l’occurrence ciblée. `THIS_AND_FOLLOWING` scinde la série ; `ENTIRE_SERIES` modifie sa définition. Le modèle Room v5 prend déjà en charge les attributs ajoutés par LIFE02C, sans migration supplémentaire pour LIFE02C.2.

Les tests sur base temporaire vérifient l’isolation des champs, les exceptions antérieures, les dates déplacées et la persistance après réouverture ; un test Compose suit le parcours utilisateur jusqu’au choix explicite de la portée. Les cinq fréquences et les trois portées sont couvertes. Le scénario contrôlé passe. L’incident observé précédemment sur Xiaomi n’a pas pu être reproduit dans l’état actuel et aucun journal du téléphone ne permet d’établir quelle portée lui a été effectivement transmise ; il est donc documenté comme non attribué plutôt que comme une régression confirmée. La logique de portée est présente depuis LIFE02B ; LIFE02C a étendu les masques de champs pour la priorité et la localisation.

## TECH-TEST01 — Incident d’orchestration ADB

Le 9 décembre 2026, `connectedDebugAndroidTest` a inclus le Xiaomi personnel alors qu’un paramètre de serial avait été fourni. UTP a commencé zéro test sur Xiaomi, mais a tenté d’y retirer le paquet de test ; Stefan a constaté que l’application et sa configuration avaient disparu. Cette tâche Gradle est multi-appareils et ne doit pas être utilisée lorsque des appareils personnels sont connectés. Pour les vérifications LIFE02C.2, l’APK de test a été installé et le runner lancé uniquement par commandes `adb -s emulator-5554`, après vérification `ro.kernel.qemu=1`. Aucun test n’a été lancé sur le Xiaomi pendant ces vérifications.

Le manifeste de l’application définit `android:allowBackup="false"`. LifeStudio ne dispose pas dans ce lot d’un export automatique permettant de restaurer les données privées après désinstallation ; seule une sauvegarde externe préalable pourrait permettre une récupération. Aucune tentative de restauration ni autre commande sur le Xiaomi n’a été réalisée.
