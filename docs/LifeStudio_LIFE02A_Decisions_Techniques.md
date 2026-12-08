# LIFE02A — Journal des décisions d’implémentation

Le cadrage fonctionnel et le MDD restent les références métier. Ce journal décrit les choix codés pour LIFE02A ; il ne remplace ni ne clôt un arbitrage métier réservé à Stefan.

## D01 — Familles et catégories et référentiel LIFE02A.1

Le fichier métier `docs/LifeStudio_LIFE02A1_Referentiel_initial.json` (formatVersion 1) remplace l’ancien seed illustratif : 22 familles, 311 catégories, 20 catégories multi-valeurs et 86 configurations de mesure. Une copie identique est embarquée dans les assets pour que l’initialisation fonctionne hors connexion. Les clés JSON restent des clés logiques ; Room conserve ses UUID déterministes.

Les familles sont ordonnées par `order` JSON et restent présentes, y compris si elles deviennent vides. Les compteurs sont calculés depuis les catégories actives de la base. Les mesures de chaque catégorie et la liste de valeurs autorisées sont chargées depuis le référentiel ; le nombre et les libellés ne sont pas codés en dur.

Les anciennes lignes du seed LIFE02A sont reconnues par leurs UUID déterministes historiques et rapprochées par famille et libellé normalisé lorsqu’une entrée correspond. Leurs identifiants et paramètres de visibilité sont conservés. Une ancienne catégorie du seed absente du nouveau fichier est retirée uniquement si elle n’a pas d’événement référent ; si elle porte de l’historique, elle reste inactive pour préserver les clés étrangères. Même règle pour les anciennes valeurs. Les catégories personnelles d’un autre identifiant restent intactes. En cas de collision avec une catégorie personnelle, celle-ci et ses événements sont conservés sans fusion ; seule l’entrée catalogue conflictuelle est omise. Les autres entrées continuent à être initialisées et un avertissement visible signale le rapprochement restant.

Les catégories `Autre` et `Phase lunaire` sont explicitement protégées (`systemRequired`). Les catégories système protégées déjà présentes selon le MDD, dont la catégorie météo, conservent leur code système. La représentation `⚡⚡` est acceptée comme emoji composé de deux éléments pour la valeur Hyperactivité/Modérée ; elle n’est pas assimilée à une séquence Unicode standard qualifiée.

L’initialisation est idempotente et transactionnelle, sur les bases personnelle et de démonstration. La mise à niveau du schéma v2 vers v3 est additive ; aucune donnée d’événement ou de note n’est supprimée.

## D02 — Valeurs numériques et mesures prédéfinies

La catégorie porte une configuration indépendante de mesure : type (`INTEGER`, `DECIMAL`, `DURATION`), unité et caractère obligatoire. Elle peut coexister avec plusieurs valeurs sémantiques. Les événements conservent une mesure facultative unique : les nombres configurés sont conservés en texte décimal canonique et les unités prévues sont fournies par le référentiel ; les catégories sans mesure configurée gardent la saisie générique valeur + unité. La virgule décimale française est convertie avec `BigDecimal`, sans conversion d’unité.

Les durées sont saisies avec deux champs numériques indépendants (heures sans limite et minutes de 0 à 59) ; un champ vide vaut zéro si l’autre est renseigné, deux champs vides signifient l’absence de mesure. Le stockage reste en minutes entières dans `durationMinutes`, et les résumés et fiches détaillées restent restitués en H:MM. Une durée ne réutilise pas les heures de l’événement. Les anciennes mesures génériques restent telles quelles en édition ; le formulaire ne les requalifie pas automatiquement selon la nouvelle configuration de catégorie.

## D03 — Départage des événements dans les vues

Jour et colonnes de semaine : événements sans horaire en premier, par priorité de catégorie puis titre ; événements horaires ensuite, chronologiquement puis par titre. Mois : filtre de visibilité, priorité de catégorie puis titre avant sélection des emojis ; la capacité est de six ou neuf selon la hauteur mesurée de la cellule et le compteur `+n` est recalculé avec cette capacité. Cela suit les règles LIFE01/LIFE02A et évite que l’ordre d’arrivée en base détermine le résultat.

## D04 — Dates et événements multijours

Les dates sont conservées comme dates locales ISO `LocalDate`, et les heures comme heures murales locales `LocalTime`, sans fuseau propre à l’événement. Les bornes de date sont inclusives pour les événements sans horaire et ceux dont la fin occupe la journée de fin. Un événement horaire multijour dont l’heure de fin est exactement 00:00 n’occupe pas le jour terminal. Une fin horaire nécessite une heure de début ; sur une même date, elle doit lui être postérieure. Aucun minuit artificiel n’est persisté pour un événement sans horaire. Les événements multijours sont projetés sur chaque date effectivement occupée.

## Périmètre des autres décisions

D05 (moteur et exceptions de récurrence), D06–D14 (bilan, règles automatiques, import, météo, temps d’écran, lune, projections, notes, sauvegarde) restent hors périmètre LIFE02A. D15 conserve l’orientation portrait de V1 décidée pour LIFE01. Ces points ne sont pas arbitrés par ce lot.


## D16 — Brouillon et retour du sélecteur d’emojis

La cause de perte saisie constatée sur Xiaomi était le stockage du nom et de la famille dans des états `remember` propres au dialogue Compose. Le dialogue disparaissait lors de la navigation vers le sélecteur Unicode. Le brouillon (nom, famille et état ouvert) réside désormais dans le `CalendarViewModel`; le choix comme l’annulation du sélecteur revient dans ce brouillon. La création n’a lieu qu’après action explicite. Après insertion, l’identifiant de la valeur est transmis directement au brouillon de l’événement, puis le sélecteur de catégories reste visible, déploie la famille et défile jusqu’à la nouvelle entrée. Le titre personnalisé n’est pas modifié.

## D17 — Ergonomie du sélecteur et de la grille mensuelle

Les catégories sont présentées sans carte individuelle, sur une grille de cinq colonnes à 360/393 dp et de six colonnes à partir de 432 dp ; les catégories récemment utilisées suivent la même grille. La sélection est indiquée par l’anneau autour de l’emoji et la couleur de libellé. Certains libellés longs ont un alias d’affichage uniquement ; le nom métier enregistré ne change pas. L’ouverture initialise toutes les familles repliées ; « Récemment utilisées » n’est affichée que lorsqu’elle n’est pas vide. Les cellules mensuelles centrent indépendamment le numéro et l’icône de note, puis ancrent les emojis en haut à gauche dans une grille de trois colonnes pouvant compter trois rangées lorsque la hauteur le permet.

## D18 — Insets système et navigation des dates

Le contenu du `NavHost` consomme l’inset inférieur une fois ; les toolbars personnalisées utilisent l’inset de barre d’état Android plutôt qu’une marge supérieure fixe. La semaine et le mois ouvrent directement la vue Jour au clic sur une date, en conservant la date choisie.

## D19 — Fixtures de démonstration et référentiel

Le seed de démonstration LIFE01 créait trois familles et des catégories hors du référentiel LIFE02A. Les événements fictifs existants sont conservés (identifiants, dates, titres, horaires et états) et leurs anciennes valeurs sont rapprochées des valeurs du nouveau catalogue dans une transaction. Les familles et catégories déterministes obsolètes sont supprimées après réaffectation ; les catégories de démonstration « Courses » sont masquées des projections hebdomadaire et mensuelle pour conserver un cas de test. La base personnelle n’est pas concernée.

## D20 — Collision de référentiel au démarrage

Sur le Xiaomi de recette, la catégorie personnelle « Anniversaire » existait dans la même famille que l’entrée du JSON. L’exception non interceptée de l’initialisation du seed faisait planter l’application au démarrage. Le seed saute désormais uniquement cette entrée en conflit, poursuit les autres insertions dans sa transaction et expose un avertissement non bloquant. La catégorie et ses relations restent inchangées ; aucune fusion ou suppression automatique n’a lieu.

## D21 — LIFE02A.2 : densité des durées et des vues

La durée est saisie dans deux champs numériques séparés, sans limite arbitraire à 23 heures. Les minutes restent dans l’intervalle 0–59 ; un seul champ renseigné est complété par zéro et les deux champs vides conservent le caractère facultatif de la mesure. La persistance reste un entier de minutes, sans migration Room.

Le sélecteur de catégories utilise cinq colonnes jusqu’à 431 dp et six à partir de 432 dp. Les mêmes dimensions s’appliquent aux catégories récemment utilisées. Les seuls libellés courts sont des transformations de présentation ; les libellés métier et les noms persistés sont préservés.

La cellule mensuelle mesure l’espace disponible après l’en-tête et le compteur de dépassement. Elle affiche jusqu’à neuf emojis en trois rangées si trois rangées à taille normale tiennent ; sinon, elle retombe à six en deux rangées. Le compteur est calculé après visibilité et priorité, selon la capacité retenue. L’incident de sélection multi-appareils des tests instrumentés est décrit dans le suivi sous TECH-TEST01.
