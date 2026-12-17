# LIFE08B — Affichage quotidien des valeurs

## Implémentation

EVO-0005 applique les arbitrages R01 à R07 dans les lignes de la vue Jour, avec `DailyEventValueFormatter`. Le formateur reçoit l’événement effectif, sa catégorie et les valeurs sémantiques. Le titre reste celui de l’événement. Le suffixe est calculé à chaque affichage et ne modifie aucune donnée persistée.

- Une durée renseignée est affichée en HhMM, y compris zéro et les durées supérieures à 24 heures.
- Un nombre est affiché avec sa précision conservée, une virgule décimale et son unité disponible. Les montants en euros ont au moins deux décimales, sans arrondir les décimales supplémentaires.
- En l’absence de mesure, le choix sémantique est affiché uniquement si la catégorie possède plusieurs choix.
- Le temps d’écran utilise le même formateur, avec un seul suffixe.
- Le suffixe utilise le jeton `onSurfaceVariant`. Le titre et le suffixe peuvent revenir à la ligne. L’horaire est aligné à droite.

Les vues Semaine et Mois, le tri, les bandeaux météo et astronomiques, la sauvegarde, la duplication et les formulaires restent inchangés. Aucun changement de schéma, de référentiel ou de données historiques.

### Catégories personnalisées

Les mesures génériques existantes utilisent la valeur et l’unité saisies. Les catégories disposent d’une seule mesure prédéfinie dans le modèle actuel. Plusieurs choix sémantiques sont pris en charge via `valueId`. Le modèle ne représente pas plusieurs mesures simultanées par catégorie. Aucun changement de modèle n’a été entrepris.

## Vérifications

`testDebugUnitTest`, `assembleDebug` et `assembleDebugAndroidTest` réussissent. 92 tests JVM réussis, sans échec ni test ignoré. Les nouveaux tests couvrent les durées, nombres négatifs et nuls, unités, précision monétaire, absence de valeur, choix multiples et uniques, titres personnalisés, modifications, occurrences récurrentes, bilan et temps d’écran. Le test instrumenté `Life08BDailyValuesTest` vérifie le rafraîchissement et les deux thèmes sur une base en mémoire.

Sur l’AVD indépendant `Life08BIsolated` (API 37, `ro.kernel.qemu=1`), 5 tests instrumentés réussissent. Ils couvrent les valeurs quotidiennes, les thèmes, la largeur de 360 dp, les vues semaine et mois, ainsi que les tests ciblés du menu FAB et du dépôt du bilan LIFE08A. Le résultat est conservé dans [les tests Android](LifeStudio_LIFE08B_Tests_Android.txt).

Captures réelles de la vue quotidienne avec données de test isolées, [thème clair](captures/LIFE08B/day-light.png) et [thème sombre](captures/LIFE08B/day-dark.png). L’AVD préexistant avait renvoyé une erreur « Broken pipe » du service de paquets Android. Aucune commande n’a ciblé le Xiaomi.

APK debug dans `app/build/outputs/apk/debug/app-debug.apk`. Aucun commit, tag ou push. Recette finale validée par Stefan le 17 décembre 2026. LIFE08 est clôturé. LIFE05 et EVO-0008 restent hors périmètre.

**Statut GO — LIFE08 clôturé après validation de Stefan.**
