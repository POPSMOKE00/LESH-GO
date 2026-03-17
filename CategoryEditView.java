package org.example.ui.admin.Edit;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.example.backend.coreLogic.Category;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.CategoryDAO;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.MenuItemDAO;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.sql.SQLException;

public class CategoryEditView extends BorderPane {

    private VBox selectedProductsContainer;
    private VBox availableProductsContainer;
    private ImageView categoryImageView;
    private Category category;
    private Runnable onSaveCallback;
    private TextField nameField;
    private Button saveBtn;
    private String selectedImagePath;
    private final List<Integer> selectedItemIds = new ArrayList<>();
    private static final String CATEGORY_IMAGE_FOLDER = "Menu/category/";
    private final String originalName;
    private final String originalImagePath;
    private final List<Integer> originalItemIds = new ArrayList<>();
    private VBox selectedCombosContainer;
    private VBox availableCombosContainer;

    private final List<Integer> selectedComboIds = new ArrayList<>();
    private final List<Integer> originalComboIds = new ArrayList<>();


    private static final double CARD_WIDTH = 140;
    private static final double CARD_HEIGHT = 100;

    private StackPane rootStack;


    public CategoryEditView(Category category, Runnable onSaveCallback, Runnable backAction) {

        getStylesheets().add(
                getClass().getResource("/CSS_Styling/Admin/EditViews/CategoryEditView.css").toExternalForm()
        );

        getStyleClass().add("category-edit-root");

        this.category = (category == null) ? new Category(0, "", null) : category;
        this.originalName = this.category.getName();
        this.originalImagePath = this.category.getImageURL();
        categoryImageView = new ImageView();
        this.onSaveCallback = onSaveCallback;
        this.selectedImagePath = this.category.getImageURL();

        if (this.category.getImageURL() != null) {
            categoryImageView.setImage(new Image(this.category.getImageURL()));
        }


        setPadding(new Insets(20));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("category-edit-header");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);


        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("back-button");

        Label titleLabel = new Label(this.category.getId() == 0 ? "Lägg till kategori" : "Redigera kategori");
        titleLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 24));
        titleLabel.getStyleClass().add("category-title");

        // ======= Temporary fix for bug
        backBtn.setPrefSize(40, 30);
        backBtn.setMinSize(40, 30);
        backBtn.setMaxSize(40, 30);

        backBtn.setOnAction(e -> backAction.run());

        backBtn.getStyleClass().add("back-button-hover");
        // ==================================

        Button removeBtn = new Button("Ta bort kategori");
        removeBtn.getStyleClass().add("danger-button");

        removeBtn.setOnAction(e -> {
            try {
                if (this.category.getId() != 0) {
                    CategoryDAO.delete(this.category.getId());
                }
                onSaveCallback.run();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        removeBtn.setVisible(this.category.getId() != 0);
        removeBtn.setManaged(this.category.getId() != 0);

        header.getChildren().addAll(backBtn, titleLabel, headerSpacer, removeBtn);
        setTop(header);

        HBox mainContent = new HBox(30);
        mainContent.setPadding(new Insets(20));
        mainContent.getStyleClass().add("category-main-content");

        VBox leftSide = new VBox(20);
        leftSide.getStyleClass().add("category-left-panel");

        Label nameLabel = new Label("Kategori namn");
        nameLabel.getStyleClass().add("form-label");

        nameField = new TextField(this.category.getName());
        nameField.setPromptText("T.ex. Hamburgare");
        nameField.getStyleClass().add("input-field");

        Label imgLabel = new Label("Kategori bild");
        imgLabel.getStyleClass().add("form-label");

        categoryImageView = new ImageView();

        if (this.category.getImageURL() != null) {
            categoryImageView.setImage(new Image(this.category.getImageURL()));
        }

        categoryImageView.setFitWidth(600);
        categoryImageView.setFitHeight(300);
        categoryImageView.setPreserveRatio(true);
        categoryImageView.getStyleClass().add("category-image-preview");

        HBox imgSelector = new HBox(10);
        imgSelector.setAlignment(Pos.CENTER_LEFT);
        imgSelector.getStyleClass().add("image-selector");

        TextField imgField = new TextField();
        imgField.setPromptText("Välj bild från galleriet");
        imgField.getStyleClass().add("input-field");

        HBox.setHgrow(imgField, Priority.ALWAYS);
        imgField.setMaxWidth(Double.MAX_VALUE);

        Button browseBtn = new Button("Bläddra");
        browseBtn.getStyleClass().add("primary-button");

        browseBtn.setOnAction(e -> selectImage(imgField));

        browseBtn.prefHeightProperty().bind(imgField.heightProperty());
        browseBtn.setMaxWidth(Double.MAX_VALUE);

        imgSelector.getChildren().addAll(imgField, browseBtn);

        leftSide.getChildren().addAll(nameLabel, nameField, imgLabel, categoryImageView, imgSelector);

        GridPane rightSide = new GridPane();
        rightSide.setHgap(20);
        rightSide.setVgap(14);
        rightSide.setPadding(new Insets(0));
        rightSide.getStyleClass().add("category-right-panel");

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setHgrow(Priority.ALWAYS);
        col1.setFillWidth(true);
        col1.setPercentWidth(50);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);
        col2.setFillWidth(true);
        col2.setPercentWidth(50);

        rightSide.getColumnConstraints().addAll(col1, col2);

        Label selectedProductsLabel = new Label("Produkter i kategorin");
        selectedProductsLabel.getStyleClass().add("section-title");

        selectedProductsContainer = new VBox(10);
        selectedProductsContainer.setPadding(new Insets(5));
        selectedProductsContainer.getStyleClass().add("items-container");

        ScrollPane selectedScroll = new ScrollPane(selectedProductsContainer);
        selectedScroll.setFitToWidth(true);
        selectedScroll.prefViewportHeightProperty().bind(heightProperty().multiply(0.50));
        selectedScroll.getStyleClass().add("custom-scroll-pane");

        Label availableProductsLabel = new Label("Lägg till föremål till kategorin");
        availableProductsLabel.getStyleClass().add("section-title");

        availableProductsContainer = new VBox(10);
        availableProductsContainer.setPadding(new Insets(5));
        availableProductsContainer.getStyleClass().add("items-container");

        ScrollPane availableScroll = new ScrollPane(availableProductsContainer);
        availableScroll.setFitToWidth(true);
        availableScroll.prefViewportHeightProperty().bind(heightProperty().multiply(0.50));
        availableScroll.getStyleClass().add("custom-scroll-pane");

        selectedScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        selectedScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        availableScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        availableScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Label selectedCombosLabel = new Label("Combos i kategorin");
        selectedCombosLabel.getStyleClass().add("section-title");

        selectedCombosContainer = new VBox(10);
        selectedCombosContainer.setPadding(new Insets(5));
        selectedCombosContainer.getStyleClass().add("items-container");

        ScrollPane selectedCombosScroll = new ScrollPane(selectedCombosContainer);
        selectedCombosScroll.setFitToWidth(true);
        selectedCombosScroll.prefViewportHeightProperty().bind(heightProperty().multiply(0.50));
        selectedCombosScroll.getStyleClass().add("custom-scroll-pane");

        selectedCombosScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        selectedCombosScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        Label availableCombosLabel = new Label("Lägg till combos i kategorin");
        availableCombosLabel.getStyleClass().add("section-title");

        availableCombosContainer = new VBox(10);
        availableCombosContainer.setPadding(new Insets(5));
        availableCombosContainer.getStyleClass().add("items-container");

        ScrollPane availableCombosScroll = new ScrollPane(availableCombosContainer);
        availableCombosScroll.setFitToWidth(true);
        availableCombosScroll.prefViewportHeightProperty().bind(heightProperty().multiply(0.50));
        availableCombosScroll.getStyleClass().add("custom-scroll-pane");

        availableCombosScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        availableCombosScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        VBox itemsColumn = new VBox(12);
        itemsColumn.setFillWidth(true);
        itemsColumn.getStyleClass().add("items-column");

        itemsColumn.getChildren().addAll(
                selectedProductsLabel, selectedScroll,
                availableProductsLabel, availableScroll
        );
        VBox.setVgrow(selectedScroll, Priority.ALWAYS);
        VBox.setVgrow(availableScroll, Priority.ALWAYS);

        VBox combosColumn = new VBox(12);
        combosColumn.setFillWidth(true);
        combosColumn.getStyleClass().add("combos-column");

        combosColumn.getChildren().addAll(
                selectedCombosLabel, selectedCombosScroll,
                availableCombosLabel, availableCombosScroll
        );
        VBox.setVgrow(selectedCombosScroll, Priority.ALWAYS);
        VBox.setVgrow(availableCombosScroll, Priority.ALWAYS);

        rightSide.add(itemsColumn, 0, 0);
        rightSide.add(combosColumn, 1, 0);
        GridPane.setHgrow(itemsColumn, Priority.ALWAYS);
        GridPane.setHgrow(combosColumn, Priority.ALWAYS);

        loadProducts();
        loadCombos();

        originalItemIds.addAll(selectedItemIds);
        originalComboIds.addAll(selectedComboIds);

        mainContent.getChildren().addAll(leftSide, rightSide);
        HBox.setHgrow(rightSide, Priority.ALWAYS);

        rootStack = new StackPane();
        rootStack.getChildren().add(mainContent);
        setCenter(rootStack);

        saveBtn = new Button("Spara");
        saveBtn.getStyleClass().add("primary-button");
        saveBtn.setDisable(true);

        nameField.textProperty().addListener((obs, oldVal, newVal) -> saveBtn.setDisable(!hasChanges(nameField)));

        saveBtn.setOnAction(e -> {
            try {
                if (nameField.getText().isBlank()) {
                    new Alert(Alert.AlertType.WARNING, "Kategori måste ha ett namn").show();
                    return;
                }

                this.category.setName(nameField.getText());
                this.category.setImageURL(selectedImagePath);

                if (this.category.getId() == 0) {
                    int newID = CategoryDAO.insert(this.category);
                    this.category.setId(newID);
                } else {
                    CategoryDAO.update(this.category);
                }

                CategoryDAO.updateCategoryItems(this.category.getId(), selectedItemIds);
                CategoryDAO.updateCategoryCombos(this.category.getId(), selectedComboIds);

                showSavedOverlay();

            } catch (Exception ex) {
                ex.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Could not save category").show();
            }
        });

        HBox footer = new HBox();
        footer.getStyleClass().add("edit-footer");
        footer.getChildren().add(saveBtn);

        setBottom(footer);
    }

    private void updateSaveButton() {
        saveBtn.setDisable(!hasChanges(nameField));
    }

    private void selectImage(TextField imgField) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Välj kategori bild");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        Stage stage = (Stage) getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);

        if (selectedFile != null) {
            selectedImagePath = CATEGORY_IMAGE_FOLDER + selectedFile.getName();
            imgField.setText(selectedFile.getName());
            categoryImageView.setImage(new Image(getClass().getResource("/" + selectedImagePath).toExternalForm()));
        }
        updateSaveButton();
    }

    private void loadProducts() {
        try {
            List<Item> allItems = MenuItemDAO.loadAll();
            List<Item> selectedItems = MenuItemDAO.loadByCategory(this.category.getId());

            for (Item item : selectedItems) {
                selectedItemIds.add(item.getItemID());
                selectedProductsContainer.getChildren().add(
                        createProductCard(item, false)
                );
            }

            for (Item item : allItems) {
                if (!selectedItems.contains(item)) {
                    availableProductsContainer.getChildren().add(
                            createProductCard(item, true)
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadCombos() {
        try {
            List<Combo> allCombos = ComboDAO.loadAll();
            List<Combo> selectedCombos = ComboDAO.loadByCategory(this.category.getId());

            for (Combo combo : selectedCombos) {
                selectedComboIds.add(combo.getComboID());
                selectedCombosContainer.getChildren().add(
                        createComboCard(combo, false)
                );
            }

            for (Combo combo : allCombos) {
                if (!selectedCombos.contains(combo)) {
                    availableCombosContainer.getChildren().add(
                            createComboCard(combo, true)
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private HBox createProductCard(Item item, boolean isAvailable) {
        HBox card = new HBox(10);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(5));
        card.getStyleClass().add("item-card");

        card.setUserData(item.getItemID());

        ImageView img = new ImageView();
        img.setFitWidth(50);
        img.setFitHeight(50);
        img.getStyleClass().add("item-image");

        if (item.getImageURL() != null && !item.getImageURL().isBlank()) {
            img.setImage(new Image(item.getImageURL(), true));
        } else {
            img.setImage(new Image("https://via.placeholder.com/50"));
        }

        Label nameLbl = new Label(item.getName());
        nameLbl.getStyleClass().add("item-name");

        Label priceLbl = new Label(String.format("%.0f kr", item.getPrice()));
        priceLbl.getStyleClass().add("item-price");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button actionBtn = new Button(isAvailable ? "+" : "X");
        actionBtn.getStyleClass().add("action-button");

        actionBtn.setOnAction(e -> toggleProduct(card, isAvailable));

        card.getChildren().addAll(img, nameLbl, priceLbl, spacer, actionBtn);
        return card;
    }

    private HBox createComboCard(Combo combo, boolean isAvailable) {
        HBox card = new HBox(10);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(5));
        card.getStyleClass().add("item-card");

        card.setUserData(combo.getComboID());

        ImageView img = new ImageView();
        img.setFitWidth(50);
        img.setFitHeight(50);
        img.getStyleClass().add("item-image");

        if (combo.getImageURL() != null && !combo.getImageURL().isBlank()) {
            img.setImage(new Image(combo.getImageURL(), true));
        } else {
            img.setImage(new Image("https://via.placeholder.com/50"));
        }

        Label nameLbl = new Label(combo.getName());
        nameLbl.getStyleClass().add("item-name");

        Label priceLbl = new Label(String.format("%.0f kr", combo.getPrice()));
        priceLbl.getStyleClass().add("item-price");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button actionBtn = new Button(isAvailable ? "+" : "X");
        actionBtn.getStyleClass().add("action-button");

        actionBtn.setOnAction(e -> toggleCombo(card, isAvailable));

        card.getChildren().addAll(img, nameLbl, priceLbl, spacer, actionBtn);
        return card;
    }

    private void toggleProduct(HBox productCard, boolean isAvailable) {
        int itemId = (Integer) productCard.getUserData();

        if (isAvailable) {
            // Move to selected
            availableProductsContainer.getChildren().remove(productCard);
            selectedItemIds.add(itemId);
            Button btn = (Button) productCard.getChildren().get(productCard.getChildren().size() - 1);
            btn.setText("X");
            btn.setOnAction(e -> toggleProduct(productCard, false));

            selectedProductsContainer.getChildren().add(productCard);
        } else {
            // Move back to available
            selectedProductsContainer.getChildren().remove(productCard);
            selectedItemIds.remove(Integer.valueOf(itemId));
            Button btn = (Button) productCard.getChildren().get(productCard.getChildren().size() - 1);
            btn.setText("+");
            btn.setOnAction(e -> toggleProduct(productCard, true));

            availableProductsContainer.getChildren().add(productCard);
        }
        updateSaveButton();
    }

    private void toggleCombo(HBox comboCard, boolean isAvailable) {
        int comboId = (Integer) comboCard.getUserData();

        if (isAvailable) {
            // Move to selected
            availableCombosContainer.getChildren().remove(comboCard);
            selectedComboIds.add(comboId);

            Button btn = (Button) comboCard.getChildren().get(comboCard.getChildren().size() - 1);
            btn.setText("X");
            btn.setOnAction(e -> toggleCombo(comboCard, false));

            selectedCombosContainer.getChildren().add(comboCard);
        } else {
            // Move back to available
            selectedCombosContainer.getChildren().remove(comboCard);
            selectedComboIds.remove(Integer.valueOf(comboId));

            Button btn = (Button) comboCard.getChildren().get(comboCard.getChildren().size() - 1);
            btn.setText("+");
            btn.setOnAction(e -> toggleCombo(comboCard, true));

            availableCombosContainer.getChildren().add(comboCard);
        }

        updateSaveButton();
    }

    private void showSavedOverlay() {

        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("save-overlay");

        VBox box = new VBox(15);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(25));
        box.setMaxWidth(240);
        box.setMaxHeight(200);
        box.getStyleClass().add("save-dialog");

        Label text = new Label("Saved!");
        text.getStyleClass().add("save-text");

        Button okBtn = new Button("OK");
        okBtn.getStyleClass().add("primary-button");

        okBtn.setOnAction(e -> {
            rootStack.getChildren().remove(overlay);
            onSaveCallback.run();
        });

        box.getChildren().addAll(text, okBtn);
        overlay.getChildren().add(box);

        rootStack.getChildren().add(overlay);
    }

    private boolean hasChanges(TextField nameField) {
        if (!nameField.getText().equals(originalName)) {
            return true;
        }

        if (!String.valueOf(selectedImagePath).equals(String.valueOf(originalImagePath))) {
            return true;
        }

        if (!selectedItemIds.equals(originalItemIds)) {
            return true;
        }

        if (!selectedComboIds.equals(originalComboIds)) {
            return true;
        }

        return false;
    }
}
