package org.example.ui.admin.Edit;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.example.backend.coreLogic.Ingredient;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.IngredientDAO;
import org.example.backend.database.MenuItemDAO;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;

public class ProductsEditView extends BorderPane {

    private final Item product; // null = create
    private final Runnable onBack;

    private boolean dirty = false;

    private TextField nameField;
    private TextField priceField;
    private TextField imageField;
    private ImageView imagePreview;

    private VBox selectedIngredientsContainer;
    private VBox availableIngredientsContainer;

    private final List<Integer> selectedIngredientIds = new ArrayList<>();
    private static final String INGREDIENT_IMAGE_PATH = "/Menu/ingredienser/";

    private ToggleGroup typeGroup;

    private static final String ITEM_IMAGE_FOLDER = "Menu/items/";

    public ProductsEditView(Item product, Runnable onBack)  {
        this.product = product;
        this.onBack = onBack;

        getStyleClass().add("products-edit-root");
        setPadding(new Insets(24));
        getStylesheets().add(
                getClass().getResource("/CSS_Styling/Admin/EditViews/ProductsEditView.css").toExternalForm()
        );

        setTop(buildHeader());
        setCenter(buildForm());
        setBottom(buildFooter());

        if (product != null) {
            populateFields();
        }

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                loadIngredients();
            }
        });
    }

    private Node buildHeader() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("←");
        back.getStyleClass().add("secondary-button");
        back.setOnAction(e -> onBack.run());

        Label title = new Label(product == null ? "Lägg till produkt" : "Redigera produkt");
        title.getStyleClass().add("edit-title");

        header.getChildren().addAll(back, title);
        return header;
    }

    private Node buildForm() {
        VBox form = new VBox(16);
        form.setPadding(new Insets(24, 0, 24, 0));

        nameField = new TextField();
        nameField.setPromptText("Produktnamn");
        nameField.textProperty().addListener((a,b,c)-> dirty = true);

        priceField = new TextField();
        priceField.setPromptText("Pris");
        priceField.textProperty().addListener((a,b,c)-> dirty = true);

        typeGroup = new ToggleGroup();
        HBox types = new HBox(16);
        types.getStyleClass().add("type-selector");

        for (String type : new String[]{"Main", "Drink", "Snack", "Dip", "Dessert"}) {
            RadioButton rb = new RadioButton(type);
            rb.setToggleGroup(typeGroup);
            rb.getStyleClass().add("type-radio");
            rb.setOnAction(e -> dirty = true);
            types.getChildren().add(rb);
        }

        // IMAGE SELECT
        imageField = new TextField();
        imageField.setEditable(false);

        Button chooseImage = new Button("Välj bild");
        chooseImage.getStyleClass().add("secondary-button");
        chooseImage.setOnAction(e -> selectImage());

        HBox imageRow = new HBox(12, imageField, chooseImage);
        imageRow.setAlignment(Pos.CENTER_LEFT);

        imagePreview = new ImageView();
        imagePreview.setFitWidth(240);
        imagePreview.setFitHeight(150);
        imagePreview.setPreserveRatio(true);
        imagePreview.getStyleClass().add("image-preview");

        Label selectedLbl = new Label("Ingredienser i produkten");
        selectedLbl.getStyleClass().add("form-label");

        selectedIngredientsContainer = new VBox(8);

        ScrollPane selectedScroll = new ScrollPane(selectedIngredientsContainer);
        selectedScroll.setFitToWidth(true);
        selectedScroll.setPrefHeight(150);
        selectedScroll.getStyleClass().add("selectedScroll");

        Label availableLbl = new Label("Lägg till ingredienser");
        availableLbl.getStyleClass().add("form-label");

        availableIngredientsContainer = new VBox(8);

        ScrollPane availableScroll = new ScrollPane(availableIngredientsContainer);
        availableScroll.setFitToWidth(true);
        availableScroll.setPrefHeight(150);
        availableScroll.getStyleClass().add("selectedScroll");

        form.getChildren().addAll(
                selectedLbl,
                selectedScroll,
                availableLbl,
                availableScroll
        );

        form.getChildren().addAll(
                labeled("Namn", nameField),
                labeled("Pris", priceField),
                labeled("Typ", types),
                labeled("Bild", imageRow),
                imagePreview
        );

        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("products-edit-scroll");

        return scroll;
    }

    private Node labeled(String text, Node node) {
        VBox box = new VBox(6);
        Label label = new Label(text);
        label.getStyleClass().add("form-label");
        box.getChildren().addAll(label, node);
        return box;
    }

    private Node buildFooter() {
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);

        if (product != null) {
            Button delete = new Button("Ta bort");
            delete.getStyleClass().add("danger-button");
            delete.setOnAction(e -> showDeleteModal());
            footer.getChildren().add(delete);
        }

        Button save = new Button("Spara");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> attemptSave());

        footer.getChildren().add(save);
        return footer;
    }

    private void selectImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Välj produktbild");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg")
        );

        Stage stage = (Stage) getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);

        if (selectedFile != null) {

            String relativePath = ITEM_IMAGE_FOLDER + selectedFile.getName();

            imageField.setText(relativePath);

            var resource = getClass().getResource("/" + relativePath);

            if (resource != null) {
                imagePreview.setImage(new Image(resource.toExternalForm()));
            } else {
                System.out.println("Image not found in resources: " + relativePath);
            }

            dirty = true;
        }
    }

    private void populateFields() {
        nameField.setText(product.getName());
        priceField.setText(String.valueOf(product.getPrice()));
        imageField.setText(product.getImageURL());

        if (product.getImageURL() != null && !product.getImageURL().isBlank()) {

            var resource = getClass().getResource("/" + product.getImageURL());

            if (resource != null) {
                imagePreview.setImage(new Image(resource.toExternalForm()));
            } else {
                System.out.println("Missing image: " + product.getImageURL());
            }
        }

        dirty = false;
    }

    private void attemptSave() {
        try {
            String name = nameField.getText();
            float price = Float.parseFloat(priceField.getText());
            String imageURL = imageField.getText();

            Item newItem = null;
            if (product == null) {
                // CREATE NEW ITEM
                newItem = new Item(name, price, true, null, imageURL, null);
                MenuItemDAO.insert(newItem);
            } else {
                // UPDATE EXISTING
                product.changeName(name);
                product.changePrice((int) price);
                product.setImageURL(imageURL);

                MenuItemDAO.update(product);
            }

            int itemId = (product == null)
                    ? newItem.getItemID()
                    : product.getItemID();

            IngredientDAO.updateMenuItemIngredients(itemId, selectedIngredientIds);

            showConfirmation("Produkten sparades.", onBack);
            dirty = false;

        } catch (Exception e) {
            e.printStackTrace();
            showConfirmation("Fel vid sparning!", null);
        }
    }

    private void showDeleteModal() {
        showConfirmationYesNo("Är du säker på att du vill ta bort produkten? Om produkten är en del av en combo så kommer combon också add readeras. Detta går inte att ångra", () -> {
            try {
                MenuItemDAO.deleteItem(product.getItemID());
            } catch (Exception e) {
                e.printStackTrace();
            }
            showConfirmation("Produkten togs bort.", onBack);
        });
    }

    private void showConfirmation(String text, Runnable afterOk) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("modal-overlay");
        overlay.getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/EditViews/ProductsEditView.css").toExternalForm());

        VBox modal = new VBox(16);
        modal.getStyleClass().add("modal");
        modal.setAlignment(Pos.CENTER);

        Label label = new Label(text);
        label.getStyleClass().add("modal-text");

        Button ok = new Button("OK");
        ok.getStyleClass().add("primary-button");
        ok.setOnAction(e -> {
            ((Pane)getParent()).getChildren().remove(overlay);
            if (afterOk != null) afterOk.run();
        });

        modal.getChildren().addAll(label, ok);
        overlay.getChildren().add(modal);
        ((Pane)getParent()).getChildren().add(overlay);
    }

    private void showConfirmationYesNo(String text, Runnable yesAction) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("modal-overlay");
        overlay.getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/EditViews/ProductsEditView.css").toExternalForm());

        VBox modal = new VBox(16);
        modal.getStyleClass().add("modal");
        modal.setAlignment(Pos.CENTER);

        Label label = new Label(text);
        label.getStyleClass().add("modal-text");

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);

        Button yes = new Button("Ja");
        yes.getStyleClass().add("primary-button");
        yes.setOnAction(e -> {
            ((Pane)getParent()).getChildren().remove(overlay);
            if (yesAction != null) yesAction.run();
        });

        Button no = new Button("Nej");
        no.getStyleClass().add("secondary-button");
        no.setOnAction(e -> ((Pane)getParent()).getChildren().remove(overlay));

        buttons.getChildren().addAll(yes, no);
        modal.getChildren().addAll(label, buttons);
        overlay.getChildren().add(modal);

        ((Pane)getParent()).getChildren().add(overlay);
    }

    private void loadIngredients() {
        selectedIngredientsContainer.getChildren().clear();
        availableIngredientsContainer.getChildren().clear();
        selectedIngredientIds.clear();

        try {
            List<Ingredient> all = IngredientDAO.loadAll();
            List<Ingredient> selected = product == null
                    ? new ArrayList<>()
                    : IngredientDAO.loadByMenuItem(product.getItemID());

            for (Ingredient ing : selected) {
                selectedIngredientIds.add(ing.getIngredientID());
                selectedIngredientsContainer.getChildren().add(createIngredientCard(ing, false));
            }

            for (Ingredient ing : all) {
                if (!selectedIngredientIds.contains(ing.getIngredientID())) {
                    availableIngredientsContainer.getChildren().add(createIngredientCard(ing, true));
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private HBox createIngredientCard(Ingredient ingredient, boolean isAvailable) {

        HBox card = new HBox(10);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setUserData(ingredient.getIngredientID());

        ImageView img = new ImageView();
        img.setFitWidth(40);
        img.setFitHeight(40);

        String fileName = ingredient.getImageURL();

        if (fileName != null && !fileName.isBlank()) {

            String fullPath = INGREDIENT_IMAGE_PATH + fileName;

            var resource = getClass().getResource(fullPath);

            if (resource != null) {
                img.setImage(new Image(resource.toExternalForm()));
            } else {
                System.out.println("Missing ingredient image: " + fullPath);
            }
        }

        Label name = new Label(ingredient.getName());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button action = new Button(isAvailable ? "+" : "X");

        action.setOnAction(e -> toggleIngredient(card, isAvailable));

        card.getChildren().addAll(img, name, spacer, action);
        card.getStyleClass().add("ingredient-card");
        img.getStyleClass().add("ingredient-image");
        name.getStyleClass().add("ingredient-name");

        return card;
    }

    private void toggleIngredient(HBox card, boolean isAvailable) {

        int id = (Integer) card.getUserData();
        Button btn = (Button) card.getChildren().get(card.getChildren().size() - 1);

        if (isAvailable) {
            availableIngredientsContainer.getChildren().remove(card);
            selectedIngredientsContainer.getChildren().add(card);
            selectedIngredientIds.add(id);

            btn.setText("X");
            btn.setOnAction(e -> toggleIngredient(card, false));
        } else {
            selectedIngredientsContainer.getChildren().remove(card);
            availableIngredientsContainer.getChildren().add(card);
            selectedIngredientIds.remove(Integer.valueOf(id));

            btn.setText("+");
            btn.setOnAction(e -> toggleIngredient(card, true));
        }

        dirty = true;
    }
}
