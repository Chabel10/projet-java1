package labyrinth;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

/**
 * Fenêtre principale du jeu « Labyrinth Évolutif ».
 *
 * <p>Elle lance le jeu, écoute le clavier (flèches) et la souris (clics),
 * affiche le niveau, le nombre de pas et le score en gros caractères, et dessine
 * le labyrinthe en adaptant automatiquement la taille des cases à la fenêtre.
 */
public class LabyrinthApp extends Application {

    /** Fichier de sauvegarde dans le dossier personnel de l'utilisateur. */
    private static final Path FICHIER_SAUVEGARDE =
            Paths.get(System.getProperty("user.home"), ".labyrinth", "partie.ser");

    /** Durée de la fête (confettis + « Bravo ! ») en nanosecondes. */
    private static final long DUREE_FETE = 2_500_000_000L;

    private static final Color FOND = Color.web("#fff8e1");
    private static final Color MUR = Color.web("#5d4037");
    private static final Color CASE_DEPART = Color.web("#c8e6c9");
    private static final Color CASE_SORTIE = Color.web("#ffe0b2");
    private static final Color[] COULEURS_CONFETTIS = {
            Color.web("#ef5350"), Color.web("#ffca28"), Color.web("#66bb6a"),
            Color.web("#42a5f5"), Color.web("#ab47bc"), Color.web("#ff7043")
    };

    /** Choix de personnages : avatar et objectif associé. */
    private static final String[] PERSONNAGES = {"Lapin 🐰 → 🥕", "Astronaute 🧑‍🚀 → ⭐", "Chat 🐱 → 🐟", "Pirate 🏴‍☠️ → 💎"};
    private static final String[][] EMOJIS = {{"🐰", "🥕"}, {"🧑‍🚀", "⭐"}, {"🐱", "🐟"}, {"🏴‍☠️", "💎"}};

    private GameModel modele = new GameModel();
    private final Random hasard = new Random();

    private Canvas toile;
    private Label etiquetteNiveau;
    private Label etiquettePas;
    private Label etiquetteScore;
    private ChoiceBox<String> choixPersonnage;

    // --- Animation de fête ---
    private boolean enFete = false;
    private long debutFete;
    private int pointsGagnes;
    private final List<double[]> confettis = new ArrayList<>(); // x, y, vitesseX, vitesseY, couleur
    private AnimationTimer animation;

    @Override
    public void start(Stage fenetre) {
        // Barre du haut : niveau, pas, score en gros caractères
        etiquetteNiveau = creerEtiquette();
        etiquettePas = creerEtiquette();
        etiquetteScore = creerEtiquette();
        HBox infos = new HBox(30, etiquetteNiveau, etiquettePas, etiquetteScore);
        infos.setAlignment(Pos.CENTER);

        // Barre du bas : boutons et choix du personnage
        Button boutonSauver = creerBouton("💾 Sauvegarder", this::sauvegarder);
        Button boutonCharger = creerBouton("📂 Charger", this::charger);
        Button boutonNouvelle = creerBouton("🔄 Nouvelle partie", () -> {
            modele.nouvellePartie();
            enFete = false;
            actualiser();
        });
        choixPersonnage = new ChoiceBox<>();
        choixPersonnage.getItems().addAll(PERSONNAGES);
        choixPersonnage.getSelectionModel().selectFirst();
        choixPersonnage.setFocusTraversable(false);
        choixPersonnage.setOnAction(e -> dessiner());
        HBox actions = new HBox(15, choixPersonnage, boutonSauver, boutonCharger, boutonNouvelle);
        actions.setAlignment(Pos.CENTER);
        actions.setPadding(new Insets(10));

        // Zone de dessin : la toile suit la taille du conteneur
        toile = new Canvas(600, 600);
        Pane zone = new Pane(toile);
        toile.widthProperty().bind(zone.widthProperty());
        toile.heightProperty().bind(zone.heightProperty());
        toile.widthProperty().addListener((obs, a, b) -> dessiner());
        toile.heightProperty().addListener((obs, a, b) -> dessiner());
        toile.setOnMouseClicked(this::surClic);

        BorderPane racine = new BorderPane();
        racine.setTop(infos);
        racine.setCenter(zone);
        racine.setBottom(actions);
        racine.setStyle("-fx-background-color: #fff8e1;");
        BorderPane.setMargin(infos, new Insets(10));

        Scene scene = new Scene(racine, 720, 820);
        // Filtre : les flèches fonctionnent même si un bouton a le focus
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::surTouche);

        animation = new AnimationTimer() {
            @Override
            public void handle(long maintenant) {
                if (enFete) {
                    mettreAJourFete(maintenant);
                }
            }
        };
        animation.start();

        fenetre.setTitle("Labyrinth — Aide le héros à trouver la sortie !");
        fenetre.setScene(scene);
        fenetre.setMinWidth(400);
        fenetre.setMinHeight(500);
        fenetre.show();
        actualiser();
    }

    // ------------------------------------------------------------------
    // Entrées : clavier et souris
    // ------------------------------------------------------------------

    private void surTouche(KeyEvent evenement) {
        int direction;
        KeyCode touche = evenement.getCode();
        if (touche == KeyCode.UP) direction = MazeGenerator.HAUT;
        else if (touche == KeyCode.DOWN) direction = MazeGenerator.BAS;
        else if (touche == KeyCode.LEFT) direction = MazeGenerator.GAUCHE;
        else if (touche == KeyCode.RIGHT) direction = MazeGenerator.DROITE;
        else return;
        evenement.consume();
        jouer(direction);
    }

    /**
     * Clic de souris : l'avatar fait un pas dans la direction du clic
     * (selon que le clic est plutôt au-dessus, en dessous, à gauche ou à droite de lui).
     */
    private void surClic(MouseEvent evenement) {
        double taille = tailleCase();
        double[] origine = origine(taille);
        double centreX = origine[0] + (modele.getColonne() + 0.5) * taille;
        double centreY = origine[1] + (modele.getLigne() + 0.5) * taille;
        double dx = evenement.getX() - centreX;
        double dy = evenement.getY() - centreY;
        int direction;
        if (Math.abs(dx) > Math.abs(dy)) {
            direction = dx > 0 ? MazeGenerator.DROITE : MazeGenerator.GAUCHE;
        } else {
            direction = dy > 0 ? MazeGenerator.BAS : MazeGenerator.HAUT;
        }
        jouer(direction);
    }

    private void jouer(int direction) {
        if (enFete) {
            return; // on attend la fin de la fête
        }
        if (modele.deplacer(direction)) {
            if (modele.estGagne()) {
                pointsGagnes = modele.validerNiveau();
                demarrerFete();
            }
            actualiser();
        }
    }

    // ------------------------------------------------------------------
    // Affichage
    // ------------------------------------------------------------------

    private void actualiser() {
        etiquetteNiveau.setText("Niveau " + modele.getNiveau());
        etiquettePas.setText("Pas : " + modele.getPas());
        etiquetteScore.setText("Score : " + modele.getScore());
        dessiner();
    }

    /** Taille d'une case : calculée pour que tout le labyrinthe rentre dans la fenêtre. */
    private double tailleCase() {
        double marge = 20;
        double largeurDispo = Math.max(10, toile.getWidth() - 2 * marge);
        double hauteurDispo = Math.max(10, toile.getHeight() - 2 * marge);
        return Math.min(largeurDispo / modele.getColonnes(), hauteurDispo / modele.getLignes());
    }

    /** Coin supérieur gauche du labyrinthe (centré dans la zone). */
    private double[] origine(double taille) {
        double x = (toile.getWidth() - taille * modele.getColonnes()) / 2;
        double y = (toile.getHeight() - taille * modele.getLignes()) / 2;
        return new double[] {x, y};
    }

    private void dessiner() {
        if (toile == null) {
            return;
        }
        GraphicsContext gc = toile.getGraphicsContext2D();
        gc.setFill(FOND);
        gc.fillRect(0, 0, toile.getWidth(), toile.getHeight());

        double taille = tailleCase();
        double[] o = origine(taille);
        int lignes = modele.getLignes();
        int colonnes = modele.getColonnes();

        // Case de départ et de sortie colorées
        gc.setFill(CASE_DEPART);
        gc.fillRect(o[0], o[1], taille, taille);
        gc.setFill(CASE_SORTIE);
        gc.fillRect(o[0] + (colonnes - 1) * taille, o[1] + (lignes - 1) * taille, taille, taille);

        // Murs
        gc.setStroke(MUR);
        gc.setLineWidth(Math.max(2, taille / 12));
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        for (int l = 0; l < lignes; l++) {
            for (int c = 0; c < colonnes; c++) {
                double x = o[0] + c * taille;
                double y = o[1] + l * taille;
                int m = modele.getMurs(l, c);
                if ((m & MazeGenerator.HAUT) != 0) gc.strokeLine(x, y, x + taille, y);
                if ((m & MazeGenerator.DROITE) != 0) gc.strokeLine(x + taille, y, x + taille, y + taille);
                if ((m & MazeGenerator.BAS) != 0) gc.strokeLine(x, y + taille, x + taille, y + taille);
                if ((m & MazeGenerator.GAUCHE) != 0) gc.strokeLine(x, y, x, y + taille);
            }
        }

        // Objectif et avatar (emoji dont la taille suit celle des cases)
        int choix = Math.max(0, choixPersonnage.getSelectionModel().getSelectedIndex());
        double tailleEmoji = taille * 0.65;
        dessinerEmoji(gc, EMOJIS[choix][1], o[0] + (colonnes - 0.5) * taille,
                o[1] + (lignes - 0.5) * taille, tailleEmoji);
        dessinerEmoji(gc, EMOJIS[choix][0], o[0] + (modele.getColonne() + 0.5) * taille,
                o[1] + (modele.getLigne() + 0.5) * taille, tailleEmoji);

        if (enFete) {
            dessinerFete(gc);
        }
    }

    private void dessinerEmoji(GraphicsContext gc, String emoji, double centreX, double centreY, double taille) {
        gc.setFont(Font.font(taille));
        gc.setFill(Color.BLACK);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(javafx.geometry.VPos.CENTER);
        gc.fillText(emoji, centreX, centreY);
    }

    // ------------------------------------------------------------------
    // Fête de fin de niveau : message « Bravo ! » et confettis
    // ------------------------------------------------------------------

    private void demarrerFete() {
        enFete = true;
        debutFete = 0;
        confettis.clear();
        double largeur = Math.max(toile.getWidth(), 100);
        for (int i = 0; i < 150; i++) {
            confettis.add(new double[] {
                    hasard.nextDouble() * largeur,                 // x
                    -hasard.nextDouble() * toile.getHeight(),      // y (au-dessus de l'écran)
                    (hasard.nextDouble() - 0.5) * 2,               // vitesse horizontale
                    2 + hasard.nextDouble() * 4,                   // vitesse verticale
                    hasard.nextInt(COULEURS_CONFETTIS.length)      // couleur
            });
        }
    }

    private void mettreAJourFete(long maintenant) {
        if (debutFete == 0) {
            debutFete = maintenant;
        }
        for (double[] p : confettis) {
            p[0] += p[2];
            p[1] += p[3];
        }
        if (maintenant - debutFete > DUREE_FETE) {
            enFete = false;
            modele.niveauSuivant(); // la grille grandit : 4x4 → 5x5 → 6x6...
            actualiser();
        } else {
            dessiner();
        }
    }

    private void dessinerFete(GraphicsContext gc) {
        for (double[] p : confettis) {
            gc.setFill(COULEURS_CONFETTIS[(int) p[4]]);
            gc.fillRect(p[0], p[1], 9, 6);
        }
        double cx = toile.getWidth() / 2;
        double cy = toile.getHeight() / 2;
        gc.setFill(Color.web("#ffffffcc"));
        gc.fillRoundRect(cx - 220, cy - 80, 440, 160, 30, 30);
        gc.setFill(Color.web("#e65100"));
        gc.setFont(Font.font("System", FontWeight.BOLD, 64));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(javafx.geometry.VPos.CENTER);
        gc.fillText("Bravo ! 🎉", cx, cy - 20);
        gc.setFont(Font.font("System", FontWeight.BOLD, 28));
        gc.setFill(Color.web("#33691e"));
        gc.fillText("+" + pointsGagnes + " points", cx, cy + 40);
    }

    // ------------------------------------------------------------------
    // Sauvegarde et chargement
    // ------------------------------------------------------------------

    private void sauvegarder() {
        if (enFete) {
            return;
        }
        try {
            modele.sauvegarder(FICHIER_SAUVEGARDE);
            afficherMessage(Alert.AlertType.INFORMATION, "Partie sauvegardée ! 💾");
        } catch (IOException e) {
            afficherMessage(Alert.AlertType.ERROR, "Impossible de sauvegarder : " + e.getMessage());
        }
    }

    private void charger() {
        if (enFete) {
            return;
        }
        if (!Files.exists(FICHIER_SAUVEGARDE)) {
            afficherMessage(Alert.AlertType.INFORMATION, "Aucune partie sauvegardée pour le moment.");
            return;
        }
        try {
            modele = GameModel.charger(FICHIER_SAUVEGARDE);
            actualiser();
        } catch (IOException | ClassNotFoundException e) {
            afficherMessage(Alert.AlertType.ERROR, "Impossible de charger la partie : " + e.getMessage());
        }
    }

    private void afficherMessage(Alert.AlertType type, String texte) {
        Alert alerte = new Alert(type, texte);
        alerte.setHeaderText(null);
        alerte.setTitle("Labyrinth");
        alerte.showAndWait();
    }

    // ------------------------------------------------------------------
    // Petits utilitaires d'interface
    // ------------------------------------------------------------------

    private Label creerEtiquette() {
        Label etiquette = new Label();
        etiquette.setFont(Font.font("System", FontWeight.BOLD, 30));
        etiquette.setTextFill(Color.web("#4e342e"));
        return etiquette;
    }

    private Button creerBouton(String texte, Runnable action) {
        Button bouton = new Button(texte);
        bouton.setFont(Font.font(15));
        bouton.setFocusTraversable(false); // pour que les flèches ne changent pas le focus
        bouton.setOnAction(e -> action.run());
        return bouton;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
