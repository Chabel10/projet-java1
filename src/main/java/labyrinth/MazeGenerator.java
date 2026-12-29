package labyrinth;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Générateur de labyrinthes.
 *
 * <p>Principe (le « robot qui creuse les chemins ») : au départ, toutes les cases
 * sont entourées de murs. Un robot virtuel part de la case de départ, avance au
 * hasard vers une case voisine jamais visitée et casse le mur entre les deux.
 * Quand il est bloqué, il revient en arrière jusqu'à trouver une case qui a encore
 * un voisin non visité. C'est l'algorithme du « retour sur trace » (backtracking).
 *
 * <p>Comme chaque case est visitée exactement une fois, toutes les cases sont reliées :
 * il existe toujours un chemin du départ vers la sortie.
 *
 * <p>Chaque case est un entier dont les bits indiquent la présence d'un mur
 * (voir {@link #HAUT}, {@link #DROITE}, {@link #BAS}, {@link #GAUCHE}).
 */
public final class MazeGenerator {

    /** Bit du mur situé en haut de la case. */
    public static final int HAUT = 1;
    /** Bit du mur situé à droite de la case. */
    public static final int DROITE = 2;
    /** Bit du mur situé en bas de la case. */
    public static final int BAS = 4;
    /** Bit du mur situé à gauche de la case. */
    public static final int GAUCHE = 8;

    private static final int TOUS_LES_MURS = HAUT | DROITE | BAS | GAUCHE;

    private final Random hasard;

    public MazeGenerator() {
        this(new Random());
    }

    /** Constructeur avec générateur aléatoire imposé (utile pour les tests). */
    public MazeGenerator(Random hasard) {
        this.hasard = hasard;
    }

    /**
     * Génère un labyrinthe.
     *
     * @param lignes   nombre de lignes (au moins 2)
     * @param colonnes nombre de colonnes (au moins 2)
     * @return grille [ligne][colonne] de masques de murs
     */
    public int[][] generer(int lignes, int colonnes) {
        if (lignes < 2 || colonnes < 2) {
            throw new IllegalArgumentException("Le labyrinthe doit avoir au moins 2 lignes et 2 colonnes.");
        }

        int[][] murs = new int[lignes][colonnes];
        boolean[][] visite = new boolean[lignes][colonnes];
        for (int[] ligne : murs) {
            java.util.Arrays.fill(ligne, TOUS_LES_MURS);
        }

        // Pile des cases parcourues (pour revenir en arrière), sans récursion
        // afin d'éviter tout dépassement de pile sur de très grands labyrinthes.
        Deque<int[]> pile = new ArrayDeque<>();
        pile.push(new int[] {0, 0});
        visite[0][0] = true;

        while (!pile.isEmpty()) {
            int[] courante = pile.peek();
            int l = courante[0];
            int c = courante[1];

            List<Integer> directions = directionsNonVisitees(l, c, lignes, colonnes, visite);
            if (directions.isEmpty()) {
                pile.pop(); // impasse : le robot recule
                continue;
            }

            int direction = directions.get(hasard.nextInt(directions.size()));
            int nl = l + deltaLigne(direction);
            int nc = c + deltaColonne(direction);

            murs[l][c] &= ~direction;                 // on casse le mur de la case actuelle
            murs[nl][nc] &= ~opposee(direction);      // et celui de la case voisine
            visite[nl][nc] = true;
            pile.push(new int[] {nl, nc});
        }
        return murs;
    }

    private List<Integer> directionsNonVisitees(int l, int c, int lignes, int colonnes, boolean[][] visite) {
        List<Integer> resultat = new ArrayList<>(4);
        for (int d : new int[] {HAUT, DROITE, BAS, GAUCHE}) {
            int nl = l + deltaLigne(d);
            int nc = c + deltaColonne(d);
            if (nl >= 0 && nl < lignes && nc >= 0 && nc < colonnes && !visite[nl][nc]) {
                resultat.add(d);
            }
        }
        Collections.shuffle(resultat, hasard);
        return resultat;
    }

    /** Variation de ligne pour une direction donnée. */
    public static int deltaLigne(int direction) {
        return direction == HAUT ? -1 : direction == BAS ? 1 : 0;
    }

    /** Variation de colonne pour une direction donnée. */
    public static int deltaColonne(int direction) {
        return direction == GAUCHE ? -1 : direction == DROITE ? 1 : 0;
    }

    /** Direction opposée (HAUT ↔ BAS, GAUCHE ↔ DROITE). */
    public static int opposee(int direction) {
        switch (direction) {
            case HAUT: return BAS;
            case BAS: return HAUT;
            case GAUCHE: return DROITE;
            default: return GAUCHE;
        }
    }

    /**
     * Calcule la longueur du chemin le plus court (en nombre de pas) entre deux cases,
     * par un parcours en largeur. Sert à comparer le score de l'enfant au meilleur chemin.
     *
     * @return nombre de pas, ou -1 si aucun chemin n'existe
     */
    public static int cheminLePlusCourt(int[][] murs, int ligneDepart, int colonneDepart,
                                        int ligneArrivee, int colonneArrivee) {
        int lignes = murs.length;
        int colonnes = murs[0].length;
        int[][] distance = new int[lignes][colonnes];
        for (int[] ligne : distance) {
            java.util.Arrays.fill(ligne, -1);
        }
        Deque<int[]> file = new ArrayDeque<>();
        file.add(new int[] {ligneDepart, colonneDepart});
        distance[ligneDepart][colonneDepart] = 0;

        while (!file.isEmpty()) {
            int[] case_ = file.poll();
            int l = case_[0];
            int c = case_[1];
            if (l == ligneArrivee && c == colonneArrivee) {
                return distance[l][c];
            }
            for (int d : new int[] {HAUT, DROITE, BAS, GAUCHE}) {
                if ((murs[l][c] & d) != 0) {
                    continue; // mur : on ne passe pas
                }
                int nl = l + deltaLigne(d);
                int nc = c + deltaColonne(d);
                if (nl >= 0 && nl < lignes && nc >= 0 && nc < colonnes && distance[nl][nc] < 0) {
                    distance[nl][nc] = distance[l][c] + 1;
                    file.add(new int[] {nl, nc});
                }
            }
        }
        return -1;
    }
}
