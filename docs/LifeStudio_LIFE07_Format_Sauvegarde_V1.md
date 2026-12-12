# LifeStudio — LIFE07 — Contrat du format de sauvegarde V1.0

## Statut

Contrat technique de LIFE07, format indépendant de la version applicative et du schéma Room. LIFE07 a été validé par Stefan le 12 décembre 2026. Le format est `1.0`. À la validation LIFE07, l’application était en `0.6.0`; après LIFE06, la version applicative est `0.7.0` et le schéma Room reste `9` après la migration additive LIFE06.

## Archive

Une archive est un ZIP standard non chiffré contenant :

- `manifest.json` : origine, versions, type, date ISO-8601, inventaire de fichiers, empreintes SHA-256 et compteurs.
- `data.json` : DTO de transfert pour familles, catégories, valeurs, récents, événements, règles de récurrence, exceptions, notes, images, bilans, configuration du bilan, localisations automatiques et météo consolidée.
- `preferences.json` : snapshot typé des préférences portables.
- `images/<nom-relatif>` : fichiers image personnels référencés par les notes.

Les structures JSON sont des contrats d’échange : elles ne reflètent pas directement les tables physiques Room. Les identifiants et relations sont conservés. Les images sont copiées sans recompression lors de la sauvegarde ; leur nom relatif, MIME, dimensions, taille et date d’import sont dans les métadonnées. Le Markdown n’est pas réécrit.

## Périmètre des préférences

Les préférences DataStore sont sérialisées avec un préfixe de type (`B:`, `I:`, `S:`, `SS:`). La sélection du mode démonstration, les URI SAF dépendantes de l’appareil, les autorisations Android et l’état technique du dernier traitement ne sont pas importés comme données portables. Les réglages métier de sauvegarde automatique (activation, fréquence, heure, jour, rétention) font partie du snapshot ; les destinations et le suivi des exécutions restent locaux. Après restauration, une destination locale existante est conservée seulement si l’appareil la possède encore, et l’automatisation est désactivée si aucune destination n’est disponible.

## Intégrité et limites de lecture

Le manifeste est le point d’entrée. Chaque fichier de données et image listé est vérifié par SHA-256. Cette empreinte contrôle l’intégrité accidentelle, sans fournir d’authenticité cryptographique. Les archives étrangères à `com.studiostefan.lifestudio`, les versions de format inconnues, les relations invalides, les noms ambigus, les chemins absolus, les traversées et les entrées non déclarées sont refusés.

Limites de la version actuelle : 20 000 entrées ZIP au maximum, 200 Mio par entrée et 1 Gio décompressé au total ; la copie compressée importée est également bornée à 1 Gio. Le format n’a ni signature ni chiffrement. Une restauration d’une autre version n’est acceptée que si cette version comprend explicitement le format 1.0.

## Cohérence et restauration

L’archive est écrite dans un fichier temporaire privé, puis relue et validée avant d’être remise au fournisseur. Les compteurs du récapitulatif proviennent du snapshot exporté. Les fournisseurs de documents sont testés pour création, lecture, écriture, énumération et suppression avant d’être retenus en sauvegarde automatique.

Avant remplacement, une archive complète de sécurité des données personnelles actuelles est créée et validée dans l’espace privé. Les images restaurées sont préparées dans un répertoire temporaire ; les fichiers, Room et DataStore sont remplacés sous un journal durable. Un marqueur de commit distingue le remplacement complet de la phase à annuler. Au redémarrage, une restauration interrompue sans marqueur est rétablie depuis la sauvegarde de sécurité ; une opération déjà validée termine le rangement. Après une restauration réussie, une seule sauvegarde de sécurité est proposée pour annulation. L’annulation réussie consomme cette archive.

L’exclusion applicative sérialise les sauvegardes manuelles, automatiques, restaurations et récupérations. Room effectue le remplacement de ses entités transactionnellement ; les préférences DataStore sont remplacées dans une édition atomique. La démonstration, sa base et ses images ne sont pas modifiées.

## Planification et rétention

La sauvegarde automatique est planifiée avec WorkManager comme travail différable, recalculé après chaque tentative. L’heure souhaitée n’est pas une garantie d’exécution exacte. L’empreinte des fichiers et préférences exportés évite de répéter une sauvegarde si le contenu sauvegardé n’a pas changé. Après écriture et vérification réussies, la rétention ne supprime que les fichiers dont le nom suit la convention LifeStudio automatique **et** dont le manifeste valide indique `AUTOMATIC`. Les sauvegardes manuelles et les fichiers étrangers sont ignorés.

Les URI et capacités SAF varient selon le fournisseur et le téléphone. Aucune compatibilité automatique avec Google Drive ou exécution exacte sous Doze n’est garantie ; aucun connecteur distant spécifique n’est fourni. Android peut aussi limiter les notifications d’échec lorsque la permission de notification est refusée.

## Extension LIFE06 — format 1.0

LIFE06 ajoute à `data.json` deux listes optionnelles, `automaticLocations` et `consolidatedWeather`, avec `[]` comme valeur par défaut. Les anciennes archives 1.0 qui ne contiennent pas ces propriétés restent lisibles par la version actuelle. La météo non consolidée (prévisions et caches) et les résultats astronomiques recalculables sont exclus. L’historique quotidien du temps d’écran est déjà représenté par les événements avec leur source automatique. Les réglages automatiques sont transportés dans `preferences.json`; les autorisations d’utilisation Android ne le sont pas.

Le format reste en version 1.0 : les nouveaux champs sont facultatifs et l’import des anciens payloads est couvert par un test. Le lecteur de la version actuelle ne garantit pas la lecture par une ancienne version de l’application qui rejetterait les propriétés JSON inconnues. Le schéma Room 9 est indépendant de la version du format d’archive.

## Modèles et code

Les modèles de sauvegarde se trouvent dans `app/src/main/java/com/studiostefan/lifestudio/feature/backup/BackupFormat.kt`. Toute évolution incompatible devra augmenter indépendamment `formatVersion`, garder les lecteurs des formats antérieurs lorsque possible et fournir les valeurs par défaut nécessaires. Les données utilisateur ne doivent jamais être remplacées par un seed de démonstration en cas de champ invalide.
