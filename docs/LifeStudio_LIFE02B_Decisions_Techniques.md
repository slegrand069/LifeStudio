# LifeStudio — LIFE02B — Décisions d’implémentation

État : LIFE02B clôturé le 8 décembre 2026 après validation à 100 % par Stefan de la recette fonctionnelle et graphique Xiaomi (22 points) et approbation de Gepetto. Les arbitrages R01–R09 du lot restent la référence métier. Cette note décrit leur traduction technique sans remplacer le cadrage ni le MDD.

## Moteur et identifiants d’occurrence

- `RecurrenceEngine` calcule les dates quotidiennes, hebdomadaires, mensuelles et annuelles à partir de la date d’ancrage et du rang de l’occurrence. Le calcul du rang de départ est arithmétique, ce qui permet les consultations éloignées sans itérer depuis le début de la série.
- Les dates mensuelles et annuelles inexistantes sont rabattues au dernier jour disponible du mois. Le calcul reste ancré à la date initiale pour éviter une dérive après février.
- L’identité logique est `seriesEventId@ordinal`. Le rang ne change pas si l’occurrence est déplacée ; les occurrences qui se chevauchent restent donc distinctes.
- `RecurringEventProjector` est la projection centrale des vues calendrier. Elle borne la génération à la fenêtre consultée, élargie de la durée calendaire de l’événement, applique les annulations et personnalisations, et réinjecte les occurrences déplacées qui arrivent dans la fenêtre depuis une autre période.

## Modèle Room et exceptions

- Le schéma passe de v3 à v4 avec les tables `recurrence_rules` et `occurrence_exceptions`. La migration `MIGRATION_3_4` est additive et conserve les événements LIFE02A. Le schéma v4 est exporté.
- L’événement racine conservé dans `events` porte les champs de référence de la série. La règle porte fréquence, intervalle, fin inclusive, date d’ancrage et premier rang.
- Une exception est identifiée par la série et le rang d’origine. Un masque de champs indique quelles valeurs sont personnalisées ; les champs non personnalisés continuent d’hériter du modèle de série. Les annulations utilisent une exception de type `CANCELLED`.
- Les tâches récurrentes commencent à `TODO`. Chaque changement d’état individuel passe par une exception et n’affecte pas les autres rangs.
- L’édition d’une seule occurrence fusionne les champs effectivement modifiés avec l’exception existante afin de préserver les personnalisations précédentes, y compris si l’écran d’édition avait été ouvert depuis un instantané antérieur.

## Portées de modification et suppression

- Modification d’une occurrence : conserve la règle et enregistre uniquement les personnalisations de l’occurrence.
- Modification de cette occurrence et des suivantes : crée une nouvelle série à partir du rang sélectionné, transfère ses exceptions compatibles et termine la série d’origine avant ce rang. Si l’ancrage est déplacé, les rangs postérieurs sont rebasés sur le nouvel ancrage.
- Modification de toute la série : met à jour le modèle et la règle en place, conserve les exceptions par rang et refuse une date de fin qui rendrait une exception existante inaccessible. Un identifiant de série inchangé conserve les rattachements.
- Suppression d’une occurrence : persiste une annulation. Suppression de cette occurrence et des suivantes : coupe la fin de série et supprime les exceptions de la partie supprimée. Suppression de toute la série : la clé étrangère cascade vers la règle et ses exceptions après confirmation UI.
- La suppression complète ne dispose pas de corbeille. Les dialogues UI exposent la portée choisie avant confirmation.

## Duplication et interface

- La duplication d’une occurrence est créée comme événement indépendant, sans règle. La duplication d’une série copie seulement le modèle de référence et sa règle, avec de nouveaux identifiants ; les exceptions et états individualisés ne sont pas copiés.
- Le chevauchement est détecté en comparant les intervalles entre occurrences consécutives sur le cycle calendaire utile (cycle grégorien de 400 ans pour les années et de 4 800 mois pour les mois). Pour les séries finies, seules les paires existant avant la fin inclusive sont testées. Le formulaire demande une confirmation non bloquante et précise que les occurrences demeurent distinctes.
- Le formulaire expose fréquence, intervalle positif et fin facultative. Une édition individuelle n’autorise pas à modifier la règle ; la règle reste attachée à la série.
- Le résumé de fréquence est affiché dans le formulaire et le détail. L’indicateur de récurrence ne paraît que dans la vue Jour ; le détail distingue une occurrence personnalisée.
- Les trois vues calendrier consomment le même flux projeté. Les vues Semaine et Mois ne reçoivent pas de nouvel indicateur de récurrence.

## Vérification et limites connues

- Tests JVM dédiés au calcul et à la projection, tests Room de scission, exceptions, persistance après réouverture et migration.
- Suite JVM : 39 réussis. Suite instrumentée : 16 réussis sur le seul émulateur détecté `emulator-5554` ; aucune commande de test, installation ou désinstallation n’a ciblé le Xiaomi.
- Build debug et APK AndroidTest compilés avec succès avant recette. Les 22 points de recette, la comparaison graphique et la validation finale de Stefan sont désormais confirmés ; aucune nouvelle capture n’a été produite lors de la clôture.
- Le catalogue des récurrences avancées, l’import, les sources automatiques et LIFE03 restent hors périmètre.

## Évolution non bloquante après clôture

Stefan et Gepetto ont reporté l’ajout d’une action permettant de retirer la récurrence d’une série existante. Avant développement, un arbitrage métier devra définir le devenir des occurrences passées et futures ainsi que des exceptions et personnalisations déjà enregistrées. Ce point est non bloquant pour LIFE02, ne remet pas en cause les 22 points de recette validés et ne constitue pas un démarrage de LIFE03.
