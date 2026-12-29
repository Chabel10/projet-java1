# Labyrinth Évolutif (JavaFX)

Jeu de labyrinthe éducatif pour enfants. À chaque victoire, la grille grandit (4x4 → 5x5 → 6x6…).

## Prérequis
- JDK 17 ou supérieur
- Maven 3.8+ (ou ouvrir le dossier dans IntelliJ IDEA / Eclipse comme projet Maven)

## Lancer le jeu
```
mvn javafx:run
```
Lancer les tests : `mvn test`

## Commandes
- Flèches du clavier ou clic de souris (l'avatar fait un pas vers l'endroit cliqué)
- Boutons : Sauvegarder, Charger, Nouvelle partie, choix du personnage
- Sauvegarde : fichier `~/.labyrinth/partie.ser` (sérialisation Java)

## Structure
- `MazeGenerator.java` : algorithme du « robot qui creuse » (retour sur trace), chemin toujours possible
- `GameModel.java` : niveau, score, pas, grille, position de l'avatar, sauvegarde/chargement
- `LabyrinthApp.java` : fenêtre JavaFX, clavier/souris, dessin adaptatif, « Bravo ! » et confettis

## Score
100 points par niveau, moins 5 par pas inutile (minimum 10). Le plus court chemin est calculé par un parcours en largeur.
