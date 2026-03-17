package coopain.controleur;

import coopain.modele.*;
import coopain.util.HibernateUtil;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.hibernate.Session;
import java.util.List;

public class TourneeController {
    @FXML private ComboBox<TypePrestation> comboPrestations;
    @FXML private TextField txtNbActes;
    @FXML private Label lblTotal;
    @FXML private Label lblMessage;

    private GestionTournee gestionTournee;
    private Visite visiteCourante;

    @FXML
    public void initialize() {
        // Initialisation de la logique métier
        gestionTournee = new GestionTournee(new Tournee());
        visiteCourante = new Visite();
        gestionTournee.ajouterVisite(visiteCourante);

        // Chargement des données depuis MySQL via HIBERNATE
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<TypePrestation> liste = session.createQuery("from TypePrestation", TypePrestation.class).list();
            comboPrestations.setItems(FXCollections.observableArrayList(liste));
            if (!liste.isEmpty()) comboPrestations.getSelectionModel().selectFirst();
        } catch (Exception e) {
            lblMessage.setText("Erreur BDD : Vérifiez que MySQL est lancé.");
        }
    }

    @FXML
    public void handleAjouterActe() {
        lblMessage.setText("");
        try {
            int nbActes = Integer.parseInt(txtNbActes.getText());
            TypePrestation typeSelectionne = comboPrestations.getValue();

            if (typeSelectionne != null && nbActes > 0) {
                // Ajout dans la logique métier
                visiteCourante.ajouterPrestationVisite(typeSelectionne, nbActes);

                // Actualisation de l'affichage
                lblTotal.setText("CA Total de la tournée : " + gestionTournee.CATournee() + " €");
            } else {
                lblMessage.setText("Veuillez saisir des données valides.");
            }
        } catch (NumberFormatException ex) {
            lblMessage.setText("Le nombre d'actes doit être un entier.");
        }
    }
}