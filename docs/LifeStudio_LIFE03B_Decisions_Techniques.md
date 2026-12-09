# LIFE03B — Décisions techniques UX06

État : LIFE03B et LIFE03B.1 clôturés le 9 décembre 2026 après validation fonctionnelle et graphique sur Xiaomi par Stefan, avec la réserve non bloquante LIFE-ANO-001 reportée en V2. Ce document consigne les choix techniques et limites acceptés à la clôture.

## Persistance

- Réutilisation de la table `daily_notes` présente depuis LIFE01, avec `date` comme clé primaire : elle garantit une note au plus par date et constitue son identifiant stable conformément au MDD.
- Room v7 ajoute `createdAt` et `updatedAt`. `MIGRATION_6_7` ajoute ces colonnes sans suppression ni reconstruction de table et renseigne les notes existantes. Le schéma exporté est `app/schemas/com.studiostefan.lifestudio.core.data.AppDatabase/7.json`.
- Enregistrement dans la base active choisie par le mode personnel/démonstration. La mise à jour conserve `createdAt`, modifie `updatedAt` et s’effectue dans une transaction. La suppression cible seulement la note de la date, sans relation avec les événements ou les bilans.
- Une erreur de chargement bloque l’enregistrement afin qu’un échec de lecture ne puisse pas remplacer une note existante par un brouillon vide.

## Markdown et checklists

- `commonmark-java` 0.33.0 avec ses extensions Tables, Strikethrough et Task List Items. La bibliothèque est publiée sous les modules Maven `org.commonmark`; son support Java 11+ est compatible avec le JDK 17 du projet. Les extensions couvrent les tableaux GFM, le texte barré et les cases de tâches. Sources : [README CommonMark Java](https://github.com/commonmark/commonmark-java) et [changelog](https://github.com/commonmark/commonmark-java/blob/main/CHANGELOG.md).
- La prévisualisation Compose héberge un `TextView` utilisant l’HTML produit par le parseur et le rendu HTML Android. Le Markdown brut demeure l’unique source de vérité ; l’HTML n’est jamais persisté.
- Les cases sont repérées dans les lignes de listes et les blocs de code clôturés sont ignorés. Une interaction ne remplace que le caractère d’état (` `, `x` ou `X`) de la tâche ciblée. Le texte autour, les tâches homonymes, les indentations et les marqueurs de formatage sont conservés.
- Une case cochée met le brouillon à jour ; elle n’enregistre immédiatement que si une note existante était propre avant l’interaction. Les notes nouvelles et les brouillons déjà modifiés restent soumis au bouton Enregistrer.
- Le rendu HTML dépend du sous-ensemble supporté par `HtmlCompat`/`TextView`. Le WYSIWYG, les images, les pièces jointes et les extensions Markdown hors périmètre ne sont pas pris en charge.

## Édition et navigation

- Le formulaire conserve `TextFieldValue` (texte et sélection) avec état restaurable Android. La barre d’outils est une rangée unique avec défilement horizontal. Les outils opèrent à la sélection ou au curseur ; les listes sont poursuivies à la touche Entrée.
- Une note existante s’ouvre en aperçu, une note absente en édition. La date provient du calendrier et reste immuable dans l’écran. L’éditeur reste ouvert après enregistrement.
- Le pictogramme de note ouvre directement l’éditeur depuis les vues jour, semaine et mois ; le FAB distingue création et consultation selon la date de référence.
- Les captures de recette sont produites sur l’émulateur uniquement. Aucun test, aucune installation, désinstallation ou manipulation de données n’est effectué sur le Xiaomi physique.

## Verification de livraison avant recette

- Suite complete du 9 decembre 2026 : 56 tests JVM reussis (dont 9 tests Markdown) et 29 tests instrumentes reussis, aucun echec ni test ignore. Les tests Compose verifient notamment l apercu, la synchronisation du changement de case dans la source persistee et l edition avec clavier.
- `testDebugUnitTest`, `assembleDebug`, `assembleDebugAndroidTest` et `connectedDebugAndroidTest` reussis. APK debug : `app/build/outputs/apk/debug/app-debug.apk`.
- Tests instrumentes executes avec `emulator-5554` uniquement ; ADB ne presentait qu un seul appareil, le Pixel 8 Pro AVD Android 17, et `ro.kernel.qemu=1`. Aucune operation sur le Xiaomi physique.
- Captures reelles : `docs/captures/LIFE03B/life03b-note-editor-dark-typed.png` (editeur sombre et clavier), `docs/captures/LIFE03B/life03b-note-preview-final.png` (apercu et checklist), `docs/captures/LIFE03B/life03b-checklist-progress-final.png` (progression et tache cochee).
- La verification graphique exhaustive des deux themes et de la largeur 360 dp reste a confirmer par Stefan. L apercu Markdown utilise le rendu HTML natif `TextView`, qui ne garantit pas une fidelite pixel a pixel aux composants Compose.
- Dernier arbitrage de Stefan : supprimer le pictogramme du bilan quotidien de l’en-tête de la vue Jour, car il réduisait l’espace utile de la date. La gestion et la persistance du bilan, l’action contextuelle du FAB et l’indicateur de note sont conservés. La date longue tient à 360 dp.

## LIFE03B.1 — corrections issues de la recette

État : corrections implémentées le 10 décembre 2026 ; LIFE03B reste ouvert jusqu’à la validation fonctionnelle et graphique de Stefan.

- La continuation de liste est appliquée au `TextFieldValue` courant : compteur ordonné incrémenté, indentation et préfixe de citation conservés, marqueur supprimé sur un élément vide, cases nouvelles non cochées. Les actions de barre d’outils insèrent les seuls délimiteurs/préfixes et replacent la sélection/caret explicitement ; les formats inline sans sélection créent une paire vide avec curseur à l’intérieur.
- Le champ garde les mécanismes de sélection/copie/coupe/collage Android. La couleur du caret et des poignées suit `colorScheme.primary` et la sélection utilise les couleurs dérivées du thème.
- Le rendu reste basé sur CommonMark, ses extensions et `HtmlCompat`/`TextView`. Le convertisseur d’aperçu conserve les lignes blanches intentionnelles, les marqueurs numérotés et l’indentation des listes ; les cases à cocher restent interactives et le texte réalisé reçoit un `StrikethroughSpan`. Le Markdown source n’est pas transformé pour l’espacement visuel.
- En vue Mois, le pictogramme de note occupe une zone tactile propre en haut à droite sans participer au centrage de la date ni à la grille d’événements. En vue Jour, le pictogramme de bilan a été retiré de l’en-tête ; le FAB contextuel et la navigation vers le bilan restent inchangés. La date longue utilise une taille compacte et peut tenir sur deux lignes pour rester lisible avec l’icône de note.
- Aucun changement de schéma Room, aucune modification du référentiel, des données personnelles ou des contenus Markdown persistés.
- Vérification finale : 63 tests JVM réussis ; 8 tests UI Compose `DailyNoteUiTest` réussis sur le seul appareil ADB `emulator-5554` (Pixel 8 Pro AVD, Android 17, `ro.kernel.qemu=1`). `testDebugUnitTest`, `assembleDebug` et `connectedDebugAndroidTest` sont réussis. L’APK est `app/build/outputs/apk/debug/app-debug.apk`.
- Captures Compose réelles dans `docs/captures/LIFE03B/` : éditeur sombre, aperçu avec paragraphes/listes/checklist, Jour avec date complète sans pictogramme de bilan, Mois à 360 dp.
- Réserve acceptée à la clôture : LIFE-ANO-001 — les tableaux Markdown ne gardent pas une structure tabulaire correcte en aperçu. Gravité mineure, priorité basse, ouverte et reportée à V2 (enrichissement du rendu Markdown et intégration des images). Aucun correctif de tableau n’a été réalisé dans ce lot.
- Stefan a validé LIFE03B et LIFE03B.1 sur Xiaomi ; le lot global LIFE03 est clôturé. Version `0.6.0` (`versionCode` 6), commit `feat: LIFE03B - Daily Markdown notes and interactive checklists`, tag `0.6.0`. Aucun push n’est consigné dans ce document.
- Limite acceptée : le rendu natif `TextView` ne garantit pas une parité pixel avec Figma. Aucune opération sur le Xiaomi physique n’a été réalisée pendant cette clôture.
