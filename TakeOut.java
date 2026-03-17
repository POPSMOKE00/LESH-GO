package org.example.ui.customer;
import java.io.File;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.backend.uiBackend.AppSettings;
import org.example.backend.coreLogic.DiningOption;
import org.example.backend.coreLogic.Base;

/**
 * TakeOut representerar skärmen där användaren väljer
 * hur beställningen ska genomföras (Dine In eller To Go).
 */
public class TakeOut {
    private final Base base;

    public TakeOut(Base base) {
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

        setBackgroundImage(root);

        BorderPane mainLayout = new BorderPane();
        mainLayout.setTop(createTopBar());
        mainLayout.setCenter(createCenterContent());
        mainLayout.setBottom(createBottomBar());

        root.getChildren().add(mainLayout);
        return root;
    }

    /**
     * Sätter bakgrundsbilden för TakeOut-skärmen.
     *
     * @param root rotpanelen som bakgrunden appliceras på
     */
    private void setBackgroundImage(StackPane root) {

        String p = AppSettings.getBackgroundPath();
        Image img = null;

        if (p != null && !p.isBlank()) {
            try {
                File f = new File("src/main/resources" + p);
                if (f.exists()) {
                    img = new Image(f.toURI().toString(), true);
                }
            } catch (Exception ignored) {
            }
        }

        if (img == null) {
            File defaultFile = new File("src/main/resources/Bilder/background.png");
            img = new Image(defaultFile.toURI().toString(), true);
        }

        BackgroundImage bgImage = new BackgroundImage(
                img,
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                new BackgroundSize(100, 100, true, true, false, true)
        );

        root.setBackground(new Background(bgImage));
    }

    /**
     * Skapar den övre navigationsraden med logotyp och login-knapp.
     *
     * @return HBox som representerar toppraden
     */
    private HBox createTopBar() {
        HBox topBar = new HBox(10);
        topBar.setPadding(new Insets(20, 20, 0, 20));
        topBar.setAlignment(Pos.TOP_LEFT);

        ImageView logo = createLogo();

        Region spacer = new Region();
        topBar.getChildren().addAll(logo, spacer);
        return topBar;
    }

    /**
     * Skapar logotypbilden som visas i toppraden.
     *
     * @return ImageView med logotyp
     */
    private ImageView createLogo() {
        ImageView logo = new ImageView(
                new Image(getClass().getResource("/CSS_Styling/Customer/TakeOut/logo.png").toExternalForm())
        );
        logo.setFitHeight(100);
        logo.setPreserveRatio(true);
        return logo;
    }

    /**
     * Skapar mittensektionen där användaren väljer beställningstyp.
     *
     * @return VBox med centralt innehåll
     */
    private VBox createCenterContent() {
        VBox centerBox = new VBox(40);
        centerBox.setAlignment(Pos.CENTER);

        Label questionText = new Label("Hur vill du beställa idag?");
        questionText.setId("questionText");

        HBox buttonBox = new HBox(60);
        buttonBox.setAlignment(Pos.CENTER);

        Button dineInButton = createOrderButton(
                "Äta här",
                "/CSS_Styling/Customer/TakeOut/knife_fork.png"
        );

        Button toGoButton = createOrderButton(
                "Ta med",
                "/CSS_Styling/Customer/TakeOut/bag.png"
        );

        dineInButton.setId("dineInBtn");
        toGoButton.setId("toGoBtn");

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
    private Button createOrderButton(String text, String imagePath) {
        Button button = new Button();

        DiningOption option = text.equals("Äta här") ? DiningOption.DINEIN : DiningOption.TAKEAWAY;
        button.setUserData(option); // store the option directly in the button

        button.setOnAction(e -> switchToMenuScreen(button));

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


    /**
     * Byter scen till Menu-skärmen.
     *
     * @param sourceButton knappen som initierade scenbytet
     */
    private void switchToMenuScreen(Button sourceButton) {
        DiningOption selectedOption = (DiningOption) sourceButton.getUserData();
        base.getOrder().setDiningOption(selectedOption);

        Menu menuScreen = new Menu(base, selectedOption);// pass it here

        Scene menuScene = new Scene(menuScreen.getScreen(), 1920, 1080);
        menuScene.getStylesheets().add(
                getClass().getResource("/CSS_Styling/Customer/Menu/style.css").toExternalForm()
        );
        menuScene.getStylesheets().add(
                getClass().getResource("/CSS_Styling/Customer/CartView/cart.css").toExternalForm()
        );

        Stage stage = (Stage) sourceButton.getScene().getWindow();
        stage.setScene(menuScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }


    /**
     * Skapar den nedre raden med språk- och admin-knappar.
     *
     * @return HBox som representerar bottenraden
     */
    private HBox createBottomBar() {
        HBox bottomBar = new HBox();
        bottomBar.setPadding(new Insets(0, 20, 20, 20));
        bottomBar.setAlignment(Pos.CENTER);

        Button languageBtn = new Button("EN");
        languageBtn.setId("languageBtn");
        languageBtn.setOnAction(e -> System.out.println("Language pressed"));

        Region leftSpacer = new Region();
        Region rightSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);

        bottomBar.getChildren().addAll(languageBtn, leftSpacer, rightSpacer);
        return bottomBar;
    }
}
