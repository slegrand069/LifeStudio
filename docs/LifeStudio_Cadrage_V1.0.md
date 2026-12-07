# LifeStudio — Cadrage fonctionnel V1.0

**Date de validation :** 6 décembre 2026  
**Cible de livraison V1 :** 30 décembre 2026  
**Statut :** V1.0 validée définitivement par Stefan et Gepetto.

Ce document remplace le cadrage initial Smiley Calendar pour le périmètre V1. Les identifiants Cn.n permettent de retrouver les arbitrages. Les exemples graphiques et libellés de catégories ne constituent pas des maquettes définitives. Les points signalés « à qualifier » ou « à arbitrer » ne sont pas des décisions acquises.

## C1 — Identité et périmètre

- **C1.1** Nom définitif : LifeStudio.
- **C1.2** Application hybride : agenda prospectif et journal de vie rétrospectif, avec représentation synthétique par emojis.
- **C1.3** Android uniquement, Kotlin, Jetpack Compose, Room. Fonctionnement local mono-utilisateur, sans serveur applicatif ni compte LifeStudio ; consultation et saisie hors connexion. Les imports distants exigent leur connectivité propre. Orientation portrait pour la V1.
- **C1.4** Aucune limitation temporelle fonctionnelle des saisies passées ou futures.
- **C1.5** Statistiques, recherche transversale et rapports en V2 ; données structurées anticipées en V1.
- **C1.6** Gestion simple des tâches : à faire, réalisé, annulé. Pas de gestion avancée de projets.

## C2 — Familles, catégories et emojis

- **C2.1** Chaque catégorie possède une ou plusieurs valeurs autorisées, chacune associée à un emoji. Lors d'une saisie, choix limité aux valeurs autorisées ; aucun emoji libre au niveau de l'événement. Valeur unique sélectionnée automatiquement.
- **C2.2** Deux niveaux : famille et catégorie ; prévoir « Autre » pour les entrées non classées. Organisation exacte de la famille/catégorie Autre à confirmer dans le dictionnaire.
- **C2.3** Initialisation avec catégories système protégées (identifiants stables pour questionnaire et imports) et catégories personnalisables. Liste initiale à définir avant implémentation.
- **C2.4** Emojis Unicode natifs ; sélecteur thématique (recherche dans le sélecteur à confirmer). Pas de bibliothèque graphique personnalisée en V1.
- **C2.5** Changer l'emoji d'une valeur modifie aussi sa représentation dans les entrées anciennes ; le sens de la valeur sélectionnée reste stable.
- **C2.6** Pas de suppression de catégorie en V1. Archivage et suppression reportés en V2 (archivage proposé lors de la synthèse).
- **C2.7** Ordre des catégories configurable, utilisé pour les événements sans horaire et la présentation synthétique.
- **C2.8** Visibilité hebdomadaire et mensuelle configurables indépendamment pour chaque catégorie ; vue quotidienne exhaustive. Maximum de six emojis par jour en mensuel. Proposition : appliquer l'ordre des catégories pour sélectionner les six premiers ; départage à définir. Filtrage dynamique en V2.

## C3 — Événements et récurrences

- **C3.1** Entrée commune : UUID, titre, date de début, catégorie, valeur autorisée, source, dates techniques de création/modification obligatoires ; heure de début/fin, description et état facultatifs. Les extensions C3.2 et C3.6 ajoutent date de fin et mesure numérique. Sources : manuel, bilan, imports calendrier et autres sources automatiques.
- **C3.2** Un événement multijour est une seule entrée logique représentée sur toutes les dates concernées. Dates de début et fin ; convention de fin et traitement des heures sur plusieurs jours à préciser.
- **C3.3** Un seul modèle : état absent = événement ordinaire ; état renseigné = tâche (à faire, réalisé, annulé).
- **C3.4** Création manuelle de récurrences quotidiennes, hebdomadaires, mensuelles, annuelles, avec ou sans fin. Règles manuelles avancées en V2. Conservation des règles importées en V1, sous réserve de qualification.
- **C3.5** Modifier cette occurrence uniquement ou toute la série. Modification « cette occurrence et les suivantes » hors V1.
- **C3.6** Valeur numérique et unité facultatives ; conservation structurée pour les statistiques futures. La météo et le temps d'écran requièrent plusieurs mesures structurées (extensions C8).
- **C3.7** Données originales importées protégées ; catégorie, valeur autorisée et description personnelle modifiables localement.
- **C3.8** Suppression avec confirmation, sans corbeille. Portée de suppression d'une série récurrente à confirmer.

## C4 — Navigation et vues calendaires

- **C4.1** Structure commune : toolbar (Aujourd'hui, paramètres), trois onglets Jour/Semaine/Mois, barre de période avec précédent, date cliquable ouvrant un sélecteur, suivant ; FAB accessible dans les trois vues.
- **C4.2** Date de référence commune aux trois vues ; changer d'onglet conserve cette date et affiche la période correspondante.
- **C4.3** Swipe horizontal changeant la période (jour/semaine/mois) si raisonnablement simple ; flèches toujours disponibles. Changement de vue par onglets, non par swipe.
- **C4.4** Bouton Aujourd'hui permanent ; revient à la période contenant aujourd'hui sans changer d'onglet.
- **C4.5** Vue Jour compacte, liste ordonnée sans échelle horaire : entrées sans horaire d'abord, puis entrées horaires chronologiques ; titre, emoji et heure si présente ; détail au clic.
- **C4.6** Vue Semaine en sept colonnes verticales, hauteur extensible et défilement vertical, emojis cliquables sans titre. En-têtes fixes pendant le défilement : proposition à valider en Figma.
- **C4.7** Vue Mois : grille de sept colonnes, jusqu'à six emojis non cliquables par jour en 3 × 2. Lisibilité à vérifier sur téléphone.
- **C4.8** Clic sur une date en Semaine/Mois ouvre le Jour correspondant. L'icône de note possède son interaction propre.
- **C4.9** Au démarrage, dernière vue consultée, positionnée à la date du jour.
- **C4.10** Lors d'un ajout, date proposée = date de référence, modifiable dans le formulaire.

## C5 — Gestion manuelle

- **C5.1** Formulaire unique adaptatif : titre, date, catégorie, valeur ; heure de début et fin facultatives, date de fin si multijour, description, état de tâche si activé, récurrence et fin éventuelle. La saisie de mesure numérique n'a pas été détaillée dans le prototype : à préciser.
- **C5.2** Écran dédié de sélection des catégories, organisé par famille, avec emojis, recherche locale et catégories récentes. Cette recherche de sélection fait partie de la V1, distincte de la recherche globale V2.
- **C5.3** Création rapide depuis le formulaire (nom, famille, emoji), retour automatique avec nouvelle catégorie sélectionnée et conservation des champs saisis.
- **C5.4** Consultation en lecture seule depuis Jour/Semaine ; accès Modifier et Supprimer selon les droits de la source.
- **C5.5** Changement rapide d'état d'une tâche depuis Jour, via indicateur et menu des trois états.
- **C5.6** Indicateur d'état superposé en Semaine ; emoji seul en Mois, selon synthèse précédente. À vérifier en Figma.
- **C5.7** Duplication si peu coûteuse : formulaire prérempli, date modifiable, nouvel identifiant à l'enregistrement.
- **C5.8** Confirmation d'abandon si des informations ont été saisies/modifiées ; retour direct sinon.

## C6 — Bilan quotidien

- **C6.1** Thèmes initiaux : qualité globale de la journée, humeur, forme physique, qualité subjective du sommeil précédent, activités. Activités proposées : marche, vélo, natation, travail, télétravail, musique, lecture, cinéma, vie sociale, thé, restaurant, coiffeur, coloriage. Repos exclu. Libellés et emojis définitifs à valider.
- **C6.2** Questions prédéfinies activables/désactivables et réordonnables ; création libre de questions et réponses en V2.
- **C6.3** Types de réponses : choix unique, choix multiple, valeur numérique. Exemple numérique : durée de sommeil saisie manuellement ; liste définitive des questions numériques à arrêter.
- **C6.4** Un écran unique avec défilement vertical ; usage rapide, sans parcours imposé.
- **C6.5** Toutes les questions facultatives. Réponse absente = aucun événement généré.
- **C6.6** Notification cliquable à heure configurable, jours de semaine sélectionnables, activation indépendante ; aucune notification si bilan déjà renseigné. Permissions Android à gérer ; pas de report programmé en V1.
- **C6.7** FAB ouvre un menu : nouvel événement, bilan quotidien, note du jour.
- **C6.8** Un bilan par jour, modifiable et rétroactif ; réouverture préremplie, mise à jour des événements générés sans duplication.
- **C6.9** Un événement sans horaire par réponse/activité sélectionnée, dans la catégorie correspondante, avec titre et valeur associés.
- **C6.10** Présélection des activités déjà enregistrées si raisonnablement simple ; sinon éviter les doublons par catégorie/jour. Ne pas supprimer un événement manuel ou importé lorsque le bilan est modifié (proposition de règle de sécurité). Les cas de réponses concurrentes restent à préciser.

### Valeurs initiales proposées (non figées)

| Question | Choix illustratifs |
|---|---|
| Qualité de journée | 🤩 Excellente / 😊 Bonne / 😐 Moyenne / 🙁 Mauvaise / 😣 Très mauvaise |
| Humeur | 😄 Joyeux / 😌 Serein / 😐 Neutre / 😢 Triste / 😠 Irritable |
| Forme | 💪 Excellente / 🙂 Bonne / 😐 Moyenne / 🥱 Fatigué / 🪫 Épuisé |
| Sommeil subjectif | 🤩 Excellent / 😴 Bon / 😐 Moyen / 🥱 Mauvais / 😵 Très mauvais |

## C7 — Import calendrier

- **C7.1** Calendar Provider Android via CalendarContract, autorisation READ_CALENDAR seulement ; jamais d'écriture ni export vers Google Calendar. Pas d'API Google Calendar directe en V1. Disponibilité historique sur le téléphone à vérifier.
- **C7.2** Choix individuel des calendriers accessibles dans les paramètres.
- **C7.3** Import à l'ouverture et sur demande ; pas d'import périodique en arrière-plan en V1.
- **C7.4** Période configurable, début et fin facultative selon proposition initiale (début obligatoire à confirmer) ; les événements déjà importés restent conservés hors période.
- **C7.5** Catégorisation déterministe par mots-clés dans le titre ; sans IA.
- **C7.6** Insensible à la casse et aux accents, plusieurs mots-clés en OU, priorité configurable, première règle correspondante ; catégorie système par défaut si aucune correspondance. Définition d'une correspondance mot entier/sous-chaîne à arbitrer (ex. TT).
- **C7.7** Lors d'une correction manuelle, proposer une règle réutilisable avec mot-clé modifiable et catégorie sélectionnée ; création sur confirmation. Fonctionnalité maintenue en V1 même si légèrement coûteuse.
- **C7.8** Actualiser les données originales au nouvel import, préserver les enrichissements locaux et corrections manuelles. Identité stable nécessaire, sans doublons.
- **C7.9** Conserver les événements supprimés à la source. Conséquence acceptée : un rendez-vous futur supprimé peut rester visible localement. Pas de distinction passé/futur validée.
- **C7.10** Suppression locale mémorisée par référence source afin d'empêcher la réimportation.
- **C7.11** Conserver les règles de récurrence originales et exceptions ; qualification technique indispensable, notamment déplacement d'occurrence, fuseaux et séries complexes. Les récurrences complexes manuelles ne sont pas requises en V1.
- **C7.12** Rapport synthétique à la fin de chaque import manuel ; dernière date d'import dans les paramètres. Compteurs proposés : nouveaux, actualisés, inchangés, ignorés, catégorisés, non catégorisés. Les erreurs doivent être distinguées (proposition).

## C8 — Sources automatiques

- **C8.1** V1 : météo, temps d'écran, phases lunaires. Health Connect et les données de santé automatiques sont des possibilités V2, non des engagements. Les données utiles restent saisissables via le bilan.
- **C8.2** Météo : Open-Meteo envisagé ; emoji, températures min/max, détails de précipitations, vent maximal, lever/coucher du Soleil. Mesures structurées. Source et choix exact des champs à qualifier.
- **C8.3** Ville par défaut configurable, surcharge par journée ; coordonnées géographiques réutilisées pour les calculs lunaires.
- **C8.4** Météo historique, du jour, et prévisions des sept prochains jours ; actualisation puis consolidation historique lorsqu'elle est disponible. Les estimations ne sont pas présentées comme des mesures sur place.
- **C8.5–C8.9** Health Connect reporté ; seuils de pas personnalisables si intégré ; sommeil automatique reporté, seuils et date de réveil à revoir en V2 ; aucune dépendance V1 à ces sources. L'actualisation des sources V1 est définie par C8.16.
- **C8.10** Activation indépendante des sources et paramètres propres.
- **C8.11** Aucune entrée si donnée indisponible ; zéro réel distinct d'une absence de données.
- **C8.12** Temps d'écran : durée totale et détail par application en fiche ; API UsageStatsManager envisagée, permission spéciale explicite ; pas d'exclusion personnalisée d'applications en V1. La définition exacte du total, la profondeur historique et la concordance avec Xiaomi doivent être testées.
- **C8.13** Emojis du temps d'écran selon seuils personnalisables.
- **C8.14** Huit phases lunaires quotidiennes (🌑 🌒 🌓 🌔 🌕 🌖 🌗 🌘), option limitant l'affichage aux quatre phases principales aux dates correspondantes.
- **C8.15** Fiche lunaire : phase, illumination, âge lunaire, prochaines phases principales ; heures de lever/coucher de la Lune si intégration simple. Astronomy Engine Kotlin/JVM est une piste à qualifier. Une journée peut ne comporter aucun lever ou coucher.
- **C8.16** Météo stockée localement et actualisée ; temps d'écran importé à l'ouverture (et récupération des jours manquants disponibles) ; phases lunaires calculées à la demande sans stockage systématique. Pas de duplication des données quotidiennes. Mode manuel d'actualisation météo/temps d'écran à confirmer.

## C9 — Notes Markdown

- **C9.1** Une icône de note apparaît uniquement lorsqu'une note existe, dans chaque vue près de la date ; clic = consultation. Création via FAB ; crayon pour éditer.
- **C9.2** Éditeur texte Markdown, barre d'outils, aide contextuelle et aperçu.
- **C9.3** V1 : titres, gras/italique, listes simples/numérotées, cases, citations, séparateurs, liens, tableaux, code. Images reportées en V2 (décision révisée C10.1), mécanisme anticipé. Aucune autre pièce jointe.
- **C9.4** Enregistrement explicite ; confirmation avant abandon de modifications.
- **C9.5** Suppression avec confirmation ou enregistrement d'une note vide (comportement de confirmation de cette seconde voie à préciser).
- **C9.6** Une seule note par date, date immuable après création.
- **C9.7** Cases à cocher interactives en consultation, avec mise à jour du Markdown ; indépendantes des tâches calendrier. Compatibilité de bibliothèque à qualifier.
- **C9.8** Copie du contenu Markdown vers le presse-papiers ; pas de partage fichier en V1.

## C10 — Sauvegarde et restauration

- **C10.1** JSON unique versionné en V1 (ex. LifeStudio_2026-12-30.json) ; futur conteneur ZIP avec JSON et images en V2 anticipé.
- **C10.2** Sauvegarde exhaustive : entrées, tâches, récurrences/exceptions, catégories/valeurs/familles, préférences, questionnaire et bilans, notes, règles et références d'import ignorées, météo, temps d'écran. Phases lunaires recalculées ; permissions Android non restaurables.
- **C10.3** Sauvegarde manuelle vers emplacement choisi et automatique vers emplacement configuré ; intégration directe Google Drive en V2. Qualification de l'écriture externe automatique nécessaire.
- **C10.4** Fréquence configurable quotidienne/hebdomadaire ; quotidien proposé par défaut si activé.
- **C10.5** Nombre de sauvegardes automatiques conservées configurable, sept par défaut. Les sauvegardes manuelles ne sont jamais purgées automatiquement.
- **C10.6** Restauration intégrale après confirmation ; aucune fusion en V1.
- **C10.7** Contrôle préalable d'intégrité et de compatibilité, sauvegarde de sécurité préalable, restauration atomique : aucun état partiel en cas d'échec. Ne pas poursuivre si la sauvegarde de sécurité échoue (proposition de sécurité).
- **C10.8** Compatibilité ascendante : une version récente peut lire les sauvegardes antérieures via migrations de format. Pas de promesse de compatibilité inverse.
- **C10.9** Date et résultat de la dernière sauvegarde dans les paramètres.
- **C10.10** Protection Android standard, sans code, biométrie ou chiffrement applicatif en V1. Les fichiers JSON sont lisibles par quiconque y a accès.

## Périmètre reporté

V2 : statistiques, recherche globale, rapports, filtres dynamiques, suppression/archivage de catégories, récurrences manuelles avancées, questionnaire libre, images dans les notes, sauvegarde Drive directe ; Health Connect éventuel. Les autres sources automatiques évoquées mais non retenues (poids, sports, etc.) ne sont pas engagées.

## Référence fonctionnelle validée

1. Calendar Provider : identité stable, historique disponible, exceptions et règles importées ; test sur le téléphone cible.
2. UsageStats : accès, historique, calcul de la durée totale, permissions et distinction absence/zéro.
3. Météo : géocodage, couverture historique et délai de consolidation ; stratégie de requêtes et cache.
4. Astronomie : intégration Kotlin/JVM, précision, fuseau et heures de lever/coucher.
5. Sauvegardes automatiques : accès persistant au dossier et contraintes Android/Xiaomi ; restauration atomique.
6. Markdown : rendu et cases interactives ; test sur Android.
7. Figma : densité mensuelle, en-têtes hebdomadaires, états de tâches et accès aux notes.
8. Règles métier ouvertes recensées dans le dictionnaire compagnon ; arbitrer avant codage.

## Suite du projet

Modèle et dictionnaire de données (document compagnon à relire), maquettes Figma, lotissement et planification, spécifications via SpecStudio selon disponibilité, développement et recette avec Cody. Aucune estimation de délai technique n'est garantie par le présent cadrage. Les 96 références C1.1 à C10.10 sont couvertes (6+8+8+10+8+10+12+16+8+10 = 96 références, dont 8.5–8.9 regroupées ci-dessus ; le décompte antérieur de 88 était erroné).
