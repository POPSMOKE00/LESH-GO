package org.example.ui.admin.View;

import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.example.backend.security.AdminAuth;
import org.example.ui.customer.StartPage;

/**
 * LoginPage represents the admin login screen.
 * It provides a password field, login button, and back navigation.
 * Supports a limited number of login attempts and clears messages automatically.
 */
public class LoginPage {

    /** Number of login attempts left */
    private int attemptsLeft = AdminAuth.getMaxAttempts();

    /**
     * Returns the root Pane for the login screen.
     * @return StackPane containing all login UI components
     */
    public Pane getScreen() {
        StackPane root = createRootPane();
        root.getChildren().add(createContentLayout(root));
        return root;
    }

    /**
     * Creates the root StackPane and applies the background image.
     * @return configured StackPane
     */
    private StackPane createRootPane() {
        StackPane root = new StackPane();
        root.setId("root");

        BackgroundImage bgImage = new BackgroundImage(
                new Image("CSS_Styling/Customer/StartPage/background.png", true),
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                new BackgroundSize(100, 100, true, true, false, true)
        );
        root.setBackground(new Background(bgImage));

        return root;
    }

    /**
     * Creates the VBox containing login form, buttons, and messages.
     * @param root parent StackPane (used for layout, if needed)
     * @return configured VBox
     */
    private VBox createContentLayout(StackPane root) {
        VBox layout = new VBox(20);
        layout.setAlignment(Pos.CENTER);
        layout.setId("login-container");

        Label title = new Label("Admin Login");
        title.setId("login-title");

        TextField usernameField = new TextField();
        usernameField.setId("password-field");
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(250);

        PasswordField passwordField = new PasswordField();
        passwordField.setId("password-field");
        passwordField.setPromptText("Enter password");
        passwordField.setMaxWidth(250);

        Label message = new Label();
        message.setId("login-message");

        Button loginButton = createLoginButton(usernameField, passwordField, message);
        Button backButton = createBackButton();

        layout.getChildren().addAll(title, usernameField, passwordField, loginButton, message, backButton);
        return layout;
    }

    /**
     * Creates the login button with authentication logic.
     * @param passwordField the password input field
     * @param message the label for displaying feedback
     * @return configured Button
     */
    private Button createLoginButton(TextField usernameField, PasswordField passwordField, Label message) {
        Button loginButton = new Button("Login");
        loginButton.setId("login-button");

        loginButton.setOnAction(e -> {
            if (AdminAuth.authenticate(usernameField.getText(), passwordField.getText())) {
            //if (attemptsLeft < 2) {
                message.setText("Login successful!");
                message.setStyle("-fx-text-fill: #4CAF50;");

                DashboardView admin = new DashboardView();

                Scene loginScene = new Scene(admin.getScreen(), 1920, 1080);
                loginScene.getStylesheets().add(
                        StartPage.class.getResource("/CSS_Styling/Admin/StyleForLogin/styles.css").toExternalForm()
                );

                Stage stage = StartPage.getStage();
                stage.setScene(loginScene);
                stage.setMaximized(true);
                stage.setFullScreen(true);
                // TODO: Navigate to AdminPage when implemented
            } else {
                attemptsLeft--;

                passwordField.clear();

                message.setText("Wrong username or password(" + attemptsLeft + " attempts left)");
                message.setStyle("-fx-text-fill: #E53935;");

                autoClearMessage(message);

                if (attemptsLeft == 0) {
                    returnToStart();
                }
            }
        });

        return loginButton;
    }

    /**
     * Creates the back button which returns to the StartPage.
     * @return configured Button
     */
    private Button createBackButton() {
        Button backButton = new Button("Back");
        backButton.setId("back-button");

        backButton.setOnAction(e -> returnToStart());
        return backButton;
    }

    /**
     * Clears the message label after a short delay.
     * @param message Label to clear
     */
    private void autoClearMessage(Label message) {
        PauseTransition pause = new PauseTransition(Duration.seconds(2.5));
        pause.setOnFinished(e -> message.setText(""));
        pause.play();
    }

    /**
     * Returns the user to the StartPage scene, applying the correct CSS.
     */
    private void returnToStart() {
        Pane startRoot = StartPage.createStartScreen();
        Scene startScene = new Scene(startRoot, 1920, 1080);

        startScene.getStylesheets().add(
                StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm()
        );

        Stage stage = StartPage.getStage();
        stage.setScene(startScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }
}
