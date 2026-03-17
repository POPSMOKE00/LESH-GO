package org.example.ui.customer;
//

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.example.backend.coreLogic.Base;
import org.example.backend.database.AppSettingsDAO;
import org.example.backend.uiBackend.AppSettings;
import org.example.ui.admin.View.LoginPage;


/**
 * StartPage representerar startsidan för beställningskiosken.
 * Den visar ett välkomstmeddelande och låter användaren gå vidare
 * till beställningsflödet.
 */
public class StartPage extends Application {

    /**
     * Applikationens primära Stage.
     * Sparas statiskt för att möjliggöra scenbyte från andra klasser.
     */
    private static Stage mainStage;

    private static int secretClicks = 0;
    /**
     * Startpunkt för JavaFX-applikationen.
     * Initierar och visar startsidan.
     *
     * @param stage den primära Stage som tillhandahålls av JavaFX
     */
    @Override
    public void start(Stage stage) {
    mainStage = stage;

        AppSettingsDAO.ensureDefaults();
    Pane startRoot = createStartScreen();
    Scene scene = new Scene(startRoot, 1920, 1080);

    scene.getStylesheets().add(
            getClass().getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm()
    );

    stage.setTitle("Order Kiosk Start Page");
    stage.setScene(scene);

    KioskTimeout.install(scene);

    stage.sceneProperty().addListener((obs, oldScene, newScene) -> {
        if (newScene != null) {
            KioskTimeout.install(newScene);
        }
    });

    stage.setMaximized(true);
    stage.setFullScreen(true);
    stage.show();
}

    /**
     * Skapar och returnerar rot-layouten för startsidan.
     * returnerar = så andra sidor kan återvända hit
     * @return Pane som innehåller startsidans UI
     */
    public static Pane createStartScreen() {
        StackPane root = new StackPane();
        root.setId("root");

        setBackgroundImage(root);
        root.getChildren().add(createContentLayout());

        Region adminHotspot = createAdminHotspot();
        StackPane.setAlignment(adminHotspot, Pos.TOP_LEFT);
        root.getChildren().add(adminHotspot);

        return root;
    }

    /**
     * Sätter bakgrundsbilden för startsidan.
     *
     * @param root rotpanelen som bakgrunden appliceras på
     */
    private static void setBackgroundImage(StackPane root) {

        String p = AppSettings.getBackgroundPath();
        Image img = null;

        if (p != null && !p.isBlank()) {
            try {
                img = new Image(
                        StartPage.class.getResource(p).toExternalForm(),
                        true
                );
            } catch (Exception ignored) {}
        }

        if (img == null) {
            img = new Image(
                    StartPage.class.getResource("/Bilder/background.png").toExternalForm(),
                    true
            );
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
     * Skapar den centrala layouten som innehåller text och startknapp.
     *
     * @return VBox med UI-komponenter
     */
    private static VBox createContentLayout() {
        VBox layout = new VBox(20);
        layout.setAlignment(Pos.CENTER);
        //1
        Label titleLabel = new Label(AppSettings.getWelcomeTitle());
        //1
        titleLabel.setId("topText");

        //2
        Label welcomeLabel = new Label(AppSettings.getWelcomeSubtitle());
        
        welcomeLabel.setId("welcomeText");
        Button startButton = createStartButton();

        layout.getChildren().addAll(titleLabel, welcomeLabel, startButton);
        return layout;
    }

    /**
     * Skapar startknappen och definierar dess navigeringsbeteende.
     *
     * @return konfigurerad Button-instans
     */
    private static Button createStartButton() {
        Button startButton = new Button(AppSettings.getWelcomeButtonText());
        startButton.setId("startButton");

        startButton.setOnAction(e -> switchToTakeOutScreen());
        return startButton;
    }

    /**
     * Byter aktuell scen till TakeOut-skärmen.
     */
    private static void switchToTakeOutScreen() {
        Base base = new Base(); // new order starts here

        TakeOut takeOutScreen = new TakeOut(base);
        Scene nextScene = new Scene(takeOutScreen.getScreen(), 1920, 1080);

        nextScene.getStylesheets().add(
                StartPage.class.getResource("/CSS_Styling/Customer/TakeOut/style.css").toExternalForm()
        );
        //
        KioskTimeout.install(nextScene);

        mainStage.setScene(nextScene);
        mainStage.setMaximized(true);
        mainStage.setFullScreen(true);
    }

    private static Button createAdminHotspot() {
        Button hotspot = new Button();
        hotspot.setPrefSize(150, 150);
        hotspot.setStyle(
                "-fx-background-color: transparent;"
        );
        hotspot.setFocusTraversable(false);

        hotspot.setOnAction(e -> {
            secretClicks++;
            if (secretClicks == 5) {
                secretClicks = 0;

                LoginPage loginPage = new LoginPage();
                Scene loginScene = new Scene(loginPage.getScreen(), 1920, 1080);
                loginScene.getStylesheets().add(
                        StartPage.class.getResource("/CSS_Styling/Admin/StyleForDashboard/style.css").toExternalForm()
                );

                mainStage.setScene(loginScene);
                mainStage.setFullScreen(true);
            }
        });

        StackPane.setAlignment(hotspot, Pos.TOP_LEFT);

        return hotspot;
    }

    /**
     * Ersätter rot-noden i den nuvarande scenen.
     *
     * @param root ny rotpanel
     */
    public static void setRoot(Pane root) {
        mainStage.getScene().setRoot(root);
    }

    /**
     * @return applikationens primära Stage
     */
    public static Stage getStage() {
        return mainStage;
    }

    /**
     * Programmets startpunkt.
     *
     * @param args kommandoradsargument
     */
    public static void main(String[] args) {
        launch();
    }
}
