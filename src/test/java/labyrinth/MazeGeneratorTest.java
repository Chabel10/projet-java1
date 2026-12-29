package labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MazeGeneratorTest {

    @Test
    void laSortieEstToujoursAtteignable() {
        MazeGenerator generateur = new MazeGenerator(new Random(42));
        for (int taille = 3; taille <= 30; taille++) {
            int[][] murs = generateur.generer(taille, taille);
            int pas = MazeGenerator.cheminLePlusCourt(murs, 0, 0, taille - 1, taille - 1);
            assertTrue(pas >= 2 * (taille - 1), "Chemin introuvable pour " + taille + "x" + taille);
        }
    }

    @Test
    void lesMursSontCoherentsEntreCasesVoisines() {
        int[][] murs = new MazeGenerator(new Random(7)).generer(8, 8);
        for (int l = 0; l < 8; l++) {
            for (int c = 0; c < 7; c++) {
                boolean droite = (murs[l][c] & MazeGenerator.DROITE) != 0;
                boolean gaucheVoisin = (murs[l][c + 1] & MazeGenerator.GAUCHE) != 0;
                assertEquals(droite, gaucheVoisin);
            }
        }
    }

    @Test
    void lesBordsSontFermes() {
        int[][] murs = new MazeGenerator().generer(5, 5);
        for (int i = 0; i < 5; i++) {
            assertTrue((murs[0][i] & MazeGenerator.HAUT) != 0);
            assertTrue((murs[4][i] & MazeGenerator.BAS) != 0);
            assertTrue((murs[i][0] & MazeGenerator.GAUCHE) != 0);
            assertTrue((murs[i][4] & MazeGenerator.DROITE) != 0);
        }
    }

    @Test
    void laGrilleGrandiANiveauSuperieur() {
        GameModel modele = new GameModel();
        assertEquals(4, modele.getLignes());
        modele.niveauSuivant();
        assertEquals(5, modele.getLignes());
        assertEquals(5, modele.getColonnes());
        modele.niveauSuivant();
        assertEquals(6, modele.getLignes());
    }

    @Test
    void ondeNePeutPasTraverserUnMur() {
        GameModel modele = new GameModel();
        // Le haut de la case de départ est toujours un mur (bord de la grille)
        assertFalse(modele.deplacer(MazeGenerator.HAUT));
        assertEquals(0, modele.getPas());
    }

    @Test
    void sauvegardeEtChargementConserventLaPartie() throws Exception {
        GameModel modele = new GameModel();
        modele.niveauSuivant();
        Path fichier = Files.createTempFile("labyrinth", ".ser");
        modele.sauvegarder(fichier);
        GameModel charge = GameModel.charger(fichier);
        assertEquals(modele.getNiveau(), charge.getNiveau());
        assertEquals(modele.getLignes(), charge.getLignes());
        for (int l = 0; l < modele.getLignes(); l++) {
            for (int c = 0; c < modele.getColonnes(); c++) {
                assertEquals(modele.getMurs(l, c), charge.getMurs(l, c));
            }
        }
        Files.deleteIfExists(fichier);
    }
}
