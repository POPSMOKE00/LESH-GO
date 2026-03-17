package org.example.ui.customer;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.example.backend.coreLogic.Base;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;
import org.example.backend.coreLogic.Orderable;
import org.example.backend.database.CartDAO;
import org.example.backend.database.ComboCartDAO;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.DatabaseConnection;
import org.example.backend.database.MenuItemDAO;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

public class RecommendPage {

    private static final Locale SV = Locale.forLanguageTag("sv-SE");

    private final Base base;
    private final Stage stage;
    private final List<Orderable> recommendedProducts = new ArrayList<>();
    private StackPane rootStack;

    public RecommendPage(Base base, Stage stage) {
        this.base = base;
        this.stage = stage;
        loadRecommendations();
    }

    public Parent getScreen() {
        rootStack = new StackPane();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-bg");

        Button orderMoreBtn = new Button("Beställ mer");
        orderMoreBtn.getStyleClass().add("cancel-btn");
        orderMoreBtn.setOnAction(e -> switchToMenu(false));

        Button cartBtn = new Button("Gå till kundvagn");
        cartBtn.getStyleClass().add("pay-btn");
        cartBtn.setOnAction(e -> switchToMenu(true));

        Label title = new Label("Produkter vi rekommenderar");
        title.setFont(Font.font("Arial", 32));
        title.getStyleClass().add("page-title");

        Region leftSpacer = new Region();
        Region rightSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);

        HBox topBar = new HBox(20, orderMoreBtn, leftSpacer, title, rightSpacer, cartBtn);
        topBar.setAlignment(Pos.CENTER);
        topBar.setPadding(new Insets(20));

        GridPane grid = new GridPane();
        grid.setAlignment(Pos.TOP_CENTER);
        grid.setHgap(25);
        grid.setVgap(25);
        grid.setPadding(new Insets(20, 30, 30, 30));

        buildGrid(grid, 3);

        root.widthProperty().addListener((obs, oldVal, newVal) -> {
            double width = newVal.doubleValue();
            int cols = width > 1400 ? 3 : (width > 900 ? 2 : 1);
            buildGrid(grid, cols);
        });

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToWidth(true);
        scrollPane.setPannable(true);

        root.setTop(topBar);
        root.setCenter(scrollPane);

        rootStack.getChildren().add(root);

        return rootStack;
    }

    private void showAddedToast(String productName) {
        if (rootStack == null) return;

        Label toast = new Label("✓  " + productName + " lades till i kundvagnen");
        toast.setStyle(
            "-fx-background-color: #2e7d32;" +
            "-fx-text-fill: white;" +
            "-fx-font-size: 18px;" +
            "-fx-font-weight: bold;" +
            "-fx-padding: 16 32 16 32;" +
            "-fx-background-radius: 12;"
        );
        toast.setMaxWidth(600);

        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 60, 0));

        rootStack.getChildren().add(toast);

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> {
            FadeTransition fade = new FadeTransition(Duration.millis(400), toast);
            fade.setFromValue(1.0);
            fade.setToValue(0.0);
            fade.setOnFinished(ev -> rootStack.getChildren().remove(toast));
            fade.play();
        });
        pause.play();
    }

    private void loadRecommendations() {
        recommendedProducts.clear();

        try {
            Set<Integer> cartItemIDs = getCartItemIDs();
            Set<Integer> cartCategoryIDs = getCategoriesForItems(cartItemIDs);

            List<Orderable> candidates = new ArrayList<>();

            if (!cartCategoryIDs.isEmpty()) {
                List<Item> sameCatItems = getItemsInCategories(cartCategoryIDs, cartItemIDs);
                candidates.addAll(sameCatItems);
            }

            if (candidates.size() < 6) {
                List<Combo> combos = ComboDAO.loadAll();
                for (Combo c : combos) {
                    boolean alreadyIn = false;
                    for (Orderable p : candidates) {
                        if (p.isCombo() && ((Combo) p).getComboID() == c.getComboID()) {
                            alreadyIn = true;
                            break;
                        }
                    }
                    if (!alreadyIn) candidates.add(c);
                }
            }

            if (candidates.size() < 6) {
                List<Item> allItems = MenuItemDAO.loadAll();
                for (Item item : allItems) {
                    if (cartItemIDs.contains(item.getItemID())) continue;
                    boolean alreadyIn = false;
                    for (Orderable p : candidates) {
                        if (!p.isCombo() && p.getItemID() == item.getItemID()) {
                            alreadyIn = true;
                            break;
                        }
                    }
                    if (!alreadyIn) candidates.add(item);
                }
            }

            Collections.shuffle(candidates);
            if (candidates.size() > 6) candidates.subList(6, candidates.size()).clear();
            recommendedProducts.addAll(candidates);

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private Set<Integer> getCartItemIDs() throws SQLException {
        Set<Integer> ids = new LinkedHashSet<>();
        String sql = "SELECT itemID FROM cartItems WHERE cartID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, base.getCartID());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("itemID"));
            }
        }
        return ids;
    }

    private Set<Integer> getCategoriesForItems(Set<Integer> itemIDs) throws SQLException {
        Set<Integer> categoryIDs = new LinkedHashSet<>();
        if (itemIDs.isEmpty()) return categoryIDs;
        String sql = "SELECT DISTINCT categoryID FROM menuItemCategories WHERE itemID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int itemID : itemIDs) {
                stmt.setInt(1, itemID);
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) categoryIDs.add(rs.getInt("categoryID"));
                }
            }
        }
        return categoryIDs;
    }

    private List<Item> getItemsInCategories(Set<Integer> categoryIDs, Set<Integer> excludeItemIDs) throws SQLException {
        List<Item> result = new ArrayList<>();
        if (categoryIDs.isEmpty()) return result;

        StringBuilder inClause = new StringBuilder();
        boolean first = true;
        for (int ignored : categoryIDs) {
            if (!first) inClause.append(",");
            inClause.append("?");
            first = false;
        }

        String sql =
            "SELECT mi.itemID, mi.name, mi.price, mi.imageURL, mi.description " +
            "FROM menuItems mi " +
            "JOIN menuItemCategories mic ON mi.itemID = mic.itemID " +
            "WHERE mic.categoryID IN (" + inClause + ") " +
            "ORDER BY mi.name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            int idx = 1;
            for (int catID : categoryIDs) stmt.setInt(idx++, catID);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int itemID = rs.getInt("itemID");
                    if (excludeItemIDs.contains(itemID)) continue;
                    Item item = new Item(itemID, rs.getString("name"), rs.getFloat("price"), true);
                    item.setImageURL(rs.getString("imageURL"));
                    item.changeDescription(rs.getString("description"));
                    result.add(item);
                }
            }
        }
        return result;
    }

    private void buildGrid(GridPane grid, int columns) {
        grid.getChildren().clear();
        for (int i = 0; i < recommendedProducts.size(); i++) {
            grid.add(createItemBox(recommendedProducts.get(i)), i % columns, i / columns);
        }
    }

    private VBox createItemBox(Orderable product) {
        VBox itemBox = new VBox(12);
        itemBox.setAlignment(Pos.CENTER);
        itemBox.getStyleClass().add("item-box");
        itemBox.setPrefWidth(300);
        itemBox.setMaxWidth(300);

        ImageView img = new ImageView(loadSafeImage(product.getImageURL()));
        img.setFitWidth(200);
        img.setFitHeight(180);
        img.setPreserveRatio(true);

        Label nameLabel = new Label(product.getName());
        nameLabel.setFont(Font.font(18));
        nameLabel.setWrapText(true);
        nameLabel.setAlignment(Pos.CENTER_LEFT);

        Label priceLabel = new Label(formatPrice(product.getPrice()));
        priceLabel.setFont(Font.font(18));
        priceLabel.setMinWidth(Region.USE_PREF_SIZE);
        priceLabel.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox nameAndPrice = new HBox(8, nameLabel, spacer, priceLabel);
        nameAndPrice.setAlignment(Pos.CENTER);
        nameAndPrice.setPadding(new Insets(0, 10, 0, 10));
        nameAndPrice.setMaxWidth(280);

        Button addBtn = new Button("Lägg till");
        addBtn.getStyleClass().add("add-btn");
        addBtn.setOnAction(e -> addRecommendedProduct(product));

        itemBox.getChildren().addAll(img, nameAndPrice, addBtn);

        return itemBox;
    }

    private void addRecommendedProduct(Orderable product) {
        try {
            if (product.isCombo()) {
                Combo combo = (Combo) product;
                Map<Item, Integer> comboItems = ComboDAO.loadComboItemsWithQty(combo.getComboID());
                java.util.Map<Integer, Integer> itemQuantities = new java.util.LinkedHashMap<>();
                for (Map.Entry<Item, Integer> entry : comboItems.entrySet()) {
                    itemQuantities.put(entry.getKey().getItemID(), entry.getValue());
                }
                ComboCartDAO.addComboToCart(
                        base.getCartID(),
                        combo,
                        itemQuantities,
                        new java.util.HashMap<>(),
                        new java.util.HashMap<>(),
                        combo.getPrice()
                );
            } else {
                CartDAO.addItemToCart(base.getCartID(), product);
            }
            showAddedToast(product.getName());
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private Image loadSafeImage(String resourcePath) {
        try {
            if (resourcePath == null) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            InputStream is = getClass().getResourceAsStream("/" + resourcePath);
            if (is == null) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            Image img = new Image(is);
            if (img.isError()) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            return img;
        } catch (Exception e) {
            return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
        }
    }

    private String formatPrice(float price) {
        return String.format(SV, "%.2f kr", price);
    }

    private void switchToMenu(boolean openCartDirectly) {
        try {
            Menu menuScreen = new Menu(base);
            Scene menuScene = new Scene(menuScreen.getScreen(), 1920, 1080);

            try {
                var menuCss = getClass().getResource("/CSS_Styling/Customer/Menu/style.css");
                if (menuCss != null) menuScene.getStylesheets().add(menuCss.toExternalForm());
            } catch (Exception ex) { ex.printStackTrace(); }

            try {
                var cartCss = getClass().getResource("/CSS_Styling/Customer/CartView/style.css");
                if (cartCss != null) menuScene.getStylesheets().add(cartCss.toExternalForm());
            } catch (Exception ex) { ex.printStackTrace(); }

            stage.setScene(menuScene);
            stage.setMaximized(true);
            stage.setFullScreen(true);

            Platform.runLater(() -> {
                try {
                    menuScreen.refreshRightSideCartFromDb();
                    if (menuScreen.getCartOverlay() != null) menuScreen.getCartOverlay().refreshComboSection();
                } catch (Exception ex) { ex.printStackTrace(); }
            });

            if (openCartDirectly) {
                Platform.runLater(() -> {
                    try {
                        var overlay = menuScreen.getCartOverlay();
                        if (overlay != null) {
                            overlay.refreshComboSection();
                            overlay.showOverlayAgain();
                        }
                    } catch (Exception ex) { ex.printStackTrace(); }
                });
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}