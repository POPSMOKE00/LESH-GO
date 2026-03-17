package org.example.ui.admin.View;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import org.example.backend.coreLogic.Ingredient;
import org.example.backend.database.IngredientDAO;

import javafx.scene.text.TextAlignment;


import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

public class

IngredientsView extends BorderPane {

    private final GridPane grid = new GridPane();
    private final Runnable onAddIngredient;
    private final Consumer<Ingredient> onEditIngredient;

    public IngredientsView(
            Runnable onAddIngredient,
            Consumer<Ingredient> onEditIngredient
    ) {
        getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/AdminViews/ingredients.css").toExternalForm());
        getStyleClass().add("ingredients-root"); // already in the refactor

        this.onAddIngredient = onAddIngredient;
        this.onEditIngredient = onEditIngredient;

        setPadding(new Insets(24));

        setTop(createTopBar());
        setCenter(createGridContainer());

        loadIngredients();
    }

    /* ---------- UI BUILDING ---------- */

    private Node createTopBar() {
        HBox bar = new HBox(50);
        bar.getStyleClass().add("ingredients-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Ingredienser");
        title.getStyleClass().add("ingredients-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("+ Lägg till ingrediens");
        addBtn.getStyleClass().add("ingredients-add-btn");
        addBtn.setOnAction(e -> onAddIngredient.run());

        bar.getChildren().addAll(title, spacer, addBtn);
        return bar;
    }

    private Node createGridContainer() {
        grid.setHgap(16);
        grid.setVgap(16);

        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.333);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        scroll.getStyleClass().add("ingredients-scroll");

        // Wrap in VBox to add spacing from top
        VBox container = new VBox(scroll);
        container.setPadding(new Insets(16, 0, 0, 0)); // top, right, bottom, left
        return container;
    }

    /* ---------- DATA ---------- */

    private void loadIngredients() {
        grid.getChildren().clear();

        try {
            List<Ingredient> ingredients = IngredientDAO.loadAll();

            int col = 0;
            int row = 0;

            for (Ingredient ingredient : ingredients) {
                grid.add(createIngredientCard(ingredient), col, row);

                col++;
                if (col == 3) {
                    col = 0;
                    row++;
                }
            }
        } catch (SQLException e) {
            System.out.println("Erro");
        }
    }

    /* ---------- CARDS ---------- */

    private Node createIngredientCard(Ingredient ingredient) {
        HBox card = new HBox(12);
        card.getStyleClass().add("ingredient-card");
        card.setAlignment(Pos.CENTER_LEFT);

        ImageView imageView = new ImageView();
        imageView.setFitWidth(48);
        imageView.setFitHeight(48);
        imageView.setPreserveRatio(true);
        imageView.getStyleClass().add("ingredient-image");

        if (ingredient.getImageURL() != null && !ingredient.getImageURL().isBlank()) {
            String resourcePath = "/Menu/Ingredienser/" + ingredient.getImageURL();
            InputStream is = getClass().getResourceAsStream(resourcePath);
            if (is != null) {
                imageView.setImage(new Image(is));
            } else {
                System.out.println("Failed to load image for " + ingredient.getName() + ": resource not found at " + resourcePath);
            }
        }




        Label name = new Label(ingredient.getName());
        name.getStyleClass().add("ingredient-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        VBox actions = new VBox(6);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button edit = new Button("Redigera");
        edit.getStyleClass().add("ingredient-edit");
        edit.setOnAction(e -> onEditIngredient.accept(ingredient));

        Button delete = new Button("🗑");
        delete.getStyleClass().add("ingredient-delete");
        delete.setOnAction(e -> confirmDelete(ingredient));

        actions.getChildren().addAll(edit, delete);

        card.getChildren().addAll(imageView, name, spacer, actions);
        return card;
    }

    /* ---------- DELETE ---------- */



    /* ---------- ERROR ---------- */

    private void confirmDelete(Ingredient ingredient) {
        // Create overlay
        StackPane overlay = new StackPane();
        overlay.getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/AdminViews/ingredients.css").toExternalForm());
        overlay.getStyleClass().add("delete-overlay");
        overlay.setPrefSize(Double.MAX_VALUE, Double.MAX_VALUE); // fill parent

        // Create modal container
        VBox modal = new VBox(20);
        modal.getStyleClass().add("delete-modal");
        modal.setAlignment(Pos.CENTER);
        modal.setMaxWidth(Double.MAX_VALUE); // allow modal to expand based on content
        modal.setMaxHeight(Double.MAX_VALUE); // prevent unnecessary vertical stretch

        // Create text
        Label text = new Label("Vill du ta bort \"" + ingredient.getName() + "\"?\nDetta går inte att ångra.");
        text.getStyleClass().add("delete-text");
        text.setWrapText(true);
        text.setTextAlignment(TextAlignment.CENTER); // make sure to import javafx.scene.text.TextAlignment
        text.setMaxWidth(600); // max width for readability, modal will adjust
        text.setAlignment(Pos.CENTER);

        // Create buttons
        HBox buttons = new HBox(15);
        buttons.setAlignment(Pos.CENTER);
        buttons.getStyleClass().add("delete-buttons");

        Button yes = new Button("Ta bort");
        yes.getStyleClass().add("delete-yes");

        Button no = new Button("Avbryt");
        no.getStyleClass().add("delete-no");

        buttons.getChildren().addAll(yes, no);
        modal.getChildren().addAll(text, buttons);

        // Wrap modal in a container HBox to center relative to parent minus sidebar
        HBox modalContainer = new HBox();
        modalContainer.setAlignment(Pos.CENTER); // centers modal horizontally
        modalContainer.getChildren().add(modal);

        overlay.getChildren().add(modalContainer);

        // Add overlay to root safely
        Pane root = null;
        Node parent = this.getParent();
        if (parent instanceof Pane) {
            root = (Pane) parent;
            root.getChildren().add(overlay);
        }

        // Button actions
        final Pane finalRoot = root;
        yes.setOnAction(e -> {
            try {
                IngredientDAO.delete(ingredient.getIngredientID());
                loadIngredients();
            } catch (SQLException ex) {
                System.out.println("Error deleting ingredient: " + ex.getMessage());
            }
            if (finalRoot != null) finalRoot.getChildren().remove(overlay);
        });

        no.setOnAction(e -> {
            if (finalRoot != null) finalRoot.getChildren().remove(overlay);
        });
    }






}
