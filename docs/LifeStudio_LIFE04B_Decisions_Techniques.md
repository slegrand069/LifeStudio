# LIFE04B — Tables Markdown et images dans les notes

État au 11 décembre 2026 : **implémenté, en attente de recette fonctionnelle et graphique de Stefan**. Aucun commit de clôture, tag ou push n’a été réalisé. LIFE-ANO-001 est corrigée dans le code, mais reste ouverte jusqu’à validation Xiaomi.

## Rendu Markdown

- CommonMark Java 0.33.0 et les extensions déjà présentes (tables, tâches, barré) restent le parseur. Le Markdown brut reste l’unique source de vérité.
- Les tableaux et images sont reconnus dans l’arbre/rendu CommonMark, puis convertis en blocs Compose. Les tableaux ont une ligne d’en-tête distincte, des bordures de cellules, les alignements Markdown et un défilement horizontal. Les autres blocs restent rendus avec le chemin HTML existant.
- Les images sont chargées dans une liste verticale paresseuse, à une résolution échantillonnée selon la largeur d’affichage. Les références qui ne sont pas strictement des chemins `images/<UUID>.<extension>` ou ne disposent pas de métadonnées locales ne sont pas résolues. Aucun chargement HTTP, URI de galerie ou chemin arbitraire n’est autorisé.
- Les légendes proviennent du texte alternatif : elles apparaissent sous les images, dans les emplacements d’image indisponible, et lors de la copie/du partage en texte brut. La copie Markdown garde les références relatives.

## Import et stockage

- Le sélecteur natif Android `PickMultipleVisualMedia` insère une ou plusieurs références au curseur, conserve la sélection et le brouillon, et n’écrit rien si le sélecteur est annulé. Chaque import crée une copie UUID indépendante dans l’espace privé de l’application, séparé pour les bases personnelle et démonstration.
- Room v8 ajoute `note_images` (identifiant, chemin relatif, MIME, dimensions, taille, date d’import et état d’engagement). `MIGRATION_7_8` est additive et le schéma v8 est exporté dans `app/schemas/com.studiostefan.lifestudio.core.data.AppDatabase/8.json`. Les notes, événements, catégories et préférences antérieurs ne sont pas reconstruits.
- L’écriture de note et l’engagement des références se font dans une transaction Room. Les opérations sur fichiers ne participant pas à une transaction SQLite utilisent des fichiers temporaires et un nettoyage compensatoire. Au démarrage, les fichiers temporaires, fichiers sans métadonnées et imports non engagés orphelins sont nettoyés ; les images qui restent référencées par les notes enregistrées, le brouillon courant ou l’historique Annuler/Rétablir sont protégées.
- Formats acceptés : JPEG, PNG, WebP et GIF (première image seulement). HEIC/HEIF est accepté à partir d’Android 9/API 28 lorsque le décodeur système le permet ; API 26–27 ne le prend pas en charge.
- Seules les images de plus de 2560 px sur le grand côté ou de plus de 8 Mio sont optimisées. Les images plus petites ne sont ni agrandies ni recompressées. Les images optimisées sont ramenées à 2560 px maximum, orientées selon EXIF, puis compressées en JPEG qualité 86 si opaques, ou conservées en PNG si une transparence réelle est détectée. Aucune déduplication n’est appliquée.
- Une image absente/corrompue affiche un emplacement de substitution sans réécriture du Markdown. La visionneuse est noire, fournit le compteur et la légende, masque/réaffiche les commandes au tap et prend en charge pincement, double tap, déplacement et navigation horizontale. Elle ne modifie pas le document.

## Vérification avant recette

- Tests JVM : 75 réussis, 0 échec.
- Instrumentés LIFE04B ciblés sur le Pixel 8 Pro AVD `emulator-5554` (Android 17) : `DailyNoteUiTest` 11/11, `NoteImageStorageTest` 3/3 et `RoomMigrationTest` 1/1 réussis. L’inventaire ADB avant ces tests ne présentait que l’émulateur. Aucune opération sur le Xiaomi physique.
- Contrôle complémentaire de non-régression : les deux tests existants `DurationFieldsUiTest` échouent sur l’émulateur, en clair et sombre, car le tag `duration-hours` n’est pas affiché dans leur scénario. Ces tests portent sur la saisie de durées, hors périmètre LIFE04B ; aucun code de durée n’a été modifié dans ce lot.
- `testDebugUnitTest` et `assembleDebug` réussis. APK : `app/build/outputs/apk/debug/app-debug.apk`.
- Captures réelles émulateur : `app/build/outputs/life04b/screenshots/preview-table-missing-image.png`, `preview-image-caption.png`, `image-viewer.png`. Elles montrent le tableau défilable avec son état image manquante, une image et sa légende, ainsi que la visionneuse. Ce sont des captures de l’application, pas de Figma.
- Validation visuelle complète des deux thèmes et de FIGMA04, y compris gestes avancés et toutes les largeurs de référence, reste à effectuer lors de la recette. Aucun contrôle ni aucune opération n’a été réalisé sur le Xiaomi.

## Points de vigilance avant clôture

- La transaction Room ne peut pas rendre atomiques les opérations du système de fichiers ; import temporaire, validation des références et nettoyage compensatoire limitent le risque, tandis que le nettoyage différé traite les interruptions. Les fichiers d’images ne sont pas dans Room.
- GIF est restitué comme une image statique (première trame). HEIC/HEIF dépend de la prise en charge du décodeur Android de l’appareil. Ces limitations doivent être confirmées avec le corpus de recette.
- Le rendu de tableaux est un composant Compose spécialisé pour les cellules ; le reste du document conserve le rendu HTML natif historique. La parité pixel avec Figma reste à confirmer par Stefan.

### LIFE04B — ajustement de la visionneuse après recette

Le détecteur transform/pincement reste maintenant stable pendant les changements d’échelle : son cycle de vie ne dépend plus de la valeur `scale`, et il lit l’état de zoom partagé à chaque mouvement. Cela évite de couper une séquence de pincement à chaque recomposition. Un test Compose multi-touch vérifie qu’un seul geste continu produit un agrandissement important ; la classe complète `DailyNoteUiTest` passe désormais à 12/12. `testDebugUnitTest` (75 tests) et `assembleDebug` réussissent. La vérification inverse du geste de dézoom reste à confirmer par Stefan sur Xiaomi.
