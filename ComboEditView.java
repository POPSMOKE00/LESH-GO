package org.example.ui.admin.Edit;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.skin.ScrollPaneSkin;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.MenuItemDAO;
import org.example.backend.database.TypeDAO;
import org.example.ui.admin.View.SlotView;

import java.io.File;
import java.sql.SQLException;
import java.util.*;

public class ComboEditView extends BorderPane {

    // Base sizes (preferred only; layout is responsive)
    private static final double SLOT_W = 220;
    private static final double SLOT_H = 160;

    private static final String COMBO_IMAGE_FOLDER = "Menu/combos/"; // adjust if needed

    private final Runnable onSaveCallback;
    private final Runnable backAction;

    private Combo combo; // replace reference on save
    private StackPane rootStack;

    // left fields
    private TextField nameField;
    private TextArea descField;
    private TextField priceField;
    private ImageView comboImageView;
    private String selectedImagePath;
    private Label itemsTotalLabel;
    private Button saveBtn;

    // Items / types cache
    private final Map<Integer, Item> allItemsById = new HashMap<>();
    private final Map<Integer, String> typeNameByItemId = new HashMap<>();
    private final Map<ComboPartType, List<Item>> itemsByType = new EnumMap<>(ComboPartType.class);

    // Selected: MAX 1 per type
    private final Map<ComboPartType, Integer> selectedItemIdByType = new EnumMap<>(ComboPartType.class);
    private final Map<ComboPartType, Integer> originalSelectedItemIdByType = new EnumMap<>(ComboPartType.class);

    // right side selection/list
    private ComboPartType selectedType = ComboPartType.MAIN;
    private Label typeListTitle;
    private ListView<Item> typeListView;

    // slots
    private SlotView mainSlot, drinkSlot, dessertSlot, snackSlot, dipSlot;

    // change tracking
    private final String originalName;
    private final String originalDesc;
    private final String originalImage;
    private final String originalPriceText;

    public ComboEditView(Combo combo, Runnable onSaveCallback, Runnable backAction) {
        this.combo = (combo == null) ? new Combo(0, "", 0f, null, "") : combo;
        this.onSaveCallback = onSaveCallback;
        this.backAction = backAction;

        this.originalName = this.combo.getName();
        this.originalDesc = this.combo.getDesc() == null ? "" : this.combo.getDesc();
        this.originalImage = this.combo.getImageURL();
        this.originalPriceText = String.valueOf(this.combo.getPrice());

        this.selectedImagePath = this.combo.getImageURL();

        setPadding(new Insets(20));
        getStyleClass().add("combo-edit-root");
        getStylesheets().add(
                Objects.requireNonNull(getClass().getResource("/CSS_Styling/Admin/EditViews/combo-edit.css")).toExternalForm()
        );

        setTop(buildHeader());

        HBox main = new HBox(30);
        main.setPadding(new Insets(20));

        VBox left = buildLeftSide();
        VBox right = buildRightSide();

        // Responsive: left/right take proportional width
        left.setMinWidth(360);
        left.setMaxWidth(Double.MAX_VALUE);
        left.prefWidthProperty().bind(widthProperty().multiply(0.48));

        right.setMinWidth(420);
        right.setMaxWidth(Double.MAX_VALUE);
        right.prefWidthProperty().bind(widthProperty().multiply(0.52));

        main.getChildren().addAll(left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);

        rootStack = new StackPane(main);
        setCenter(rootStack);

        setBottom(buildFooter());

        try {
            if (!skipDataLoadingForTests()) {
                preloadItemsAndTypes();
                loadComboItemsIfEditing();
            }
            originalSelectedItemIdByType.putAll(selectedItemIdByType);

            refreshAllSlots();
            updateItemsTotalPrice();
            setSelectedType(ComboPartType.MAIN);
            updateSaveButton();
        } catch (Exception e) {
            e.printStackTrace();
            showPopup("Error", "Failed to load combo data.");
        }
    }

    // ----------------- HEADER / FOOTER -----------------

    private Node buildHeader() {
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backBtn = new Button("←");
        backBtn.getStyleClass().add("btn-accent");
        backBtn.setPrefSize(40, 30);
        backBtn.setMinSize(40, 30);
        backBtn.setMaxSize(40, 30);
        backBtn.setOnAction(e -> backAction.run());

        Label title = new Label(this.combo.getComboID() == 0 ? "Lägg till combo" : "Redigera combo");
        title.getStyleClass().addAll("label-title", "header-title");

        Button deleteBtn = new Button("Ta bort combo");
        deleteBtn.getStyleClass().addAll("btn-accent", "compact");
        deleteBtn.setVisible(this.combo.getComboID() != 0);
        deleteBtn.setManaged(this.combo.getComboID() != 0);

        deleteBtn.setOnAction(e -> {
            try {
                ComboDAO.delete(this.combo.getComboID());
                onSaveCallback.run();
            } catch (Exception ex) {
                ex.printStackTrace();
                showPopup("Error", "Could not delete combo.");
            }
        });

        header.getChildren().addAll(backBtn, title, spacer, deleteBtn);
        return header;
    }

    private Node buildFooter() {
        saveBtn = new Button("Spara");
        saveBtn.getStyleClass().add("btn-accent");
        saveBtn.setDisable(true);
        saveBtn.setOnAction(e -> saveCombo());

        HBox footer = new HBox(saveBtn);
        footer.setPadding(new Insets(15));
        footer.setAlignment(Pos.CENTER_RIGHT);
        return footer;
    }

    // ----------------- LEFT SIDE -----------------

    private VBox buildLeftSide() {
        VBox left = new VBox(18);

        Label nameLabel = label("Combo namn");
        nameField = new TextField(combo.getName());
        nameField.setPromptText("T.ex. Classic combo");
        nameField.getStyleClass().add("input-field");

        Label descLabel = label("Beskrivning");
        descField = new TextArea(combo.getDesc() == null ? "" : combo.getDesc());
        descField.setPromptText("Kort beskrivning av combon");
        descField.setWrapText(true);
        descField.setPrefRowCount(5);
        descField.getStyleClass().add("text-area");

        Label priceLabel = label("Pris");
        priceField = new TextField(String.valueOf(combo.getPrice()));
        priceField.setPromptText("129");
        priceField.getStyleClass().add("input-field");

        HBox itemsTotalRow = new HBox(6);
        itemsTotalRow.setAlignment(Pos.CENTER_LEFT);

        Label itemsTotalTitle = new Label("Totalt produkt pris:");
        itemsTotalTitle.getStyleClass().add("label-muted");

        itemsTotalLabel = new Label("0.00 kr");
        itemsTotalLabel.getStyleClass().add("label-title");

        itemsTotalRow.getChildren().addAll(itemsTotalTitle, itemsTotalLabel);

        Label imgLabel = label("Måltid bild");

        comboImageView = new ImageView();
        comboImageView.setPreserveRatio(true);
        comboImageView.setSmooth(true);
        comboImageView.getStyleClass().add("combo-image-preview");

        comboImageView.fitWidthProperty().bind(left.widthProperty().subtract(40));
        comboImageView.setFitHeight(300);

        updateComboImagePreview(selectedImagePath);

        HBox imgSelector = new HBox(10);
        imgSelector.setAlignment(Pos.CENTER_LEFT);

        TextField imgField = new TextField();
        imgField.setPromptText("Välj bild från galleriet");
        imgField.getStyleClass().add("input-field");
        HBox.setHgrow(imgField, Priority.ALWAYS);

        Button browseBtn = new Button("Bläddra");
        browseBtn.getStyleClass().add("btn-accent");
        browseBtn.setOnAction(e -> selectImage(imgField));
        browseBtn.prefHeightProperty().bind(imgField.heightProperty());

        imgSelector.getChildren().addAll(imgField, browseBtn);

        // enable save when changed
        nameField.textProperty().addListener((obs, o, n) -> updateSaveButton());
        descField.textProperty().addListener((obs, o, n) -> updateSaveButton());
        priceField.textProperty().addListener((obs, o, n) -> updateSaveButton());

        left.getChildren().addAll(
                nameLabel, nameField,
                descLabel, descField,
                priceLabel, priceField,
                itemsTotalRow,
                imgLabel, comboImageView, imgSelector
        );
        return left;
    }

    private Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().addAll("label-section", "label-14");
        return l;
    }

    private void updateItemsTotalPrice() {
        double total = 0.0;

        for (Integer itemId : selectedItemIdByType.values()) {
            if (itemId == null) continue;
            Item item = allItemsById.get(itemId);
            if (item != null) total += item.getPrice(); // qty always 1
        }

        itemsTotalLabel.setText(String.format("%.2f kr", total));
    }

    private void selectImage(TextField imgField) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Välj combo bild");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        Stage stage = (Stage) getScene().getWindow();
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;

        selectedImagePath = COMBO_IMAGE_FOLDER + file.getName();
        imgField.setText(file.getName());

        updateComboImagePreview(selectedImagePath);
        updateSaveButton();
    }

    private void updateComboImagePreview(String pathOrUrl) {
        if (pathOrUrl == null || pathOrUrl.isBlank()) {
            comboImageView.setImage(null);
            return;
        }

        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://") || pathOrUrl.startsWith("file:")) {
            try {
                comboImageView.setImage(new Image(pathOrUrl, true));
                return;
            } catch (Exception ignored) {}
        }

        try {
            String resource = pathOrUrl.startsWith("/") ? pathOrUrl : ("/" + pathOrUrl);
            comboImageView.setImage(new Image(getClass().getResource(resource).toExternalForm()));
        } catch (Exception e) {
            try {
                comboImageView.setImage(new Image(pathOrUrl, true));
            } catch (Exception ignored) {
                comboImageView.setImage(null);
            }
        }
    }

    // ----------------- RIGHT SIDE (slots + list) -----------------

    private VBox buildRightSide() {
        VBox right = new VBox(16);

        GridPane grid = new GridPane();
        grid.setHgap(18);
        grid.setVgap(18);
        grid.setPadding(new Insets(10));
        grid.setAlignment(Pos.TOP_CENTER);
        grid.setMaxWidth(Double.MAX_VALUE);

        ColumnConstraints c0 = new ColumnConstraints();
        c0.setHgrow(Priority.ALWAYS);
        c0.setFillWidth(true);

        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setFillWidth(true);

        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        c2.setFillWidth(true);

        grid.getColumnConstraints().setAll(c0, c1, c2);

        RowConstraints r0 = new RowConstraints();
        r0.setVgrow(Priority.ALWAYS);
        r0.setFillHeight(true);

        RowConstraints r1 = new RowConstraints();
        r1.setVgrow(Priority.ALWAYS);
        r1.setFillHeight(true);

        grid.getRowConstraints().setAll(r0, r1);

        drinkSlot   = new SlotView("Drink",      SLOT_W,       SLOT_H,       () -> onSlotClicked(ComboPartType.DRINK));
        dessertSlot = new SlotView("Dessert",    SLOT_W,       SLOT_H,       () -> onSlotClicked(ComboPartType.DESSERT));
        mainSlot    = new SlotView("Main",       SLOT_W + 80,  SLOT_H + 80,  () -> onSlotClicked(ComboPartType.MAIN));
        snackSlot   = new SlotView("Snack/Side", SLOT_W,       SLOT_H,       () -> onSlotClicked(ComboPartType.SNACK));
        dipSlot     = new SlotView("Dip",        SLOT_W,       SLOT_H,       () -> onSlotClicked(ComboPartType.DIP));

        for (SlotView s : List.of(mainSlot, drinkSlot, dessertSlot, snackSlot, dipSlot)) {
            s.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        }

        grid.add(drinkSlot, 0, 0);
        grid.add(mainSlot, 1, 0, 1, 2);
        grid.add(snackSlot, 2, 0);
        grid.add(dessertSlot, 0, 1);
        grid.add(dipSlot, 2, 1);

        GridPane.setHgrow(mainSlot, Priority.ALWAYS);
        GridPane.setVgrow(mainSlot, Priority.ALWAYS);
        GridPane.setHgrow(drinkSlot, Priority.ALWAYS);
        GridPane.setVgrow(drinkSlot, Priority.ALWAYS);
        GridPane.setHgrow(snackSlot, Priority.ALWAYS);
        GridPane.setVgrow(snackSlot, Priority.ALWAYS);
        GridPane.setHgrow(dessertSlot, Priority.ALWAYS);
        GridPane.setVgrow(dessertSlot, Priority.ALWAYS);
        GridPane.setHgrow(dipSlot, Priority.ALWAYS);
        GridPane.setVgrow(dipSlot, Priority.ALWAYS);

        typeListTitle = new Label();
        typeListTitle.getStyleClass().addAll("label-title", "type-list-title");

        typeListView = new ListView<>();
        typeListView.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(typeListView, Priority.ALWAYS);
        typeListView.getStyleClass().add("add-list"); // reuse your list styling
        hideListViewScrollBars(typeListView);

        typeListView.setCellFactory(lv -> new ListCell<>() {
            private final HBox row = new HBox(12);
            private final ImageView img = new ImageView();
            private final VBox texts = new VBox(2);
            private final Label name = new Label();
            private final Label subtitle = new Label();

            {
                row.setAlignment(Pos.CENTER_LEFT);

                img.setFitWidth(44);
                img.setFitHeight(44);
                img.setPreserveRatio(true);
                img.setSmooth(true);

                name.getStyleClass().addAll("label-title", "add-item-name");
                subtitle.getStyleClass().addAll("label-muted", "add-item-subtitle");

                texts.getChildren().addAll(name, subtitle);
                row.getChildren().addAll(img, texts);
            }

            @Override
            protected void updateItem(Item it, boolean empty) {
                super.updateItem(it, empty);

                if (empty || it == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }

                name.setText(it.getName() == null ? "" : it.getName());

                String typeName = typeNameByItemId.get(it.getItemID());
                subtitle.setText(typeName == null ? "" : typeName);

                img.setImage(null);
                try {
                    if (it.getImageURL() != null && !it.getImageURL().isBlank()) {
                        img.setImage(new Image(it.getImageURL(), true));
                    }
                } catch (Exception ignored) {}

                setText(null);
                setGraphic(row);
            }
        });

        // Single click replaces active item for selectedType
        typeListView.setOnMouseClicked(e -> {
            Item picked = typeListView.getSelectionModel().getSelectedItem();
            if (picked == null) return;

            // Replace active item for currently selected type
            selectedItemIdByType.put(selectedType, picked.getItemID());

            refreshAllSlots();
            updateItemsTotalPrice();
            rebuildTypeList(); // refresh list to hide the now-active item
            updateSaveButton();
        });

        // Wrap list in a ScrollPane to keep your "type-scroll" class behavior
        VBox listBox = new VBox(typeListView);
        listBox.setPadding(new Insets(10));

        ScrollPane scroll = new ScrollPane(listBox);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(420);
        scroll.getStyleClass().add("type-scroll");
        scroll.setPannable(true);
        hideScrollBars(scroll);

        right.getChildren().addAll(grid, typeListTitle, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        return right;
    }

    private void hideScrollBars(ScrollPane sp) {
        sp.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin instanceof ScrollPaneSkin) {
                for (Node n : sp.lookupAll(".scroll-bar")) {
                    n.setVisible(false);
                    n.setManaged(false);
                }
            }
        });
        sp.sceneProperty().addListener((obs, o, n) -> {
            if (n != null) {
                for (Node node : sp.lookupAll(".scroll-bar")) {
                    node.setVisible(false);
                    node.setManaged(false);
                }
            }
        });
    }

    private void hideListViewScrollBars(ListView<?> list) {
        list.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            list.lookupAll(".scroll-bar").forEach(node -> {
                node.setVisible(false);
                node.setManaged(false);
            });
        });
    }

    private void setSelectedType(ComboPartType type) {
        selectedType = type;

        mainSlot.setSelected(type == ComboPartType.MAIN);
        drinkSlot.setSelected(type == ComboPartType.DRINK);
        dessertSlot.setSelected(type == ComboPartType.DESSERT);
        snackSlot.setSelected(type == ComboPartType.SNACK);
        dipSlot.setSelected(type == ComboPartType.DIP);

        typeListTitle.setText("Items (" + type.displayName + ")");
        rebuildTypeList();
    }

    private void rebuildTypeList() {

        Integer activeId = selectedItemIdByType.get(selectedType);

        List<Item> base = itemsByType.getOrDefault(selectedType, List.of());

        List<Item> filtered = base.stream()
                .filter(it -> activeId == null || it.getItemID() != activeId)
                .sorted(Comparator.comparing(Item::getName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();

        typeListView.getItems().setAll(filtered);
}

    // ----------------- DATA LOADING -----------------

    private void preloadItemsAndTypes() throws SQLException {
        List<Item> all = MenuItemDAO.loadAll();
        for (Item it : all) allItemsById.put(it.getItemID(), it);

        typeNameByItemId.putAll(TypeDAO.getTypeNamesForItems(allItemsById.keySet()));

        for (ComboPartType t : ComboPartType.values()) itemsByType.put(t, new ArrayList<>());

        for (Item it : all) {
            ComboPartType t = ComboPartType.fromDbName(typeNameByItemId.get(it.getItemID()));
            if (t != null) itemsByType.get(t).add(it);
        }
    }

    private void loadComboItemsIfEditing() throws SQLException {
        selectedItemIdByType.clear();

        if (combo.getComboID() == 0) return;

        // DB might contain old invalid data (multiple of same type / qty > 1).
        // We take the first item per type and ignore quantities.
        Map<Item, Integer> withQty = ComboDAO.loadComboItemsWithQty(combo.getComboID());

        for (Item item : withQty.keySet()) {
            if (item == null) continue;
            ComboPartType t = ComboPartType.fromDbName(typeNameByItemId.get(item.getItemID()));
            if (t == null) continue;

            // keep first per type (do not overwrite)
            selectedItemIdByType.putIfAbsent(t, item.getItemID());
        }
    }

    private void onSlotClicked(ComboPartType type) {
        // If user clicks the currently selected type again, toggle-remove its item
        if (selectedType == type) {
            Integer activeId = selectedItemIdByType.get(type);
            if (activeId != null) {
                selectedItemIdByType.remove(type);

                refreshAllSlots();
                updateItemsTotalPrice();
                rebuildTypeList();   // list will now include the removed item again
                updateSaveButton();
                return;
            }
        }

        // Otherwise just select the type normally
        setSelectedType(type);
    }

    private void refreshAllSlots() {
        mainSlot.setItem(getSelectedItem(ComboPartType.MAIN));
        drinkSlot.setItem(getSelectedItem(ComboPartType.DRINK));
        dessertSlot.setItem(getSelectedItem(ComboPartType.DESSERT));
        snackSlot.setItem(getSelectedItem(ComboPartType.SNACK));
        dipSlot.setItem(getSelectedItem(ComboPartType.DIP));
    }

    private Item getSelectedItem(ComboPartType type) {
        Integer id = selectedItemIdByType.get(type);
        return (id == null) ? null : allItemsById.get(id);
    }

    // ----------------- SAVE + CHANGE TRACKING -----------------

    private void saveCombo() {
        try {
            String name = nameField.getText().trim();
            String desc = descField.getText() == null ? "" : descField.getText().trim();

            if (name.isBlank()) {
                showPopup("Cannot save", "Combo måste ha ett namn.");
                return;
            }

            float price;
            try {
                price = Float.parseFloat(priceField.getText().trim());
            } catch (Exception ex) {
                showPopup("Cannot save", "Pris måste vara ett nummer.");
                return;
            }

            Combo toSave = new Combo(combo.getComboID(), name, price, selectedImagePath, desc);

            if (toSave.getComboID() == 0) {
                int newId = ComboDAO.insert(toSave);
                combo = new Combo(newId, name, price, selectedImagePath, desc);
            } else {
                ComboDAO.update(toSave);
                combo = toSave;
            }

            // Convert selections to DAO format: itemId -> qty (always 1)
            Map<Integer, Integer> itemQty = new LinkedHashMap<>();
            for (ComboPartType t : ComboPartType.values()) {
                Integer itemId = selectedItemIdByType.get(t);
                if (itemId != null) itemQty.put(itemId, 1);
            }

            ComboDAO.updateComboItems(combo.getComboID(), itemQty);

            showPopup("Saved!", "Combo sparades.", onSaveCallback);

        } catch (Exception e) {
            e.printStackTrace();
            showPopup("Error", "Could not save combo.");
        }
    }

    private void updateSaveButton() {
        saveBtn.setDisable(!hasChanges());
    }

    private boolean hasChanges() {
        if (!Objects.equals(nameField.getText(), originalName)) return true;
        if (!Objects.equals(descField.getText(), originalDesc)) return true;
        if (!Objects.equals(String.valueOf(selectedImagePath), String.valueOf(originalImage))) return true;
        if (!Objects.equals(priceField.getText(), originalPriceText)) return true;
        return !selectedItemIdByType.equals(originalSelectedItemIdByType);
    }

    // ----------------- POPUP (kept as your simple overlay style) -----------------

    private void showPopup(String titleText, String messageText) {
        showPopup(titleText, messageText, null);
    }

    private void showPopup(String titleText, String messageText, Runnable afterClose) {
        // Minimal inline overlay (kept simple; uses your existing CSS classes)
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("overlay-dim");

        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(12, 16, 12, 16));
        box.setMaxWidth(360);

        box.setMinHeight(Region.USE_PREF_SIZE);
        box.setPrefHeight(Region.USE_COMPUTED_SIZE);
        box.setMaxHeight(Region.USE_PREF_SIZE);

        box.getStyleClass().add("overlay-box");

        Label title = new Label(titleText == null ? "" : titleText);
        title.getStyleClass().addAll("label-title", "overlay-title");

        Label msg = new Label(messageText == null ? "" : messageText);
        msg.setWrapText(true);
        msg.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        msg.getStyleClass().addAll("label-muted", "overlay-msg");

        Button ok = new Button("OK");
        ok.getStyleClass().addAll("btn-accent", "ok-button");

        Runnable close = () -> {
            rootStack.getChildren().remove(overlay);
            if (afterClose != null) afterClose.run();
        };

        ok.setOnAction(e -> close.run());
        box.getChildren().addAll(title, msg, ok);
        overlay.getChildren().add(box);

        overlay.setOnMouseClicked(e -> close.run());
        box.setOnMouseClicked(e -> e.consume());

        rootStack.getChildren().add(overlay);
    }

    // ----------------- TYPE MAPPING (DB names) -----------------

    private enum ComboPartType {
        MAIN("Main"),
        SNACK("Snack/Side"),
        DRINK("Drink"),
        DESSERT("Dessert"),
        DIP("Dip");

        final String displayName;
        ComboPartType(String displayName) { this.displayName = displayName; }

        static ComboPartType fromDbName(String dbName) {
            if (dbName == null) return null;
            String s = dbName.trim().toLowerCase();
            return switch (s) {
                case "main" -> MAIN;
                case "snack/side" -> SNACK;
                case "drink" -> DRINK;
                case "dessert" -> DESSERT;
                case "dip" -> DIP;
                default -> null;
            };
        }
    }

    // inside ComboEditView (for tests)
    protected boolean skipDataLoadingForTests() {
        return false;
    }
}