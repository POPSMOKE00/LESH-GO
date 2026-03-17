package org.example.ui.customer;

import java.sql.SQLException;

import org.example.backend.coreLogic.*;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.scene.control.ContentDisplay;


/**
 * TakeOut representerar skärmen där användaren väljer
 * hur beställningen ska genomföras (Dine In eller To Go).
 */
public class Payment {

    private final Base base;

    public Payment(Base base) {
        this.base = base;
    }
    /**
     * Skapar och returnerar hela TakeOut-skärmens UI.
     *
     * @return Parent som innehåller TakeOut-skärmens layout
     */
    public Parent getScreen() {
        StackPane root = new StackPane();
        root.setId("root");

        BorderPane mainLayout = new BorderPane();
        mainLayout.setCenter(createCenterContent());

        root.getChildren().add(mainLayout);
        return root;
    }

    /**
     * Skapar mittensektionen där användaren väljer beställningstyp.
     *
     * @return VBox med centralt innehåll
     */
    private VBox createCenterContent() {
        VBox centerBox = new VBox(40);
        centerBox.setAlignment(Pos.CENTER);

        Label questionText = new Label("Hur vill du betala idag?");
        questionText.setId("questionText");

        HBox buttonBox = new HBox(60);
        buttonBox.setAlignment(Pos.CENTER);

        Button dineInButton = createPaymentButton(
                "Kort",
                "/CSS_Styling/Customer/Payment/Card.png"
        );

        Button toGoButton = createPaymentButton(
                "Swish",
                "/CSS_Styling/Customer/Payment/Swish.png"
        );

        buttonBox.getChildren().addAll(dineInButton, toGoButton);
        centerBox.getChildren().addAll(questionText, buttonBox);

        return centerBox;
    }

    /**
     * Skapar en beställningsknapp (Dine In / To Go) med ikon och navigation.
     *
     * @param text text som visas under ikonen
     * @param imagePath sökväg till ikonbild
     * @return konfigurerad Button-instans
     */
    private Button createPaymentButton(String text, String imagePath) {
        Button button = new Button();
        button.setId(text.equals("Dine In") ? "dineInBtn" : "toGoBtn");

        button.setOnAction(e -> {
            try {
                if (base.getOrder().getDiningOption() == DiningOption.DINEIN) {
                    showServiceChoiceModal(button);
                } else {
                    Order savedOrder = base.completePayment();
                    switchToConfirmationScreen(button, savedOrder);
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        });

        VBox contentBox = new VBox(10);
        contentBox.setAlignment(Pos.CENTER);

        ImageView image = new ImageView(
                new Image(getClass().getResource(imagePath).toExternalForm())
        );
        image.setFitWidth(120);
        image.setFitHeight(120);

        contentBox.getChildren().addAll(image, new Label(text));
        button.setGraphic(contentBox);

        return button;
    }

    private void showServiceChoiceModal(Button sourceButton) {
        Stage modal = new Stage();
        modal.initOwner(sourceButton.getScene().getWindow());
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setFullScreen(true);
        modal.setFullScreenExitHint("");

        StackPane overlay = new StackPane();
        overlay.setId("serviceOverlay");

        VBox card = new VBox(40);
        card.setAlignment(Pos.CENTER);
        card.setId("serviceCard");

        Label question = new Label("Hur vill du få din beställning?");
        question.setId("serviceQuestion");

        Button registerBtn = new Button("Hämta vid kassan");
        registerBtn.setId("serviceRegisterBtn");
        ImageView registerImage = new ImageView(
                new Image(getClass().getResource("/CSS_Styling/Customer/Payment/take-away.png").toExternalForm()));
        registerImage.setFitWidth(120);
        registerImage.setFitHeight(120);
        registerBtn.setGraphic(registerImage);
        registerBtn.setContentDisplay(ContentDisplay.TOP);
        registerBtn.setOnAction(e -> {
            base.getOrder().setServiceType(ServiceType.REGISTER);
            modal.close();
            proceedToPayment(sourceButton, modal);
        });

        Button tableBtn = new Button("Serveras vid bord");
        tableBtn.setId("serviceTableBtn");
        ImageView tableImage = new ImageView(
                new Image(getClass().getResource("/CSS_Styling/Customer/Payment/food-serving.png").toExternalForm()));
        tableImage.setFitWidth(120);
        tableImage.setFitHeight(120);
        tableBtn.setGraphic(tableImage);
        tableBtn.setContentDisplay(ContentDisplay.TOP);
        tableBtn.setOnAction(e -> {
            base.getOrder().setServiceType(ServiceType.TABLE);
            modal.close();
            proceedToPayment(sourceButton, modal);
        });

        HBox buttons = new HBox(10, registerBtn, tableBtn);
        buttons.setAlignment(Pos.CENTER);

        card.getChildren().addAll(question, buttons);
        overlay.getChildren().add(card);

        Scene scene = new Scene(overlay);
        scene.getStylesheets().add(
                getClass().getResource("/CSS_Styling/Customer/Payment/style.css").toExternalForm()
        );

        modal.setScene(scene);
        modal.show();
    }


    private void proceedToPayment(Button sourceButton, Stage modal) {
        modal.close();
        try {
            Order savedOrder = base.completePayment();
            switchToConfirmationScreen(sourceButton, savedOrder);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Byter scen till OrderConfirmation-skärmen.
     *
     * @param sourceButton knappen som initierade scenbytet
     * @param order den sparade ordern (inklusive orderID)
     */
    private void switchToConfirmationScreen(Button sourceButton, Order order) {
        OrderConfirmation confirmationScreen = new OrderConfirmation(base, order);
        Scene confScene = new Scene(confirmationScreen.getScreen(), 1920, 1080);

        confScene.getStylesheets().add(
                getClass().getResource("/CSS_Styling/Customer/OrderConfirmation/style.css").toExternalForm()
        );

        Stage stage = (Stage) sourceButton.getScene().getWindow();
        stage.setScene(confScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }
}
