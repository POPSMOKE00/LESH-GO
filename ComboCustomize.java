package org.example.ui.customer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.MealCustomizerDataLoader;
import org.example.backend.database.MenuItemDAO;
import org.example.backend.database.ComboCartDAO;
import org.example.backend.coreLogic.Base;
import org.example.backend.database.TypeDAO;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.*;

public class ComboCustomize extends BorderPane {

    private final Combo combo;
    private final Menu menu;
    private final Pane parentContainer;
    private final List<Node> previousChildren;
    private VBox selectionSummaryBox;
    private Label comboTotalLabel;

    private final Integer editingCartComboID;
    private final boolean editMode;

    private final Map<String, List<ComboDAO.TypedComboLine>> byType = new LinkedHashMap<>();

    private final Map<String, Item> selectedItemByType = new LinkedHashMap<>();
    private final Map<String, Integer> selectedQtyByType = new LinkedHashMap<>();

    private final Map<Integer, MealCustomizerPage.Preset> presetByItemId = new HashMap<>();
    private final Map<Integer, String> customizationSummaryByItemId = new HashMap<>();
    private final Map<Integer, Float> customizedUnitPriceByItemId = new HashMap<>();

    public ComboCustomize(Combo combo, Pane parentContainer, List<Node> previousChildren, Menu menu) {
        this(combo, parentContainer, previousChildren, menu, null);
    }

    public ComboCustomize(
            Combo combo,
            Pane parentContainer,
            List<Node> previousChildren,
            Menu menu,
            Integer editingCartComboID
    ) {
        this.combo = combo;
        this.parentContainer = parentContainer;
        this.previousChildren = previousChildren;
        this.menu = menu;
        this.editingCartComboID = editingCartComboID;
        this.editMode = editingCartComboID != null;

        setPadding(new Insets(20));
        setTop(buildHeader());

        HBox customizeArea = new HBox(24);
        customizeArea.setPadding(new Insets(20));
        customizeArea.setAlignment(Pos.TOP_LEFT);
        customizeArea.setFillHeight(true);

        setCenter(customizeArea);

        loadData();
        initTemporarySelections();

        if (editMode) {
            loadSelectionsFromExistingCartCombo();
        }

        buildColumnsLayout(customizeArea);
    }

    private Node buildHeader() {
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button backBtn = new Button("←");
        backBtn.setWrapText(false);
        backBtn.setTextOverrun(javafx.scene.control.OverrunStyle.CLIP);
        backBtn.setPrefWidth(60);
        backBtn.setMinWidth(60);
        backBtn.setMaxWidth(60);
        backBtn.setPrefHeight(44);
        backBtn.setMinHeight(44);
        backBtn.setMaxHeight(44);
        backBtn.setOnAction(e -> goBack());

        Label title = new Label(combo.getName());
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        header.getChildren().addAll(backBtn, title, spacer);
        return header;
    }


    private void loadData() {
        byType.clear();
        try {
            List<ComboDAO.TypedComboLine> lines = ComboDAO.loadComboItemsWithType(combo.getComboID());
            for (ComboDAO.TypedComboLine line : lines) {
                byType.computeIfAbsent(line.getTypeName(), k -> new ArrayList<>()).add(line);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            byType.put("Fel", new ArrayList<>());
        }
    }

    private void loadSelectionsFromExistingCartCombo() {
        if (editingCartComboID == null) return;

        try {
            var savedItems = ComboCartDAO.loadCartComboItems(editingCartComboID);

            Map<Integer, Integer> savedQtyByItemId = new LinkedHashMap<>();
            for (ComboCartDAO.CartComboItemEntry entry : savedItems) {
                savedQtyByItemId.put(entry.getItemID(), entry.getQuantity());

                String summary = entry.getCustomizationSummary();
                if (summary != null && !summary.isBlank()) {
                    customizationSummaryByItemId.put(entry.getItemID(), summary);
                    customizedUnitPriceByItemId.put(entry.getItemID(), (float) entry.getItemPrice());
                    presetByItemId.put(entry.getItemID(), presetFromSummary(summary));
                }
            }

            for (String typeName : byType.keySet()) {
                try {
                    List<Item> allTypeCandidates = TypeDAO.loadByTypeName(typeName);

                    for (Item candidate : allTypeCandidates) {
                        int itemID = candidate.getItemID();

                        if (savedQtyByItemId.containsKey(itemID)) {
                            selectedItemByType.put(typeName, candidate);
                            selectedQtyByType.put(typeName, savedQtyByItemId.get(itemID));
                            break;
                        }
                    }
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void initTemporarySelections() {
        selectedItemByType.clear();
        selectedQtyByType.clear();

        for (Map.Entry<String, List<ComboDAO.TypedComboLine>> e : byType.entrySet()) {
            String type = e.getKey();
            List<ComboDAO.TypedComboLine> lines = e.getValue();

            if (!lines.isEmpty()) {
                selectedItemByType.put(type, lines.get(0).getItem());
                selectedQtyByType.put(type, lines.get(0).getQty());
            } else {
                selectedItemByType.put(type, null);
                selectedQtyByType.put(type, 1);
            }
        }
    }

    private void buildColumnsLayout(HBox host) {
        host.getChildren().clear();

        if (byType.isEmpty()) {
            host.getChildren().add(new Label("Inga produkter hittades."));
            return;
        }

        String mainKey = findMainKey();

        VBox mainCol = new VBox(12);
        mainCol.setAlignment(Pos.TOP_CENTER);

        ComboSlotCard mainCard = new ComboSlotCard(
                mainKey,
                140,
                () -> openMainMealCustomizer(mainKey)
        );

        double mainW = 240;
        double mainH = 300;
        mainCard.setPrefSize(mainW, mainH);
        mainCard.setMinSize(mainW, mainH);
        mainCard.setMaxSize(mainW, mainH);

        mainCard.setItem(selectedItemByType.get(mainKey));
        mainCard.setSelected(true);
        mainCard.setSubText("Customize ingredients");

        mainCard.setOnMouseClicked(e -> {
            openMainMealCustomizer(mainKey);
            e.consume();
        });

        mainCol.getChildren().add(mainCard);

        HBox columns = new HBox(16);
        columns.setAlignment(Pos.TOP_LEFT);

        for (String type : byType.keySet()) {
            if (type.equals(mainKey)) continue;
            columns.getChildren().add(buildTypeColumn(type));
        }

        VBox rightPanel = buildRightPanel();

        host.getChildren().addAll(mainCol, columns, rightPanel);
        HBox.setHgrow(columns, Priority.ALWAYS);
    }

    private String findMainKey() {
        String mainKey = null;
        for (String k : byType.keySet()) {
            if (k != null && k.trim().equalsIgnoreCase("Main")) {
                mainKey = k;
                break;
            }
        }
        if (mainKey == null) {
            mainKey = byType.keySet().iterator().next();
        }
        return mainKey;
    }

    private VBox buildTypeColumn(String typeName) {
        VBox col = new VBox(10);
        col.setAlignment(Pos.TOP_CENTER);
        col.setPrefWidth(200);
        col.setMinWidth(200);

        ComboSlotCard previewCard = new ComboSlotCard(typeName, 70, null);
        previewCard.setSelected(false);
        previewCard.setItem(selectedItemByType.get(typeName));
        applyPreviewStyle(previewCard, true);

        Separator sep = new Separator();
        sep.setMaxWidth(Double.MAX_VALUE);
        sep.setStyle("""
            -fx-opacity: 0.7;
        """);

        VBox list = new VBox(14);
        list.setPadding(new Insets(8));
        list.setFillWidth(true);
        list.setAlignment(Pos.TOP_CENTER);

        List<Item> candidates;
        try {
            candidates = TypeDAO.loadByTypeName(typeName);
        } catch (SQLException ex) {
            ex.printStackTrace();
            candidates = List.of();
        }

        Item current = selectedItemByType.get(typeName);
        int currentId = (current == null) ? -1 : current.getItemID();

        boolean any = false;

        final List<Item> finalCandidates = candidates;

        // holder so the onPick lambda can call rebuild[0].run()
        final Runnable[] rebuild = new Runnable[1];

        rebuild[0] = () -> {
            list.getChildren().clear();

            Item currentNow = selectedItemByType.get(typeName);
            int currentNowId = (currentNow == null) ? -1 : currentNow.getItemID();

            boolean anyNow = false;

            for (Item item : finalCandidates) {
                if (item == null) continue;
                if (item.getItemID() == currentNowId) continue; // hide active from list

                anyNow = true;

                VBox tile = buildItemTileClickable(item, () -> {
                    selectedItemByType.put(typeName, item);
                    selectedQtyByType.put(typeName, 1);
                    previewCard.setItem(item);

                    // refresh list so old active re-appears and new active disappears
                    rebuild[0].run();
                    refreshSelectionSummary();
                });

                list.getChildren().add(tile);
            }

            if (!anyNow) {
                Label empty = new Label("Inga val för denna typ.");
                empty.setStyle("-fx-text-fill: #666;");
                list.getChildren().add(empty);
            }
        };

        // initial build
        rebuild[0].run();

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("""
            -fx-background-color: transparent;
            -fx-background: transparent;
            -fx-border-color: transparent;
        """);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        col.getChildren().addAll(previewCard, sep, scroll);
        return col;
    }

    private VBox buildItemTileClickable(Item item, Runnable onPick) {
        VBox tile = new VBox(8);
        tile.setAlignment(Pos.CENTER);
        tile.setPadding(new Insets(10));
        tile.setPrefWidth(170);
        tile.setMaxWidth(Double.MAX_VALUE);

        tile.setStyle("""
            -fx-background-color: #fafafa;
            -fx-background-radius: 12;
            -fx-border-color: #e3e3e3;
            -fx-border-radius: 12;
        """);

        ImageView img = loadImage("/" + item.getImageURL());
        if (img == null) img = loadImage("/Menu/items/placeholder.png");

        if (img != null) {
            img.setFitWidth(110);
            img.setFitHeight(110);
            img.setPreserveRatio(true);
            img.setSmooth(true);
        }

        Label name = new Label(item.getName() == null ? "" : item.getName());
        name.setWrapText(true);
        name.setMaxWidth(150);
        name.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        name.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #111;");

        tile.getChildren().addAll(img, name);

        tile.setOnMouseClicked(e -> {
            if (onPick != null) onPick.run();
            e.consume();
        });

        tile.setOnMouseEntered(e -> tile.setStyle("""
            -fx-background-color: #f7f7f7;
            -fx-background-radius: 12;
            -fx-border-color: #ddd;
            -fx-border-radius: 12;
        """));

        tile.setOnMouseExited(e -> tile.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12;
            -fx-border-color: #ddd;
            -fx-border-radius: 12;
        """));

        return tile;
    }

    private ImageView loadImage(String resourcePath) {
        InputStream is = getClass().getResourceAsStream(resourcePath);
        if (is == null) return null;

        Image img = new Image(is);
        if (img.isError()) return null;

        return new ImageView(img);
    }

    private void goBack() {
        if (parentContainer instanceof StackPane sp) {
            sp.getChildren().remove(this);
        } else {
            parentContainer.getChildren().setAll(previousChildren);
        }

        if (editMode && menu.getCartOverlay() != null) {
            menu.getCartOverlay().showOverlayAgain();
            menu.getCartOverlay().refreshComboSection();
        }
    }

    private VBox buildRightPanel() {
        VBox box = new VBox(16);
        box.setAlignment(Pos.TOP_CENTER);
        box.setPadding(new Insets(14));
        box.setPrefWidth(280);
        box.setMinWidth(280);

        box.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 16;
            -fx-border-color: #e5e5e5;
            -fx-border-radius: 16;
        """);

        Label title = new Label("Din combo");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        selectionSummaryBox = new VBox(8);
        selectionSummaryBox.setFillWidth(true);

        ScrollPane scroll = new ScrollPane(selectionSummaryBox);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(360);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        Label total = new Label();
        total.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        this.comboTotalLabel = total;
        updateComboTotalLabel(total);

        Button addBtn = new Button(editMode ? "Spara" : "Lägg till combo");
        addBtn.setMaxWidth(Double.MAX_VALUE);
        addBtn.setPrefHeight(44);
        addBtn.setStyle("""
            -fx-background-color: #2e7d32;
            -fx-text-fill: white;
            -fx-font-weight: bold;
            -fx-background-radius: 10;
        """);

        addBtn.setOnAction(e -> saveCombo());

        box.getChildren().addAll(title, scroll, total, addBtn);

        refreshSelectionSummary();
        return box;
    }

    private void saveCombo() {
        try {
            Map<Integer, Integer> itemQtyMap = new LinkedHashMap<>();
            Map<Integer, Double> customPriceMap = new LinkedHashMap<>();
            Map<Integer, String> customSummaryMap = new LinkedHashMap<>();

            for (String type : byType.keySet()) {
                Item selected = selectedItemByType.get(type);
                int qty = selectedQtyByType.getOrDefault(type, 1);

                if (selected != null) {
                    int itemId = selected.getItemID();
                    itemQtyMap.put(itemId, qty);

                    if (customizedUnitPriceByItemId.containsKey(itemId)) {
                        customPriceMap.put(itemId, (double) customizedUnitPriceByItemId.get(itemId));
                    }

                    String summary = customizationSummaryByItemId.get(itemId);
                    if (summary != null && !summary.isBlank()) {
                        customSummaryMap.put(itemId, summary);
                    }
                }
            }

            Base base = menu.getBase();

            if (editMode && editingCartComboID != null) {
                ComboCartDAO.updateCartComboItems(
                        editingCartComboID,
                        itemQtyMap,
                        customPriceMap,
                        customSummaryMap,
                        calculateCurrentComboPrice()
                );
            } else {
                ComboCartDAO.addComboToCart(
                        base.getCartID(),
                        combo,
                        itemQtyMap,
                        customPriceMap,
                        customSummaryMap,
                        calculateCurrentComboPrice()
                );
            }

            menu.refreshRightSideCartFromDb();

            if (editMode && menu.getCartOverlay() != null) {
                menu.getCartOverlay().showOverlayAgain();
                menu.getCartOverlay().refreshComboSection();
            }

            goBack();

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void refreshSelectionSummary() {
        if (selectionSummaryBox == null) return;

        selectionSummaryBox.getChildren().clear();

        for (String type : byType.keySet()) {
            Item item = selectedItemByType.get(type);
            int qty = selectedQtyByType.getOrDefault(type, 1);

            VBox row = new VBox(4);
            row.setPadding(new Insets(8));
            row.setStyle("""
                -fx-background-color: #fafafa;
                -fx-background-radius: 10;
                -fx-border-color: #ececec;
                -fx-border-radius: 10;
            """);

            Label typeLbl = new Label(type);
            typeLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");

            Label itemLbl = new Label(item == null ? "-" : item.getName());
            itemLbl.setWrapText(true);
            itemLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

            Label qtyLbl = new Label(qty + "x");
            qtyLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #444;");

            row.getChildren().addAll(typeLbl, itemLbl, qtyLbl);

            String summary = null;
            if (item != null) {
                summary = customizationSummaryByItemId.get(item.getItemID());
            }

            if (summary != null && !summary.isBlank()) {
                Label summaryLbl = new Label(summary);
                summaryLbl.setWrapText(true);
                summaryLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #666;");
                row.getChildren().add(summaryLbl);
            }

            selectionSummaryBox.getChildren().add(row);
        }
    }

    private void applyPreviewStyle(ComboSlotCard card, boolean active) {
        if (active) {
            card.setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 14;
                -fx-border-radius: 14;
                -fx-border-color: transparent;
                -fx-border-width: 0;
            """);
        } else {
            card.setStyle("""
                -fx-background-color: white;
                -fx-background-radius: 14;
                -fx-border-radius: 14;
                -fx-border-color: #ddd;
                -fx-border-width: 1;
            """);
        }
    }


    private MealCustomizerPage.Preset presetFromSummary(String summary) {
        Set<String> removed = new HashSet<>();
        Set<String> extra = new HashSet<>();

        if (summary == null || summary.isBlank()) {
            return new MealCustomizerPage.Preset(removed, extra);
        }

        String[] parts = summary.split("\\s*\\|\\s*");
        for (String part : parts) {
            if (part == null || part.isBlank()) continue;

            String trimmed = part.trim();

            if (trimmed.regionMatches(true, 0, "Utan:", 0, "Utan:".length())) {
                String rest = trimmed.substring("Utan:".length()).trim();
                addCsvValues(rest, removed);
            } else if (trimmed.regionMatches(true, 0, "Extra:", 0, "Extra:".length())) {
                String rest = trimmed.substring("Extra:".length()).trim();
                addCsvValues(rest, extra);
            }
        }

        return new MealCustomizerPage.Preset(removed, extra);
    }

    private void addCsvValues(String csv, Set<String> target) {
        if (csv == null || csv.isBlank()) return;

        String[] values = csv.split("\\s*,\\s*");
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                target.add(value.trim());
            }
        }
    }


    private void openMainMealCustomizer(String mainKey) {
        Item mainItem = selectedItemByType.get(mainKey);
        if (mainItem == null) return;

        List<String> ingredientNames = new ArrayList<>();
        try {
            org.example.backend.database.IngredientDAO.loadByMenuItem(mainItem.getItemID())
                    .forEach(ing -> ingredientNames.add(ing.getName()));
        } catch (SQLException ex) {
            ex.printStackTrace();
            return;
        }

        if (ingredientNames.isEmpty()) {
            showIngredientCustomizePopup();
            return;
        }

        MealCustomizerDataLoader.Data data;
        try {
            data = MealCustomizerDataLoader.load(1);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return;
        }

        int itemId = mainItem.getItemID();

        MealCustomizerPage.Preset preset =
                presetByItemId.getOrDefault(itemId, MealCustomizerPage.Preset.empty());

        float unitPrice =
                customizedUnitPriceByItemId.getOrDefault(itemId, mainItem.getPrice());

        Parent overlay = new MealCustomizerPage(
                mainItem.getName(),
                mainItem.getImageURL(),
                mainItem.getPrice(),
                1,
                preset,
                data.addOns(),
                ingredientNames,
                (result) -> {
                    presetByItemId.put(itemId, result.preset());
                    customizationSummaryByItemId.put(itemId, result.summary());
                    customizedUnitPriceByItemId.put(itemId, result.unitPrice());

                    removeMealCustomizerOverlay();
                    refreshSelectionSummary();
                    refreshRightPanelTotal();
                },
                this::removeMealCustomizerOverlay,
                true
        ).buildOverlay();

        if (parentContainer instanceof StackPane sp) {
            sp.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));
            sp.getChildren().add(overlay);
        }
    }

    private void removeMealCustomizerOverlay() {
        if (parentContainer instanceof StackPane sp) {
            sp.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));
        }
    }

    private void showIngredientCustomizePopup() {
        Stage popup = new Stage(StageStyle.UNDECORATED);
        popup.initModality(Modality.APPLICATION_MODAL);

        if (getScene() != null && getScene().getWindow() != null) {
            popup.initOwner(getScene().getWindow());
        }

        Label title = new Label("Not available");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label msg = new Label("This item does not have ingredients to customize");
        msg.setWrapText(true);
        msg.setStyle("-fx-font-size: 14px; -fx-text-fill: #333;");

        Button ok = new Button("OK");
        ok.setDefaultButton(true);
        ok.setOnAction(e -> popup.close());

        VBox content = new VBox(10, title, new Separator(), msg, ok);
        content.setPadding(new Insets(16));
        content.setAlignment(Pos.CENTER_LEFT);

        content.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 14;
            -fx-border-color: #ddd;
            -fx-border-radius: 14;
        """);

        StackPane root = new StackPane(content);
        root.setPadding(new Insets(12));
        root.setStyle("-fx-background-color: rgba(0,0,0,0.35);");

        Scene scene = new Scene(root);
        scene.setFill(null);

        root.setOnMouseClicked(e -> {
            if (e.getTarget() == root) popup.close();
        });

        popup.setScene(scene);
        popup.sizeToScene();
        popup.centerOnScreen();
        popup.showAndWait();
    }

    private String money(double value) {
        return String.format(Locale.forLanguageTag("sv-SE"), "%.2f kr", value);
    }

    private String findMainTypeKey() {
        for (String key : byType.keySet()) {
            if (key != null && key.trim().equalsIgnoreCase("Main")) {
                return key;
            }
        }
        return byType.isEmpty() ? null : byType.keySet().iterator().next();
    }

    private double calculateCurrentComboPrice() {
        double total = combo.getPrice();

        String mainKey = findMainTypeKey();
        if (mainKey == null) return total;

        Item mainItem = selectedItemByType.get(mainKey);
        if (mainItem == null) return total;

        double baseMainPrice = mainItem.getPrice();
        double customizedMainPrice = customizedUnitPriceByItemId.getOrDefault(mainItem.getItemID(), mainItem.getPrice());

        double extraDelta = customizedMainPrice - baseMainPrice;
        if (extraDelta > 0) {
            total += extraDelta;
        }

        return total;
    }

    private void updateComboTotalLabel(Label label) {
        if (label == null) return;
        label.setText(money(calculateCurrentComboPrice()));
    }

    private void refreshRightPanelTotal() {
        updateComboTotalLabel(comboTotalLabel);
    }
    
}