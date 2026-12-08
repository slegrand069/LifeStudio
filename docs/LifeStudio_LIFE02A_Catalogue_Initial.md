# LIFE02A.1 — Référentiel initial intégré

Source métier : `docs/LifeStudio_LIFE02A1_Referentiel_initial.json` (formatVersion 1). Une copie byte-identique est embarquée dans `app/src/main/assets/catalog/lifestudio_initial.json` pour l’initialisation hors connexion. Le fichier JSON demeure la source de vérité ; ses clés servent de seedKey et les UUID Room sont déterministes, elles ne sont pas utilisées comme UUID directement.

Volume validé : **22 familles, 311 catégories, 20 catégories multi-valeurs, 86 catégories avec mesure prédéfinie.**

Les familles sans catégories resteraient visibles avec un compteur de 0. Dans cette version, les 22 familles du référentiel comportent chacune au moins une catégorie. Les compteurs de l’interface sont calculés depuis les lignes actives réellement présentes en base.

## Inventaire complet

### Ressenti et humeur — 10 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`ressenti-et-humeur.qualite-de-la-journee` | Qualité de la journée | 🤩 | 🤩 — Excellente ; 😊 — Bonne ; 😐 — Moyenne ; 🙁 — Mauvaise ; 😣 — Très mauvaise | — (facultative)
`ressenti-et-humeur.humeur` | Humeur | 😐 | 😄 — Joyeuse ; 🙂 — Bonne ; 😐 — Neutre ; 😢 — Triste ; 😠 — Irritable | — (facultative)
`ressenti-et-humeur.energie` | Énergie | ⚡ | ⚡ — Très élevée ; 🔋 — Élevée ; 🙂 — Normale ; 🪫 — Faible ; 🥱 — Très faible | — (facultative)
`ressenti-et-humeur.forme-physique` | Forme physique | 💪 | 💪 — Excellente ; 😊 — Bonne ; 😐 — Moyenne ; 😓 — Mauvaise ; 😣 — Très mauvaise | — (facultative)
`ressenti-et-humeur.stress` | Stress | 😰 | 😌 — Absent ; 🙂 — Faible ; 😟 — Modéré ; 😰 — Élevé ; 😱 — Très élevé | — (facultative)
`ressenti-et-humeur.concentration` | Concentration | 🧠 | 🎯 — Excellente ; 🧠 — Bonne ; 😐 — Moyenne ; 😵‍💫 — Difficile ; 🌫️ — Très difficile | — (facultative)
`ressenti-et-humeur.fatigue` | Fatigue | 🪫 | 🙂 — Légère ; 😓 — Modérée ; 🪫 — Forte ; 😫 — Intense ; 🥱 — Épuisement | — (facultative)
`ressenti-et-humeur.motivation` | Motivation | 🎯 | 🚀 — Très forte ; 🎯 — Forte ; 🙂 — Normale ; 😕 — Faible ; 😞 — Absente | — (facultative)
`ressenti-et-humeur.serenite` | Sérénité | 😌 | 😇 — Très serein ; 😌 — Serein ; 😐 — Neutre ; 😟 — Inquiet ; 😣 — Très inquiet | — (facultative)
`ressenti-et-humeur.hyperactivite` | Hyperactivité | ⚡ | ⚡ — Légère ; ⚡⚡ — Modérée ; 🤯 — Intense | — (facultative)

### Santé et soins — 27 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`sante-et-soins.medecin` | Médecin | 🩺 | 🩺 — Médecin | — (facultative)
`sante-et-soins.dentiste` | Dentiste | 🦷 | 🦷 — Dentiste | — (facultative)
`sante-et-soins.ophtalmologue` | Ophtalmologue | 👁️ | 👁️ — Ophtalmologue | — (facultative)
`sante-et-soins.psychiatre` | Psychiatre | 🧠 | 🧠 — Psychiatre | — (facultative)
`sante-et-soins.medicament` | Médicament | 💊 | 💊 — Médicament | — (facultative)
`sante-et-soins.vaccination` | Vaccination | 💉 | 💉 — Vaccination | — (facultative)
`sante-et-soins.prise-de-sang` | Prise de sang | 🩸 | 🩸 — Prise de sang | — (facultative)
`sante-et-soins.hopital` | Hôpital | 🏥 | 🏥 — Hôpital | — (facultative)
`sante-et-soins.examen-medical` | Examen médical | 🩻 | 🩻 — Examen médical | — (facultative)
`sante-et-soins.blessure` | Blessure | 🩹 | 🩹 — Légère ; 🤕 — Modérée ; 🚑 — Importante | — (facultative)
`sante-et-soins.maladie` | Maladie | 🤒 | 🤧 — Légère ; 🤒 — Modérée ; 😷 — Importante | — (facultative)
`sante-et-soins.pharmacie` | Pharmacie | 🏪 | 🏪 — Pharmacie | — (facultative)
`sante-et-soins.dieteticien` | Diététicien | 🥗 | 🥗 — Diététicien | — (facultative)
`sante-et-soins.kinesitherapeute` | Kinésithérapeute | 🧑‍⚕️ | 🧑‍⚕️ — Kinésithérapeute | — (facultative)
`sante-et-soins.douleur` | Douleur | 🤕 | 🙂 — Légère ; 😕 — Modérée ; 😣 — Forte ; 😫 — Très forte ; 😭 — Insupportable | — (facultative)
`sante-et-soins.psychologue` | Psychologue | 💬 | 💬 — Psychologue | — (facultative)
`sante-et-soins.cardiologue` | Cardiologue | 🫀 | 🫀 — Cardiologue | — (facultative)
`sante-et-soins.sophrologie` | Sophrologie | 🧘 | 🧘 — Sophrologie | — (facultative)
`sante-et-soins.poids` | Poids | ⚖️ | ⚖️ — Poids | decimal / kg (facultative)
`sante-et-soins.glycemie` | Glycémie | 🩸 | 🩸 — Glycémie | decimal / g/L (facultative)
`sante-et-soins.hba1c` | HbA1c | 🧪 | 🧪 — HbA1c | decimal / % (facultative)
`sante-et-soins.temperature-corporelle` | Température corporelle | 🌡️ | 🌡️ — Température corporelle | decimal / °C (facultative)
`sante-et-soins.frequence-cardiaque` | Fréquence cardiaque | ❤️ | ❤️ — Fréquence cardiaque | integer / bpm (facultative)
`sante-et-soins.spo2-ponctuelle` | SpO₂ ponctuelle | 🫁 | 🫁 — SpO₂ ponctuelle | integer / % (facultative)
`sante-et-soins.pression-systolique` | Pression systolique | 🫀 | 🫀 — Pression systolique | integer / mmHg (facultative)
`sante-et-soins.pression-diastolique` | Pression diastolique | 🫀 | 🫀 — Pression diastolique | integer / mmHg (facultative)
`sante-et-soins.spo2-moyenne` | SpO₂ moyenne | 🫁 | 🫁 — SpO₂ moyenne | decimal / % (facultative)

### Sommeil — 13 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`sommeil.qualite-du-sommeil` | Qualité du sommeil | 😴 | 🤩 — Excellente ; 😊 — Bonne ; 😐 — Moyenne ; 🙁 — Mauvaise ; 😣 — Très mauvaise | — (facultative)
`sommeil.duree-du-sommeil` | Durée du sommeil | 🕒 | 🕒 — Durée du sommeil | duration / min / H:MM (facultative)
`sommeil.sieste` | Sieste | 🛌 | 🛌 — Sieste | duration / min / H:MM (facultative)
`sommeil.insomnie` | Insomnie | 🌙 | 😕 — Légère ; 😩 — Modérée ; 😵‍💫 — Sévère | — (facultative)
`sommeil.somnolence` | Somnolence | 🥱 | 😌 — Faible ; 🥱 — Modérée ; 😴 — Forte ; 💤 — Irrésistible | — (facultative)
`sommeil.medicament-pour-le-sommeil` | Médicament pour le sommeil | 💊 | 💊 — Médicament pour le sommeil | — (facultative)
`sommeil.sommeil-profond` | Sommeil profond | 💤 | 💤 — Sommeil profond | duration / min / H:MM (facultative)
`sommeil.reve` | Rêve | 💭 | 🥰 — Agréable ; 💭 — Neutre ; 😟 — Désagréable | — (facultative)
`sommeil.cauchemar` | Cauchemar | 😱 | 😱 — Cauchemar | — (facultative)
`sommeil.reveils-nocturnes` | Réveils nocturnes | ⏰ | ⏰ — Réveils nocturnes | integer / sans unité (facultative)
`sommeil.jambes-sans-repos` | Jambes sans repos | 🦵 | 🦵 — Léger ; 😣 — Modéré ; 😫 — Sévère | — (facultative)
`sommeil.ppc` | PPC | 😷 | ✅ — Utilisation complète ; ⚠️ — Utilisation partielle ; ❌ — Non utilisée | duration / min / H:MM (facultative)
`sommeil.iah-residuel` | IAH résiduel | 📊 | 📊 — IAH résiduel | decimal / événements/h (facultative)

### Activités physiques — 12 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`activites-physiques.marche` | Marche | 🚶 | 🚶 — Marche | decimal / km (facultative)
`activites-physiques.velo` | Vélo | 🚴 | 🚴 — Vélo | decimal / km (facultative)
`activites-physiques.natation` | Natation | 🏊 | 🏊 — Natation | decimal / m (facultative)
`activites-physiques.randonnee` | Randonnée | 🥾 | 🥾 — Randonnée | decimal / km (facultative)
`activites-physiques.yoga` | Yoga | 🧘 | 🧘 — Yoga | duration / min / H:MM (facultative)
`activites-physiques.etirements` | Étirements | 🙆 | 🙆 — Étirements | duration / min / H:MM (facultative)
`activites-physiques.tennis-de-table` | Tennis de table | 🏓 | 🏓 — Tennis de table | duration / min / H:MM (facultative)
`activites-physiques.tennis` | Tennis | 🎾 | 🎾 — Tennis | duration / min / H:MM (facultative)
`activites-physiques.ski` | Ski | ⛷️ | ⛷️ — Ski | duration / min / H:MM (facultative)
`activites-physiques.musculation` | Musculation | 🏋️ | 🏋️ — Musculation | duration / min / H:MM (facultative)
`activites-physiques.sauna` | Sauna | 🧖 | 🧖 — Sauna | duration / min / H:MM (facultative)
`activites-physiques.esport` | eSport | 🎮 | 🎮 — eSport | duration / min / H:MM (facultative)

### Loisirs créatifs — 13 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`loisirs-creatifs.coloriage` | Coloriage | 🖍️ | 🖍️ — Coloriage | duration / min / H:MM (facultative)
`loisirs-creatifs.dessin` | Dessin | ✏️ | ✏️ — Dessin | — (facultative)
`loisirs-creatifs.peinture` | Peinture | 🎨 | 🎨 — Peinture | — (facultative)
`loisirs-creatifs.photographie` | Photographie | 📷 | 📷 — Photographie | — (facultative)
`loisirs-creatifs.ecriture` | Écriture | ✍️ | ✍️ — Écriture | — (facultative)
`loisirs-creatifs.creation-graphique` | Création graphique | 🖼️ | 🖼️ — Création graphique | — (facultative)
`loisirs-creatifs.creation-avec-l-ia` | Création avec l'IA | 🤖 | 🤖 — Création avec l'IA | — (facultative)
`loisirs-creatifs.montage-video` | Montage vidéo | 🎞️ | 🎞️ — Montage vidéo | — (facultative)
`loisirs-creatifs.puzzle` | Puzzle | 🧩 | 🧩 — Puzzle | — (facultative)
`loisirs-creatifs.lego` | Lego | 🧱 | 🧱 — Lego | duration / min / H:MM (facultative)
`loisirs-creatifs.composition-musicale` | Composition musicale | 🎼 | 🎼 — Composition musicale | duration / min / H:MM (facultative)
`loisirs-creatifs.plante` | Plante | 🪴 | 🪴 — Plante | — (facultative)
`loisirs-creatifs.herbes-aromatiques` | Herbes aromatiques | 🌿 | 🌿 — Herbes aromatiques | — (facultative)

### Culture et divertissement — 17 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`culture-et-divertissement.piano` | Piano | 🎹 | 🎹 — Piano | duration / min / H:MM (facultative)
`culture-et-divertissement.ecoute-musicale` | Écoute musicale | 🎧 | 🎧 — Écoute musicale | duration / min / H:MM (facultative)
`culture-et-divertissement.lecture` | Lecture | 📚 | 📚 — Lecture | duration / min / H:MM (facultative)
`culture-et-divertissement.cinema` | Cinéma | 🎬 | 🎬 — Cinéma | — (facultative)
`culture-et-divertissement.serie-tv` | Série TV | 📺 | 📺 — Série TV | — (facultative)
`culture-et-divertissement.documentaire` | Documentaire | 📽️ | 📽️ — Documentaire | — (facultative)
`culture-et-divertissement.television` | Télévision | 📺 | 📺 — Télévision | — (facultative)
`culture-et-divertissement.theatre` | Théâtre | 🎭 | 🎭 — Théâtre | — (facultative)
`culture-et-divertissement.concert` | Concert | 🎤 | 🎤 — Concert | — (facultative)
`culture-et-divertissement.musee` | Musée | 🏛️ | 🏛️ — Musée | — (facultative)
`culture-et-divertissement.exposition` | Exposition | 🖼️ | 🖼️ — Exposition | — (facultative)
`culture-et-divertissement.jeux-video` | Jeux vidéo | 🎮 | 🎮 — Jeux vidéo | duration / min / H:MM (facultative)
`culture-et-divertissement.echecs` | Échecs | ♟️ | ♟️ — Échecs | — (facultative)
`culture-et-divertissement.jeux-de-societe` | Jeux de société | 🎲 | 🎲 — Jeux de société | — (facultative)
`culture-et-divertissement.jeux-de-reflexion` | Jeux de réflexion | 🧠 | 🧠 — Jeux de réflexion | — (facultative)
`culture-et-divertissement.podcast` | Podcast | 🎙️ | 🎙️ — Podcast | — (facultative)
`culture-et-divertissement.spectacle` | Spectacle | 🎪 | 🎪 — Spectacle | — (facultative)

### Travail et projets — 18 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`travail-et-projets.travail` | Travail | 💼 | 💼 — Travail | duration / min / H:MM (facultative)
`travail-et-projets.teletravail` | Télétravail | 🏠 | 🏠 — Télétravail | duration / min / H:MM (facultative)
`travail-et-projets.bureau-sp` | Bureau SP | 🏢 | 🏢 — Bureau SP | duration / min / H:MM (facultative)
`travail-et-projets.bureau-gerland` | Bureau Gerland | 🏬 | 🏬 — Bureau Gerland | duration / min / H:MM (facultative)
`travail-et-projets.deplacement-pro` | Déplacement Pro | 🚆 | 🚆 — Déplacement Pro | — (facultative)
`travail-et-projets.reunion` | Réunion | 🤝 | 🤝 — Réunion | — (facultative)
`travail-et-projets.developpement` | Développement | 💻 | 💻 — Développement | — (facultative)
`travail-et-projets.correction-d-anomalies` | Correction d'anomalies | 🐞 | 🐞 — Correction d'anomalies | — (facultative)
`travail-et-projets.tests-et-recette` | Tests et recette | 🧪 | 🧪 — Tests et recette | — (facultative)
`travail-et-projets.conception-ui-ux` | Conception UI/UX | 🎨 | 🎨 — Conception UI/UX | — (facultative)
`travail-et-projets.specifications` | Spécifications | 📝 | 📝 — Spécifications | — (facultative)
`travail-et-projets.intelligence-artificielle` | Intelligence artificielle | 🤖 | 🤖 — Intelligence artificielle | — (facultative)
`travail-et-projets.planification` | Planification | 📋 | 📋 — Planification | — (facultative)
`travail-et-projets.bilan-de-projet` | Bilan de projet | 📊 | 📊 — Bilan de projet | — (facultative)
`travail-et-projets.documentation` | Documentation | 📖 | 📖 — Documentation | — (facultative)
`travail-et-projets.conges` | Congés | 🏖️ | 🏖️ — Congés | — (facultative)
`travail-et-projets.rtt` | RTT | 📅 | 📅 — RTT | — (facultative)
`travail-et-projets.absence` | Absence | 🚫 | 🚫 — Absence | — (facultative)

### StudioStefan — 17 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`studiostefan.planification` | Planification | 📋 | 📋 — Planification | duration / min / H:MM (facultative)
`studiostefan.thesdupalais` | ThésDuPalais | 🍵 | 🍵 — ThésDuPalais | duration / min / H:MM (facultative)
`studiostefan.calcstudiopro` | CalcStudioPro | 🧮 | 🧮 — CalcStudioPro | duration / min / H:MM (facultative)
`studiostefan.lifestudio` | LifeStudio | 📆 | 📆 — LifeStudio | duration / min / H:MM (facultative)
`studiostefan.agentsia` | AgentsIA | 🤖 | 🤖 — AgentsIA | duration / min / H:MM (facultative)
`studiostefan.mathslabstudio` | MathsLabStudio | 📐 | 📐 — MathsLabStudio | duration / min / H:MM (facultative)
`studiostefan.pdfstudio` | PdfStudio | 📄 | 📄 — PdfStudio | duration / min / H:MM (facultative)
`studiostefan.jetmovie` | JetMovie | 🎬 | 🎬 — JetMovie | duration / min / H:MM (facultative)
`studiostefan.subtitlestudio` | SubtitleStudio | 💬 | 💬 — SubtitleStudio | duration / min / H:MM (facultative)
`studiostefan.music-m2s` | Music M2S | 🎹 | 🎹 — Music M2S | duration / min / H:MM (facultative)
`studiostefan.astrostudio` | AstroStudio | 🔮 | 🔮 — AstroStudio | duration / min / H:MM (facultative)
`studiostefan.mypoistudio` | MyPoiStudio | 📍 | 📍 — MyPoiStudio | duration / min / H:MM (facultative)
`studiostefan.chinesestudio` | ChineseStudio | 🀄 | 🀄 — ChineseStudio | duration / min / H:MM (facultative)
`studiostefan.neologism` | Neologism | 🔤 | 🔤 — Neologism | duration / min / H:MM (facultative)
`studiostefan.base-de-connaissances` | Base de connaissances | 🌍 | 🌍 — Base de connaissances | duration / min / H:MM (facultative)
`studiostefan.specstudio` | SpecStudio | 📑 | 📑 — SpecStudio | duration / min / H:MM (facultative)
`studiostefan.maintenance-technique` | Maintenance technique | 🛠️ | 🛠️ — Maintenance technique | duration / min / H:MM (facultative)

### Apprentissage — 17 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`apprentissage.formation` | Formation | 🎓 | 🎓 — Formation | duration / min / H:MM (facultative)
`apprentissage.chinois` | Chinois | 🇨🇳 | 🇨🇳 — Chinois | duration / min / H:MM (facultative)
`apprentissage.anglais` | Anglais | 🇬🇧 | 🇬🇧 — Anglais | duration / min / H:MM (facultative)
`apprentissage.autres-langues` | Autres langues | 🗣️ | 🗣️ — Autres langues | duration / min / H:MM (facultative)
`apprentissage.mathematiques` | Mathématiques | 📐 | 📐 — Mathématiques | duration / min / H:MM (facultative)
`apprentissage.sciences` | Sciences | 🔬 | 🔬 — Sciences | duration / min / H:MM (facultative)
`apprentissage.geographie` | Géographie | 🌍 | 🌍 — Géographie | duration / min / H:MM (facultative)
`apprentissage.histoire` | Histoire | 📜 | 📜 — Histoire | duration / min / H:MM (facultative)
`apprentissage.informatique` | Informatique | 💻 | 💻 — Informatique | duration / min / H:MM (facultative)
`apprentissage.intelligence-artificielle` | Intelligence artificielle | 🤖 | 🤖 — Intelligence artificielle | duration / min / H:MM (facultative)
`apprentissage.astronomie` | Astronomie | 🌌 | 🌌 — Astronomie | duration / min / H:MM (facultative)
`apprentissage.astrologie` | Astrologie | 🔮 | 🔮 — Astrologie | duration / min / H:MM (facultative)
`apprentissage.theorie-musicale` | Théorie musicale | 🎼 | 🎼 — Théorie musicale | duration / min / H:MM (facultative)
`apprentissage.connaissance-du-the` | Connaissance du thé | 🍵 | 🍵 — Connaissance du thé | duration / min / H:MM (facultative)
`apprentissage.culture-generale` | Culture générale | 🧠 | 🧠 — Culture générale | duration / min / H:MM (facultative)
`apprentissage.exercices-et-revisions` | Exercices et révisions | 📝 | 📝 — Exercices et révisions | duration / min / H:MM (facultative)
`apprentissage.espagnol` | Espagnol | 🇪🇸 | 🇪🇸 — Espagnol | duration / min / H:MM (facultative)

### Alimentation — 13 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`alimentation.the` | Thé | 🍵 | 🍵 — Thé | — (facultative)
`alimentation.cafe` | Café | ☕ | ☕ — Café | — (facultative)
`alimentation.petit-dejeuner` | Petit-déjeuner | 🥐 | 🥐 — Petit-déjeuner | — (facultative)
`alimentation.dejeuner` | Déjeuner | 🍽️ | 🍽️ — Déjeuner | — (facultative)
`alimentation.diner` | Dîner | 🥘 | 🥘 — Dîner | — (facultative)
`alimentation.collation` | Collation | 🍎 | 🍎 — Collation | — (facultative)
`alimentation.restaurant` | Restaurant | 🍴 | 🍴 — Restaurant | — (facultative)
`alimentation.repas-a-emporter` | Repas à emporter | 🥡 | 🥡 — Repas à emporter | — (facultative)
`alimentation.cuisine` | Cuisine | 👨‍🍳 | 👨‍🍳 — Cuisine | — (facultative)
`alimentation.repas-equilibre` | Repas équilibré | 🥗 | 🥗 — Repas équilibré | — (facultative)
`alimentation.patisserie` | Pâtisserie | 🍰 | 🍰 — Pâtisserie | — (facultative)
`alimentation.gourmandise` | Gourmandise | 🍫 | 🍫 — Gourmandise | — (facultative)
`alimentation.hydratation` | Hydratation | 💧 | 💧 — Hydratation | decimal / L (facultative)

### Maison et quotidien — 18 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`maison-et-quotidien.courses` | Courses | 🛒 | 🛒 — Courses | — (facultative)
`maison-et-quotidien.menage` | Ménage | 🧹 | 🧹 — Ménage | — (facultative)
`maison-et-quotidien.lessive` | Lessive | 🧺 | 🧺 — Lessive | — (facultative)
`maison-et-quotidien.repassage` | Repassage | 👕 | 👕 — Repassage | — (facultative)
`maison-et-quotidien.changement-des-draps` | Changement des draps | 🛏️ | 🛏️ — Changement des draps | — (facultative)
`maison-et-quotidien.vaisselle` | Vaisselle | 🧽 | 🧽 — Vaisselle | — (facultative)
`maison-et-quotidien.bricolage` | Bricolage | 🛠️ | 🛠️ — Bricolage | — (facultative)
`maison-et-quotidien.reparation` | Réparation | 🔧 | 🔧 — Réparation | — (facultative)
`maison-et-quotidien.reception-de-colis` | Réception de colis | 📦 | 📦 — Réception de colis | — (facultative)
`maison-et-quotidien.envoi-de-colis` | Envoi de colis | 📮 | 📮 — Envoi de colis | — (facultative)
`maison-et-quotidien.shopping` | Shopping | 🛍️ | 🛍️ — Shopping | — (facultative)
`maison-et-quotidien.amenagement` | Aménagement | 🪑 | 🪑 — Aménagement | — (facultative)
`maison-et-quotidien.poubelles` | Poubelles | 🗑️ | 🗑️ — Poubelles | — (facultative)
`maison-et-quotidien.entretien-du-logement` | Entretien du logement | 🧰 | 🧰 — Entretien du logement | — (facultative)
`maison-et-quotidien.rangement` | Rangement | 🗂️ | 🗂️ — Rangement | — (facultative)
`maison-et-quotidien.jardinage` | Jardinage | 🌱 | 🌱 — Jardinage | — (facultative)
`maison-et-quotidien.litiere` | Litière | 🧹 | 🧹 — Litière | — (facultative)
`maison-et-quotidien.nourriture-asia` | Nourriture Asia | 🐱 | 🐱 — Nourriture Asia | — (facultative)

### Soins personnels — 10 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`soins-personnels.coiffeur` | Coiffeur | 💇 | 💇 — Coiffeur | — (facultative)
`soins-personnels.rasage` | Rasage | 🪒 | 🪒 — Rasage | — (facultative)
`soins-personnels.massage` | Massage | 💆 | 💆 — Massage | — (facultative)
`soins-personnels.bain` | Bain | 🛁 | 🛁 — Bain | — (facultative)
`soins-personnels.douche` | Douche | 🚿 | 🚿 — Douche | — (facultative)
`soins-personnels.soins-de-la-peau` | Soins de la peau | 🧴 | 🧴 — Soins de la peau | — (facultative)
`soins-personnels.soins-des-pieds` | Soins des pieds | 🦶 | 🦶 — Soins des pieds | — (facultative)
`soins-personnels.relaxation` | Relaxation | 🧘 | 🧘 — Relaxation | duration / min / H:MM (facultative)
`soins-personnels.meditation` | Méditation | 🧘‍♂️ | 🧘‍♂️ — Méditation | duration / min / H:MM (facultative)
`soins-personnels.coherence-cardiaque` | Cohérence cardiaque | 🫀 | 🫀 — Cohérence cardiaque | duration / min / H:MM (facultative)

### Vie sociale — 12 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`vie-sociale.amis` | Amis | 👥 | 👥 — Amis | — (facultative)
`vie-sociale.famille` | Famille | 👪 | 👪 — Famille | — (facultative)
`vie-sociale.visite` | Visite | 🏡 | 🏡 — Visite | — (facultative)
`vie-sociale.invitation` | Invitation | 💌 | 💌 — Invitation | — (facultative)
`vie-sociale.appel-telephonique` | Appel téléphonique | 📞 | 📞 — Appel téléphonique | — (facultative)
`vie-sociale.appel-video` | Appel vidéo | 📹 | 📹 — Appel vidéo | — (facultative)
`vie-sociale.discussion` | Discussion | 💬 | 💬 — Discussion | — (facultative)
`vie-sociale.rencontre` | Rencontre | 🤝 | 🤝 — Rencontre | — (facultative)
`vie-sociale.soiree-entre-amis` | Soirée entre amis | 🎉 | 🎉 — Soirée entre amis | — (facultative)
`vie-sociale.repas-entre-amis` | Repas entre amis | 🍽️ | 🍽️ — Repas entre amis | — (facultative)
`vie-sociale.soutien-et-entraide` | Soutien et entraide | 🫂 | 🫂 — Soutien et entraide | — (facultative)
`vie-sociale.rendez-vous-amoureux` | Rendez-vous amoureux | ❤️ | ❤️ — Rendez-vous amoureux | — (facultative)

### Fêtes et célébrations — 14 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`fetes-et-celebrations.anniversaire` | Anniversaire | 🎂 | 🎂 — Anniversaire | — (facultative)
`fetes-et-celebrations.fete-du-prenom` | Fête du prénom | 💐 | 💐 — Fête du prénom | — (facultative)
`fetes-et-celebrations.noel` | Noël | 🎄 | 🎄 — Noël | — (facultative)
`fetes-et-celebrations.nouvel-an` | Nouvel An | 🎆 | 🎆 — Nouvel An | — (facultative)
`fetes-et-celebrations.paques` | Pâques | 🐣 | 🐣 — Pâques | — (facultative)
`fetes-et-celebrations.nouvel-an-chinois` | Nouvel An chinois | 🧧 | 🧧 — Nouvel An chinois | — (facultative)
`fetes-et-celebrations.halloween` | Halloween | 🎃 | 🎃 — Halloween | — (facultative)
`fetes-et-celebrations.fete-nationale` | Fête nationale | 🇫🇷 | 🇫🇷 — Fête nationale | — (facultative)
`fetes-et-celebrations.saint-valentin` | Saint-Valentin | 💝 | 💝 — Saint-Valentin | — (facultative)
`fetes-et-celebrations.cadeau` | Cadeau | 🎁 | 🎁 — Cadeau | — (facultative)
`fetes-et-celebrations.mariage` | Mariage | 💍 | 💍 — Mariage | — (facultative)
`fetes-et-celebrations.celebration` | Célébration | 🥳 | 🥳 — Célébration | — (facultative)
`fetes-et-celebrations.jour-ferie` | Jour férié | 📅 | 📅 — Jour férié | — (facultative)
`fetes-et-celebrations.commemoration` | Commémoration | 🕯️ | 🕯️ — Commémoration | — (facultative)

### Déplacements — 12 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`deplacements.train` | Train | 🚆 | 🚆 — Train | — (facultative)
`deplacements.metro` | Métro | 🚇 | 🚇 — Métro | — (facultative)
`deplacements.tramway` | Tramway | 🚊 | 🚊 — Tramway | — (facultative)
`deplacements.bus` | Bus | 🚌 | 🚌 — Bus | — (facultative)
`deplacements.taxi-vtc` | Taxi / VTC | 🚕 | 🚕 — Taxi / VTC | — (facultative)
`deplacements.voiture-passager` | Voiture (passager) | 🚗 | 🚗 — Voiture (passager) | — (facultative)
`deplacements.trajet-a-pied` | Trajet à pied | 🚶 | 🚶 — Trajet à pied | — (facultative)
`deplacements.trajet-a-velo` | Trajet à vélo | 🚲 | 🚲 — Trajet à vélo | — (facultative)
`deplacements.avion` | Avion | ✈️ | ✈️ — Avion | — (facultative)
`deplacements.bateau` | Bateau | 🚢 | 🚢 — Bateau | — (facultative)
`deplacements.reservation-de-transport` | Réservation de transport | 🎫 | 🎫 — Réservation de transport | — (facultative)
`deplacements.retard-de-transport` | Retard de transport | ⏳ | ⏳ — Retard de transport | — (facultative)

### Voyages et vacances — 14 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`voyages-et-vacances.vacances` | Vacances | 🏖️ | 🏖️ — Vacances | — (facultative)
`voyages-et-vacances.hotel` | Hôtel | 🏨 | 🏨 — Hôtel | — (facultative)
`voyages-et-vacances.sejour` | Séjour | 🧳 | 🧳 — Séjour | — (facultative)
`voyages-et-vacances.excursion` | Excursion | 🗺️ | 🗺️ — Excursion | — (facultative)
`voyages-et-vacances.visite-de-ville` | Visite de ville | 🏙️ | 🏙️ — Visite de ville | — (facultative)
`voyages-et-vacances.visite-de-monument` | Visite de monument | 🏰 | 🏰 — Visite de monument | — (facultative)
`voyages-et-vacances.montagne` | Montagne | 🏔️ | 🏔️ — Montagne | — (facultative)
`voyages-et-vacances.bord-de-mer` | Bord de mer | 🌊 | 🌊 — Bord de mer | — (facultative)
`voyages-et-vacances.campagne` | Campagne | 🌳 | 🌳 — Campagne | — (facultative)
`voyages-et-vacances.tourisme` | Tourisme | 📸 | 📸 — Tourisme | — (facultative)
`voyages-et-vacances.preparation-de-voyage` | Préparation de voyage | 🗓️ | 🗓️ — Préparation de voyage | — (facultative)
`voyages-et-vacances.reservation` | Réservation | 🎫 | 🎫 — Réservation | — (facultative)
`voyages-et-vacances.arrivee` | Arrivée | 🛎️ | 🛎️ — Arrivée | — (facultative)
`voyages-et-vacances.depart` | Départ | 👋 | 👋 — Départ | — (facultative)

### Administratif et finances — 16 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`administratif-et-finances.banque` | Banque | 🏦 | 🏦 — Banque | — (facultative)
`administratif-et-finances.revenus` | Revenus | 💰 | 💰 — Revenus | decimal / € (facultative)
`administratif-et-finances.paiement` | Paiement | 💳 | 💳 — Paiement | decimal / € (facultative)
`administratif-et-finances.depense-exceptionnelle` | Dépense exceptionnelle | 💸 | 💸 — Dépense exceptionnelle | decimal / € (facultative)
`administratif-et-finances.epargne` | Épargne | 📈 | 📈 — Épargne | decimal / € (facultative)
`administratif-et-finances.gestion-du-budget` | Gestion du budget | 📊 | 📊 — Gestion du budget | — (facultative)
`administratif-et-finances.facture` | Facture | 🧾 | 🧾 — Facture | decimal / € (facultative)
`administratif-et-finances.impots` | Impôts | 🏛️ | 🏛️ — Impôts | — (facultative)
`administratif-et-finances.assurance` | Assurance | 🛡️ | 🛡️ — Assurance | — (facultative)
`administratif-et-finances.mutuelle` | Mutuelle | 🏥 | 🏥 — Mutuelle | — (facultative)
`administratif-et-finances.demarche-administrative` | Démarche administrative | 📑 | 📑 — Démarche administrative | — (facultative)
`administratif-et-finances.courrier` | Courrier | ✉️ | ✉️ — Courrier | — (facultative)
`administratif-et-finances.contrat` | Contrat | 🖊️ | 🖊️ — Contrat | — (facultative)
`administratif-et-finances.abonnement` | Abonnement | 🔄 | 🔄 — Abonnement | — (facultative)
`administratif-et-finances.classement-administratif` | Classement administratif | 📁 | 📁 — Classement administratif | — (facultative)
`administratif-et-finances.remboursement` | Remboursement | 💶 | 💶 — Remboursement | decimal / € (facultative)

### Animaux — 12 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`animaux.veterinaire` | Vétérinaire | 🩺 | 🩺 — Vétérinaire | — (facultative)
`animaux.vaccination` | Vaccination | 💉 | 💉 — Vaccination | — (facultative)
`animaux.traitement` | Traitement | 💊 | 💊 — Traitement | — (facultative)
`animaux.sante-animale` | Santé animale | 🐱 | 🐱 — Santé animale | — (facultative)
`animaux.poids-animal` | Poids animal | ⚖️ | ⚖️ — Poids animal | decimal / kg (facultative)
`animaux.brossage` | Brossage | 🪮 | 🪮 — Brossage | — (facultative)
`animaux.soins` | Soins | 🐾 | 🐾 — Soins | — (facultative)
`animaux.jeux` | Jeux | 🧸 | 🧸 — Jeux | — (facultative)
`animaux.moment-calin` | Moment câlin | 😻 | 😻 — Moment câlin | — (facultative)
`animaux.achats-pour-animaux` | Achats pour animaux | 📦 | 📦 — Achats pour animaux | — (facultative)
`animaux.garde-d-animaux` | Garde d'animaux | 🏡 | 🏡 — Garde d'animaux | — (facultative)
`animaux.anniversaire-animal` | Anniversaire animal | 🎂 | 🎂 — Anniversaire animal | — (facultative)

### Météo et nature — 14 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`meteo-et-nature.ensoleille` | Ensoleillé | ☀️ | ☀️ — Ensoleillé | — (facultative)
`meteo-et-nature.eclaircies` | Éclaircies | 🌤️ | 🌤️ — Éclaircies | — (facultative)
`meteo-et-nature.couvert` | Couvert | ☁️ | ☁️ — Couvert | — (facultative)
`meteo-et-nature.pluie` | Pluie | 🌧️ | 🌧️ — Pluie | — (facultative)
`meteo-et-nature.orage` | Orage | ⛈️ | ⛈️ — Orage | — (facultative)
`meteo-et-nature.neige` | Neige | ❄️ | ❄️ — Neige | — (facultative)
`meteo-et-nature.brouillard` | Brouillard | 🌫️ | 🌫️ — Brouillard | — (facultative)
`meteo-et-nature.vent-fort` | Vent fort | 💨 | 💨 — Vent fort | — (facultative)
`meteo-et-nature.forte-chaleur` | Forte chaleur | 🥵 | 🥵 — Forte chaleur | — (facultative)
`meteo-et-nature.grand-froid` | Grand froid | 🥶 | 🥶 — Grand froid | — (facultative)
`meteo-et-nature.temperature` | Température | 🌡️ | 🌡️ — Température | decimal / °C (facultative)
`meteo-et-nature.arc-en-ciel` | Arc-en-ciel | 🌈 | 🌈 — Arc-en-ciel | — (facultative)
`meteo-et-nature.lever-du-soleil` | Lever du soleil | 🌅 | 🌅 — Lever du soleil | — (facultative)
`meteo-et-nature.coucher-du-soleil` | Coucher du soleil | 🌇 | 🌇 — Coucher du soleil | — (facultative)

### Astronomie — 13 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`astronomie.phase-lunaire` | Phase lunaire | 🌑 | 🌑 — Nouvelle Lune ; 🌒 — Premier croissant ; 🌓 — Premier quartier ; 🌔 — Gibbeuse croissante ; 🌕 — Pleine Lune ; 🌖 — Gibbeuse décroissante ; 🌗 — Dernier quartier ; 🌘 — Dernier croissant | — (facultative)
`astronomie.observation-de-la-lune` | Observation de la Lune | 🌙 | 🌙 — Observation de la Lune | — (facultative)
`astronomie.observation-planetaire` | Observation planétaire | 🪐 | 🪐 — Observation planétaire | — (facultative)
`astronomie.observation-des-etoiles` | Observation des étoiles | ⭐ | ⭐ — Observation des étoiles | — (facultative)
`astronomie.etoiles-filantes` | Étoiles filantes | ☄️ | ☄️ — Étoiles filantes | — (facultative)
`astronomie.observation-du-ciel` | Observation du ciel | 🌌 | 🌌 — Observation du ciel | — (facultative)
`astronomie.observation-au-telescope` | Observation au télescope | 🔭 | 🔭 — Observation au télescope | — (facultative)
`astronomie.eclipse-lunaire` | Éclipse lunaire | 🌘 | 🌘 — Éclipse lunaire | — (facultative)
`astronomie.eclipse-solaire` | Éclipse solaire | 🌒 | 🌒 — Éclipse solaire | — (facultative)
`astronomie.passage-de-l-iss` | Passage de l'ISS | 🛰️ | 🛰️ — Passage de l'ISS | — (facultative)
`astronomie.solstice` | Solstice | 🌞 | 🌞 — Solstice | — (facultative)
`astronomie.equinoxe` | Équinoxe | 🍂 | 🍂 — Équinoxe | — (facultative)
`astronomie.conjonction-planetaire` | Conjonction planétaire | ✨ | ✨ — Conjonction planétaire | — (facultative)

### Vie numérique — 12 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`vie-numerique.temps-d-ecran` | Temps d'écran | 📱 | 📱 — Temps d'écran | duration / min / H:MM (facultative)
`vie-numerique.temps-sur-ordinateur` | Temps sur ordinateur | 💻 | 💻 — Temps sur ordinateur | duration / min / H:MM (facultative)
`vie-numerique.navigation-internet` | Navigation Internet | 🌐 | 🌐 — Navigation Internet | — (facultative)
`vie-numerique.messagerie` | Messagerie | 💬 | 💬 — Messagerie | — (facultative)
`vie-numerique.courrier-electronique` | Courrier électronique | 📧 | 📧 — Courrier électronique | — (facultative)
`vie-numerique.reseaux-sociaux` | Réseaux sociaux | 👥 | 👥 — Réseaux sociaux | — (facultative)
`vie-numerique.conversations-avec-l-ia` | Conversations avec l'IA | 🤖 | 🤖 — Conversations avec l'IA | — (facultative)
`vie-numerique.installation-d-application` | Installation d'application | 📲 | 📲 — Installation d'application | — (facultative)
`vie-numerique.mise-a-jour` | Mise à jour | 🔄 | 🔄 — Mise à jour | — (facultative)
`vie-numerique.sauvegarde` | Sauvegarde | 💾 | 💾 — Sauvegarde | — (facultative)
`vie-numerique.nettoyage-numerique` | Nettoyage numérique | 🗑️ | 🗑️ — Nettoyage numérique | — (facultative)
`vie-numerique.configuration` | Configuration | ⚙️ | ⚙️ — Configuration | — (facultative)

### Autre — 7 catégories

| Clé JSON | Catégorie | Emoji | Valeurs sémantiques (emoji — libellé) | Mesure prédéfinie |
|---|---|---|---|---|
`autre.autre` | Autre | 📌 | 📌 — Autre | — (facultative)
`autre.idee` | Idée | 💡 | 💡 — Idée | — (facultative)
`autre.imprevu` | Imprévu | ⚠️ | ⚠️ — Imprévu | — (facultative)
`autre.evenement-important` | Événement important | ❗ | ❗ — Événement important | — (facultative)
`autre.objectif` | Objectif | 🎯 | 🎯 — Objectif | — (facultative)
`autre.reussite` | Réussite | 🏆 | 🏆 — Réussite | — (facultative)
`autre.souvenir` | Souvenir | 💭 | 💭 — Souvenir | — (facultative)

## Notes d’intégration

- `systemRequired` protège explicitement les catégories **Autre** et **Phase lunaire**. Les catégories système protégées déjà présentes (notamment la météo selon le MDD) ne sont pas supprimées par le seed.
- Les 25 entrées de l’ancien seed déterministe sont reconnues par leurs UUID historiques. Les catégories correspondantes dans le JSON gardent leur identifiant et leur visibilité. Les anciennes catégories hors référentiel sans événement sont retirées ; celles référencées par un événement restent présentes mais inactives afin de préserver l’historique.
- Les valeurs anciennes correspondantes gardent leur identité lorsqu’elles sont reconnues. Les valeurs retirées mais utilisées par des événements restent inactives ; les valeurs inutilisées peuvent être supprimées. Les catégories personnelles créées avec un autre identifiant ne sont pas touchées.
- L’indicateur de la valeur `Modérée` d’**Hyperactivité** est la chaîne composée `⚡⚡` ; le chargement la conserve telle quelle et n’applique pas le filtre des séquences du catalogue standard Unicode.
- Les mesures sont pilotées par la configuration JSON ; aucun comportement ne dépend du nom d’une catégorie. Les durées sont stockées en minutes entières et affichées au format `H:MM`.
