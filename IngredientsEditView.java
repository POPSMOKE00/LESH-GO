package org.example.ui.admin.Edit;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.example.backend.coreLogic.Ingredient;
import org.example.backend.database.IngredientDAO;

import java.io.File;
import java.sql.SQLException;

public class IngredientsEditView extends BorderPane {

    private final Ingredient ingredient; // null = create mode
    private final Runnable onDone;

    private TextField nameField;
    private TextField imageUrlField;
    private ImageView imagePreview;
    private TextField priceField;

    public IngredientsEditView(Ingredient ingredient, Runnable onDone) {
        this.ingredient = ingredient;
        this.onDone = onDone;

        setPadding(new Insets(24));
        getStyleClass().add("ingredient-edit-root");

        // Apply CSS
        getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/EditViews/ingredients-edit.css").toExternalForm());

        setTop(createHeader());
        setCenter(createForm());
        setBottom(createFooter());

        if (ingredient != null) {
            populateFields();
        }
    }

    /* ---------- HEADER ---------- */

    private HBox createHeader() {
        HBox header = new HBox(12);
        header.getStyleClass().add("edit-header");
        header.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("←");
        back.getStyleClass().add("back-btn");
        back.setOnAction(e -> onDone.run());

        Label title = new Label(
                ingredient == null ? "Lägg till ingrediens" : "Redigera ingrediens"
        );
        title.getStyleClass().add("edit-title");

        header.getChildren().addAll(back, title);
        return header;
    }

    private Node createForm() {
        VBox form = new VBox(14);
        form.getStyleClass().add("edit-form");
        form.setPadding(new Insets(20, 0, 20, 0));

        // Name
        Label nameLabel = new Label("Ingrediensnamn");
        nameLabel.getStyleClass().add("form-label");
        nameField = new TextField();
        nameField.getStyleClass().add("form-input");
        nameField.setPromptText("T.ex. Ost");

        // Price
        Label priceLabel = new Label("Pris");
        priceLabel.getStyleClass().add("form-label");

        priceField = new TextField();
        priceField.getStyleClass().add("form-input");
        priceField.setPromptText("T.ex. 5");

        // Image
        Label imageLabel = new Label("Bild");
        imageLabel.getStyleClass().add("form-label");

        imageUrlField = new TextField();
        imageUrlField.getStyleClass().add("form-input");
        imageUrlField.setPrefWidth(550);
        imageUrlField.setEditable(false);
        imageUrlField.setPromptText("Vald bild");

        imagePreview = new ImageView();
        imagePreview.getStyleClass().add("image-preview");
        imagePreview.setFitWidth(220);
        imagePreview.setFitHeight(140);
        imagePreview.setPreserveRatio(true);

        Button chooseImageBtn = new Button("Välj bild från galleriet");
        chooseImageBtn.getStyleClass().add("gallery-btn");
        chooseImageBtn.setOnAction(e -> selectIngredientImage());

        HBox imageRow = new HBox(10);
        imageRow.setAlignment(Pos.CENTER_LEFT);

        imageRow.getChildren().addAll(imageUrlField, chooseImageBtn);

        // Add this to the form instead of separate nodes
        form.getChildren().addAll(
                nameLabel, nameField,
                priceLabel, priceField,
                imageLabel, imageRow,
                imagePreview
        );


        ScrollPane scroll = new ScrollPane(form);
        scroll.getStyleClass().add("edit-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        return scroll;
    }


    private HBox createFooter() {
        HBox footer = new HBox(12);
        footer.getStyleClass().add("edit-footer");
        footer.setAlignment(Pos.CENTER_RIGHT);

        Button cancel = new Button("Avbryt");
        cancel.getStyleClass().add("cancel-btn");
        cancel.setOnAction(e -> onDone.run());

        Button save = new Button("Spara");
        save.getStyleClass().add("save-btn");
        save.setOnAction(e -> saveIngredient());

        footer.getChildren().addAll(cancel, save);
        return footer;
    }

    /* ---------- LOGIC ---------- */

    private void populateFields() {
        nameField.setText(ingredient.getName());
        imageUrlField.setText(ingredient.getImageURL());
        updatePreview(ingredient.getImageURL());

        try {
            int price = IngredientDAO.getIngredientPrice(ingredient.getIngredientID());
            priceField.setText(String.valueOf(price));
        } catch (SQLException e) {
            priceField.setText("");
        }
    }

    private void updatePreview(String filename) {
        if (filename == null || filename.isBlank()) {
            imagePreview.setImage(null);
            return;
        }
        String resourcePath = "/Menu/Ingredienser/" + filename;
        try (var is = getClass().getResourceAsStream(resourcePath)) {
            if (is != null) {
                imagePreview.setImage(new Image(is));
            } else {
                imagePreview.setImage(null);
                System.out.println("Failed to load preview image: " + resourcePath);
            }
        } catch (Exception e) {
            imagePreview.setImage(null);
            System.out.println("Error loading image preview: " + e.getMessage());
        }
    }

    private void saveIngredient() {
        String name = nameField.getText().trim();
        String imageUrl = imageUrlField.getText().trim();

        if (name.isEmpty()) {
            showError("Ingrediensnamn får inte vara tomt.");
            return;
        }

        int price = 0;
        try {
            price = Integer.parseInt(priceField.getText().trim());
        } catch (Exception e) {
            price = 0;
        }

        try {
            int ingredientId;

            if (ingredient == null) {
                // Create new ingredient
                IngredientDAO.insert(new Ingredient(name, imageUrl));

                // 🔥 Get ID AFTER insert (hack)
                ingredientId = getIngredientIdByName(name);

            } else {
                // Update existing
                ingredient.setName(name);
                ingredient.setImageURL(imageUrl);
                IngredientDAO.update(ingredient);

                ingredientId = ingredient.getIngredientID();
            }

            // ✅ Save price (works for both create + edit)
            if (ingredientId != -1) {
                IngredientDAO.updateIngredientPrice(ingredientId, price);
            }

            onDone.run();

        } catch (SQLException e) {
            showError("Kunde inte spara ingrediensen.");
            e.printStackTrace();
        }
    }

    /* ---------- FILE CHOOSER ---------- */

    private void selectIngredientImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Välj ingrediensbild");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Bilder", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        Stage stage = (Stage) getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);

        if (selectedFile != null) {
            // Copy file into resources/Menu/Ingredienser (or a shared project folder)
            String destFolder = "src/main/resources/Menu/Ingredienser/";
            File destFile = new File(destFolder, selectedFile.getName());
            try {
                java.nio.file.Files.copy(selectedFile.toPath(), destFile.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                showError("Kunde inte kopiera filen: " + e.getMessage());
                return;
            }

            // Set only the filename in the field and preview
            imageUrlField.setText(selectedFile.getName());
            updatePreview(selectedFile.getName());
        }
    }

    /* ---------- ERROR ---------- */

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Fel");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private int getIngredientIdByName(String name) throws SQLException {
        for (Ingredient ing : IngredientDAO.loadAll()) {
            if (ing.getName().equalsIgnoreCase(name)) {
                return ing.getIngredientID();
            }
        }
        return -1;
    }
}
