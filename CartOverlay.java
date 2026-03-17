package org.example.ui.customer;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.example.backend.coreLogic.Base;
import org.example.backend.coreLogic.Combo;
import org.example.backend.database.CartDAO;
import org.example.backend.database.MealCustomizerDataLoader;
import org.example.backend.database.ComboCartDAO;
import org.example.backend.database.ComboDAO;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import java.io.InputStream;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class CartOverlay {

    private static final Locale SV = Locale.forLanguageTag("sv-SE");

    private final Menu menu;
    private final Base base;
    private final VBox orderList;

    private VBox cartItemsVBox;
    private StackPane overlayPane;
    private Label subtotalLabel;
    private Label taxLabel;
    private Label grandTotalLabel;

    private final Map<String, CartItem> cartItems = new HashMap<>();

    private StackPane rootStack;

    public CartOverlay(VBox orderList, Menu menu, Base base) {
        this.orderList = orderList;
        this.menu = menu;
        this.base = base;
    }

    public Base getBase() {
        return base;
    }

    public StackPane getCartOverlay(StackPane root) {
        this.rootStack = root;

        StackPane overlay = new StackPane();

        this.overlayPane = overlay;
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        overlay.setPrefSize(root.getWidth(), root.getHeight());

        VBox cartContent = new VBox(20);
        cartContent.setAlignment(Pos.TOP_CENTER);
        cartContent.setStyle("-fx-background-color: white; -fx-padding: 20px; -fx-background-radius: 10;");

        BorderPane topBar = new BorderPane();

        Button cancelButton = new Button("✕ Avbryt");
        cancelButton.getStyleClass().add("cart-cancel-button");
        cancelButton.setOnAction(e -> overlay.setVisible(false));

        topBar.setLeft(cancelButton);
        cartContent.getChildren().add(topBar);

        Label cartTitle = new Label("Din kundvagn");
        cartTitle.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        cartContent.getChildren().add(cartTitle);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(300);

        cartItemsVBox = new VBox(10);
        cartItemsVBox.setStyle("-fx-padding: 10;");
        scrollPane.setContent(cartItemsVBox);
        cartContent.getChildren().add(scrollPane);

        renderAllFromDb();

        subtotalLabel = new Label("För total: 0 kr");
        taxLabel = new Label("Moms (25%): 0 kr");
        grandTotalLabel = new Label("Totalt: 0 kr");

        VBox totalsVBox = new VBox(10, subtotalLabel, taxLabel, grandTotalLabel);
        totalsVBox.setStyle("-fx-padding: 10;");
        cartContent.getChildren().add(totalsVBox);

        HBox couponBox = new HBox(10);
        couponBox.setAlignment(Pos.CENTER);
        TextField couponField = new TextField();
        couponField.setPromptText("Enter coupon code");
        Button applyCouponButton = new Button("Apply");
        couponBox.getChildren().addAll(couponField, applyCouponButton);
        cartContent.getChildren().add(couponBox);

        Button payButton = new Button("Betala");
        payButton.setStyle("-fx-background-color: green; -fx-text-fill: white; -fx-font-size: 18px; -fx-padding: 10px 20px;");
        payButton.setPrefWidth(200);

        payButton.setOnAction(e -> {
            if (isOverlayCartEmpty()) {
                menu.showEmptyCartPopup(root);
            } else {
                menu.switchToPaymentScreen(payButton);
            }
        });

        cartContent.getChildren().add(payButton);
        overlay.getChildren().add(cartContent);

        return overlay;
    }

    private boolean isOverlayCartEmpty() {
        try {
            boolean noItems = CartDAO.loadCartSummary(base.getCartID()).isEmpty();
            boolean noCombos = ComboCartDAO.loadCartCombos(base.getCartID()).isEmpty();
            return noItems && noCombos;
        } catch (SQLException e) {
            e.printStackTrace();
            return cartItems.isEmpty();
        }
    }

    public void refreshComboSection() {
        if (cartItemsVBox == null) return;
        renderAllFromDb();
        updateTotals();
    }

    private void renderAllFromDb() {
        if (cartItemsVBox == null) return;
        cartItemsVBox.getChildren().clear();
        cartItems.clear();

        try {
            var itemLines = CartDAO.loadCartSummary(base.getCartID());
            for (CartDAO.CartSummaryLine line : itemLines) {
                CartItem ci = new CartItem(
                        0,
                        line.getName(),
                        line.getUnitPrice(),
                        line.getUnitPrice(),
                        "NO_IMAGE",
                        this,
                        line.getCustomizationSummary() != null && !line.getCustomizationSummary().isBlank(),
                        null,
                        line.getCustomizationSummary()
                );
                ci.forceQuantity(line.getQuantity());
                cartItems.put(line.getName(), ci);
                cartItemsVBox.getChildren().add(ci.getItemRow());
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        renderCombosFromDb();
        updateTotals();
    }

    private Image loadSafeImage(String resourcePath) {
        try {
            if (resourcePath == null || resourcePath.isBlank() || resourcePath.equals("NO_IMAGE")) {
                return null;
            }

            InputStream is = getClass().getResourceAsStream("/" + resourcePath);
            if (is == null) {
                return null;
            }

            Image img = new Image(is);
            if (img.isError()) {
                return null;
            }

            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private void renderCombosFromDb() {
        try {
            var combos = ComboCartDAO.loadCartCombos(base.getCartID());

            for (ComboCartDAO.CartComboEntry combo : combos) {
                VBox wrapper = new VBox(4);
                wrapper.setUserData("combo-card");

                HBox row = new HBox(10);
                row.getStyleClass().add("cart-row");

                Image comboImg = loadSafeImage(combo.getImageURL());
                if (comboImg != null) {
                    ImageView comboImage = new ImageView(comboImg);
                    comboImage.setFitWidth(60);
                    comboImage.setFitHeight(60);
                    comboImage.setPreserveRatio(true);
                    row.getChildren().add(comboImage);
                }

                VBox leftTextBox = new VBox(3);

                Label comboTitle = new Label(combo.getComboName() + " " + combo.getQuantity() + "x");
                comboTitle.getStyleClass().add("cart-item-name");
                comboTitle.setWrapText(true);

                leftTextBox.getChildren().add(comboTitle);

                var comboItems = ComboCartDAO.loadCartComboItems(combo.getCartComboID());
                for (ComboCartDAO.CartComboItemEntry item : comboItems) {
                    String txt = item.getQuantity() + "x " + item.getItemName();

                    if (item.getCustomizationSummary() != null && !item.getCustomizationSummary().isBlank()) {
                        txt += " (" + item.getCustomizationSummary() + ")";
                    }

                    Label child = new Label(txt);
                    child.setStyle("-fx-font-size: 12px; -fx-text-fill: #666;");
                    child.setWrapText(true);
                    leftTextBox.getChildren().add(child);
                }

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                Label priceLabel = new Label(money(combo.getQuantity() * combo.getComboPrice()));
                priceLabel.getStyleClass().add("cart-item-price");

                Button editBtn = new Button("Redigera");
                editBtn.getStyleClass().add("cart-pay-button");
                editBtn.setStyle("""
                    -fx-background-color: #666;
                    -fx-text-fill: white;
                    -fx-font-size: 14px;
                    -fx-background-radius: 6;
                """);
                editBtn.setOnAction(e -> {
                    openComboEditor(combo);
                    e.consume();
                });

                Button removeBtn = new Button("Ta bort");
                removeBtn.getStyleClass().add("cart-remove-button");
                removeBtn.setOnAction(e -> {
                    try {
                        ComboCartDAO.removeCartCombo(combo.getCartComboID());
                        refreshComboSection();
                        menu.refreshRightSideCartFromDb();
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                    }
                    e.consume();
                });

                row.getChildren().addAll(leftTextBox, spacer, priceLabel, editBtn, removeBtn);
                wrapper.getChildren().add(row);

                cartItemsVBox.getChildren().add(wrapper);
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void openComboEditor(ComboCartDAO.CartComboEntry cartCombo) {
        try {
            Combo combo = ComboDAO.loadById(cartCombo.getComboID());
            if (combo == null) return;

            if (overlayPane != null) {
                overlayPane.setVisible(false);
            }

            ComboCustomize view = new ComboCustomize(
                    combo,
                    rootStack,
                    List.copyOf(rootStack.getChildren()),
                    menu,
                    cartCombo.getCartComboID()
            );

            view.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            view.setPrefSize(rootStack.getWidth(), rootStack.getHeight());
            view.setStyle("-fx-background-color: #f6f6f6;");
            StackPane.setAlignment(view, Pos.CENTER);

            view.prefWidthProperty().bind(rootStack.widthProperty());
            view.prefHeightProperty().bind(rootStack.heightProperty());

            rootStack.getChildren().add(view);

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public void hideOverlay() {
        if (overlayPane != null) {
            overlayPane.setVisible(false);
        }
    }

    public void updateCartItems(int itemID, String productName, String productPriceStr, String productImagePath) {
        double p = parsePrice(productPriceStr);
        addOrUpdate(itemID, productName, p, p, productImagePath, false, null, "", 1);
    }

    public void showOverlayAgain() {
        if (overlayPane != null) {
            renderAllFromDb();
            overlayPane.setVisible(true);
        }
    }

    public void addOrUpdateCustom(
            int itemID,
            String productName,
            double basePrice,
            double unitPrice,
            String imagePath,
            MealCustomizerPage.Preset preset,
            String summary,
            int qtyToAdd
    ) {
        addOrUpdate(itemID, productName, basePrice, unitPrice, imagePath, true, preset, summary, qtyToAdd);
    }

    private void addOrUpdate(
            int itemID,
            String productName,
            double basePrice,
            double unitPrice,
            String imagePath,
            boolean customizable,
            MealCustomizerPage.Preset preset,
            String summary,
            int qtyToAdd
    ) {
        CartItem existing = cartItems.get(productName);

        if (existing == null) {
            CartItem ci = new CartItem(
                    itemID,
                    productName,
                    basePrice,
                    unitPrice,
                    imagePath,
                    this,
                    customizable,
                    preset,
                    summary
            );

            cartItems.put(productName, ci);
            cartItemsVBox.getChildren().add(ci.getItemRow());

            if (qtyToAdd != 1 || customizable) {
                ci.applyCustomization(qtyToAdd, unitPrice, summary, preset);
            } else {
                ci.updateTotal();
            }
        } else {
            if (customizable) {
                int newQty = existing.getQuantity() + Math.max(1, qtyToAdd);
                existing.applyCustomization(newQty, unitPrice, summary, preset);
                existing.setCustomizable(true);
            } else {
                existing.setQuantity(existing.getQuantity() + Math.max(1, qtyToAdd));
            }
        }

        if (customizable) {
            CartItem item = cartItems.get(productName);
            if (item != null) {
                try {
                    CartDAO.setCartItemCustom(
                            base.getCartID(),
                            item.getItemID(),
                            item.getQuantity(),
                            (float) item.getUnitPrice(),
                            item.getCustomizationSummary()
                    );
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }

        updateTotals();
        syncMenuTotalPrice();
    }

    public CartItem getCartItem(String productName) {
        return cartItems.get(productName);
    }

    public void removeItemFromCart(String productName) {
        CartItem item = cartItems.get(productName);
        if (item != null) {
            cartItemsVBox.getChildren().remove(item.getItemRow());
            cartItems.remove(productName);
            try {
                CartDAO.removeCartItem(base.getCartID(), item.getItemID());
            } catch (SQLException ex) {
                ex.printStackTrace();
            }
        }
        updateTotals();
        syncMenuTotalPrice();
        menu.refreshRightSideCartFromDb();
    }

    public void updateTotals() {
        if (subtotalLabel == null) return;

        double subtotal = cartItems.values().stream().mapToDouble(CartItem::getItemTotal).sum();

        try {
            var combos = ComboCartDAO.loadCartCombos(base.getCartID());
            for (ComboCartDAO.CartComboEntry combo : combos) {
                subtotal += combo.getQuantity() * combo.getComboPrice();
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        double tax = subtotal * 0.25;
        double grandTotal = subtotal + tax;

        subtotalLabel.setText("För total: " + money(subtotal));
        taxLabel.setText("Moms (25%): " + money(tax));
        grandTotalLabel.setText("Totalt: " + money(grandTotal));
    }

    public void syncMenuTotalPrice() {
        float subtotal = (float) cartItems.values().stream().mapToDouble(CartItem::getItemTotal).sum();
        base.getOrder().updatePrice(subtotal);
    }

    public void syncOrderList() {
        orderList.getChildren().clear();

        for (CartItem item : cartItems.values()) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);

            String text = item.getProductName()
                    + " " + item.getQuantity() + "x - "
                    + money(item.getItemTotal());

            String summary = item.getCustomizationSummary();
            if (summary != null && !summary.isBlank()) {
                text += "\n" + summary;
            }

            Label lbl = new Label(text);
            lbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: black;");
            lbl.setWrapText(true);
            HBox.setHgrow(lbl, Priority.ALWAYS);

            row.getChildren().add(lbl);
            orderList.getChildren().add(row);
        }
    }

    public void requestEdit(CartItem item) {
        if (rootStack == null || item == null) return;

        rootStack.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));

        MealCustomizerDataLoader.Data data;
        try {
            data = MealCustomizerDataLoader.load(1);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return;
        }

        java.util.List<String> ingredientNames = new java.util.ArrayList<>();
        try {
            org.example.backend.database.IngredientDAO.loadByMenuItem(item.getItemID())
                    .forEach(ing -> ingredientNames.add(ing.getName()));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        MealCustomizerPage page = new MealCustomizerPage(
                item.getProductName(),
                item.getImagePath(),
                (float) item.getBasePrice(),
                item.getQuantity(),
                item.getPreset(),
                data.addOns(),
                ingredientNames,
                (result) -> {
                    item.applyCustomization(result.quantity(), result.unitPrice(), result.summary(), result.preset());
                    try {
                        CartDAO.setCartItemCustom(
                                base.getCartID(),
                                item.getItemID(),
                                result.quantity(),
                                result.unitPrice(),
                                result.summary()
                        );
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                    }
                    rootStack.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));
                    updateTotals();
                    syncOrderList();
                    syncMenuTotalPrice();
                },
                () -> rootStack.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId())),
                false
        );

        Parent overlay = page.buildOverlay();
        rootStack.getChildren().add(overlay);
    }

    private String money(double v) {
        return String.format(SV, "%.2f kr", v);
    }

    private double parsePrice(String s) {
        try {
            if (s == null) return 0;
            String raw = s.replaceAll("[^0-9,.-]", "").replace(",", ".");
            if (raw.isBlank()) return 0;
            return Double.parseDouble(raw);
        } catch (Exception e) {
            return 0;
        }
    }
}