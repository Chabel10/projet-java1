package labyrinth;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Modèle du jeu : stocke le niveau, le score, le nombre de pas, la taille de la grille,
 * la position de l'avatar et la structure du labyrinthe.
 *
 * <p>La classe est {@link Serializable} : une partie en cours peut être sauvegardée
 * dans un fichier puis rechargée (persistance des données).
 */
public class GameModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Taille de la grille au niveau 1 (4x4), puis +1 à chaque niveau. */
    public static final int TAILLE_NIVEAU_1 = 4;

    private int niveau;
    private int lignes;
    private int colonnes;
    private int[][] murs;

    /** Position de l'avatar (ligne, colonne). */
    private int ligne;
    private int colonne;

    private int pas;
    private int score;
    private int pasMinimum;

    private transient MazeGenerator generateur = new MazeGenerator();

    public GameModel() {
        nouvellePartie();
    }

    /** Recommence tout depuis le niveau 1, score à zéro. */
    public void nouvellePartie() {
        niveau = 1;
        score = 0;
        genererNiveau();
    }

    /** Passe au niveau suivant : la grille gagne une ligne et une colonne. */
    public void niveauSuivant() {
        niveau++;
        genererNiveau();
    }

    private void genererNiveau() {
        if (generateur == null) {
            generateur = new MazeGenerator();
        }
        lignes = TAILLE_NIVEAU_1 + niveau - 1;
        colonnes = lignes;
        murs = generateur.generer(lignes, colonnes);
        ligne = 0;
        colonne = 0;
        pas = 0;
        pasMinimum = MazeGenerator.cheminLePlusCourt(murs, 0, 0, lignes - 1, colonnes - 1);
    }

    /**
     * Essaie de déplacer l'avatar dans une direction.
     *
     * @param direction {@link MazeGenerator#HAUT}, {@link MazeGenerator#DROITE},
     *                  {@link MazeGenerator#BAS} ou {@link MazeGenerator#GAUCHE}
     * @return {@code true} si l'avatar a bougé, {@code false} s'il y a un mur
     */
    public boolean deplacer(int direction) {
        if (estGagne() || (murs[ligne][colonne] & direction) != 0) {
            return false;
        }
        ligne += MazeGenerator.deltaLigne(direction);
        colonne += MazeGenerator.deltaColonne(direction);
        pas++;
        return true;
    }

    /** Vrai quand l'avatar est sur la case de sortie (en bas à droite). */
    public boolean estGagne() {
        return ligne == lignes - 1 && colonne == colonnes - 1;
    }

    /**
     * Ajoute les points du niveau terminé : 100 points moins 5 par pas inutile,
     * avec un minimum de 10 points pour encourager l'enfant dans tous les cas.
     *
     * @return les points gagnés à ce niveau
     */
    public int validerNiveau() {
        int pasEnTrop = Math.max(0, pas - pasMinimum);
        int points = Math.max(10, 100 - 5 * pasEnTrop);
        score += points;
        return points;
    }

    // ----- Accesseurs -----

    public int getNiveau() { return niveau; }
    public int getLignes() { return lignes; }
    public int getColonnes() { return colonnes; }
    public int getLigne() { return ligne; }
    public int getColonne() { return colonne; }
    public int getPas() { return pas; }
    public int getScore() { return score; }
    public int getPasMinimum() { return pasMinimum; }

    /** Retourne le masque de murs d'une case (voir les constantes de {@link MazeGenerator}). */
    public int getMurs(int l, int c) { return murs[l][c]; }

    // ----- Sauvegarde / chargement -----

    /** Sauvegarde la partie en cours dans un fichier (sérialisation Java). */
    public void sauvegarder(Path fichier) throws IOException {
        if (fichier.getParent() != null) {
            Files.createDirectories(fichier.getParent());
        }
        try (ObjectOutputStream sortie = new ObjectOutputStream(Files.newOutputStream(fichier))) {
            sortie.writeObject(this);
        }
    }

    /** Charge une partie précédemment sauvegardée. */
    public static GameModel charger(Path fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream entree = new ObjectInputStream(Files.newInputStream(fichier))) {
            return (GameModel) entree.readObject();
        }
    }
}
