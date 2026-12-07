# LifeStudio — Suivi des lots

## LIFE01 — Socle applicatif et navigation calendaire

**Statut : clôturé**  
**Validation fonctionnelle et graphique :** recette Xiaomi validée à 100 % par Stefan.  
**Clôture :** approuvée par Gepetto.

Le lot couvre le socle Android, le Design System Compose fondé sur FIGMA01, la persistance Room, les données de démonstration explicitement activables, la navigation et les vues Jour, Semaine et Mois. LIFE01 est livré sous le tag local `0.1.0` et le commit `feat: LIFE01 - Calendar foundation and validated Figma UI`.

## Dettes techniques reportées

| Référence | Point | Traitement prévu | Échéance / condition |
|---|---|---|---|
| TECH-TEST01 | Difficultés d’exécution des tests instrumentés liées à ADB. Non bloquant pour la clôture LIFE01. | Résoudre dans le chantier transversal TECH-TEST01 et rétablir l’exécution instrumentée. | Chantier transversal, selon son plan. |
| LIFE-TECH01 | Calcul complet des jours fériés mobiles et régionaux. | Étendre le calcul des jours fériés au-delà des dates fixes actuellement prises en charge. | À traiter avant la livraison V1. |

Aucune fonctionnalité LIFE02 n’est ouverte par cette clôture. Les arbitrages D01 à D15 du modèle de données restent suivis progressivement dans les lots concernés.
