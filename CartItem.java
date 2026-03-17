package org.example.ui.customer;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.Locale;

import org.example.backend.database.CartDAO;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class CartItem {

    private static final Locale SV = new Locale("sv", "SE");

    private final int itemID;
    private final String productName;
    private final String imagePath;

    private final CartOverlay overlay;

    private double basePrice;
    private double unitPrice;
    private int quantity;

    private boolean customizable;
    private MealCustomizerPage.Preset preset;
    private String customizationSummary;

    private final HBox itemRow;

    private final Label qtyLabel;
    private final Label totalLabel;
    private final Label unitPriceLabel;
    private final Label detailsLabel;

    private final Button editBtn;

    public CartItem(
            int itemID,
            String productName,
            double basePrice,
            double unitPrice,
            String imagePath,
            CartOverlay overlay,
            boolean customizable,
            MealCustomizerPage.Preset preset,
            String summary
    ) {
        this.itemID = itemID;
        this.productName = productName;
        this.basePrice = basePrice;
        this.unitPrice = unitPrice;
        this.imagePath = imagePath;
        this.overlay = overlay;

        this.customizable = customizable;
        this.preset = preset;
        this.customizationSummary = (summary == null ? "" : summary);

        this.quantity = 1;

        itemRow = new HBox(14);
        itemRow.setAlignment(Pos.CENTER_LEFT);
        itemRow.setStyle("-fx-background-color: #f7f7f7; -fx-background-radius: 10; -fx-padding: 10;");

        Image safeImg = loadSafeImage(imagePath);
        ImageView img = safeImg != null ? new ImageView(safeImg) : new ImageView();
        img.setFitWidth(50);
        img.setFitHeight(50);
        img.setPreserveRatio(true);

        Label nameLabel = new Label(productName);
        nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        unitPriceLabel = new Label(money(unitPrice));
        unitPriceLabel.setStyle("-fx-text-fill: #444; -fx-font-size: 13px;");

        detailsLabel = new Label();
        detailsLabel.setStyle("-fx-text-fill: #222; -fx-font-size: 12px; -fx-font-weight: 700;");
        updateDetailsLabel();

        VBox nameBox = new VBox(3, nameLabel, unitPriceLabel, detailsLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minusBtn = new Button("-");
        Button plusBtn = new Button("+");
        minusBtn.setPrefSize(38, 38);
        plusBtn.setPrefSize(38, 38);

        qtyLabel = new Label(String.valueOf(quantity));
        qtyLabel.setMinWidth(30);
        qtyLabel.setAlignment(Pos.CENTER);
        qtyLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        totalLabel = new Label();
        totalLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        editBtn = new Button("Ändra");
        editBtn.setStyle("-fx-background-color: #1976d2; -fx-text-fill: white; -fx-background-radius: 8;");
        editBtn.setOnAction(e -> {
            if (this.customizable) overlay.requestEdit(this);
        });

        Button removeBtn = new Button("Ta bort");
        removeBtn.setStyle("-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 8;");

        minusBtn.setOnAction(e -> {
            if (quantity > 1) {
                quantity--;
                qtyLabel.setText(String.valueOf(quantity));
                updateTotal();
                syncDb();
            } else {
                overlay.removeItemFromCart(productName);
                removeFromDb();
            }
        });

        plusBtn.setOnAction(e -> {
            quantity++;
            qtyLabel.setText(String.valueOf(quantity));
            updateTotal();
            syncDb();
        });

        removeBtn.setOnAction(e -> {
            overlay.removeItemFromCart(productName);
            removeFromDb();
        });

        itemRow.getChildren().addAll(img, nameBox, spacer, minusBtn, qtyLabel, plusBtn, totalLabel, editBtn, removeBtn);

        updateEditButtonState();
        updateTotal();
    }

    private Image loadSafeImage(String resourcePath) {
        try {
            if (resourcePath == null || resourcePath.isBlank() || resourcePath.equals("NO_IMAGE")) {
                InputStream fallback = getClass().getResourceAsStream("/Menu/items/placeholder.png");
                if (fallback == null) return null;
                return new Image(fallback);
            }
            InputStream is = getClass().getResourceAsStream("/" + resourcePath);
            if (is == null) {
                InputStream fallback = getClass().getResourceAsStream("/Menu/items/placeholder.png");
                if (fallback == null) return null;
                return new Image(fallback);
            }
            Image img = new Image(is);
            if (img.isError()) {
                InputStream fallback = getClass().getResourceAsStream("/Menu/items/placeholder.png");
                if (fallback == null) return null;
                return new Image(fallback);
            }
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    private String money(double v) {
        return String.format(SV, "%.2f kr", v);
    }

    private void updateDetailsLabel() {
        if (customizationSummary == null || customizationSummary.isBlank()) {
            detailsLabel.setText("");
        } else {
            detailsLabel.setText("Val: " + customizationSummary);
        }
    }

    private void updateEditButtonState() {
        editBtn.setVisible(customizable);
        editBtn.setManaged(customizable);
        editBtn.setDisable(!customizable);
    }

    public void updateTotal() {
        double total = getItemTotal();
        totalLabel.setText(money(total));
        unitPriceLabel.setText(money(unitPrice));

        updateDetailsLabel();
        updateEditButtonState();

        overlay.updateTotals();
        overlay.syncOrderList();
        overlay.syncMenuTotalPrice();
    }

    private void syncDb() {
        try {
            CartDAO.setCartItemQuantity(
                    overlay.getBase().getCartID(),
                    itemID,
                    quantity,
                    (float) unitPrice
            );
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void removeFromDb() {
        try {
            CartDAO.removeCartItem(overlay.getBase().getCartID(), itemID);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public void applyCustomization(int qty, double newUnitPrice, String summary, MealCustomizerPage.Preset preset) {
        this.quantity = Math.max(1, qty);
        this.unitPrice = Math.max(0, newUnitPrice);
        this.customizationSummary = (summary == null ? "" : summary);
        this.preset = preset;

        qtyLabel.setText(String.valueOf(this.quantity));
        updateTotal();
        syncDb();
    }

    public void forceQuantity(int qty) {
        this.quantity = Math.max(1, qty);
        qtyLabel.setText(String.valueOf(this.quantity));
        totalLabel.setText(money(getItemTotal()));
    }

    public HBox getItemRow() { return itemRow; }
    public double getItemTotal() { return unitPrice * quantity; }
    public int getItemID() { return itemID; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getBasePrice() { return basePrice; }
    public String getImagePath() { return imagePath; }
    public boolean isCustomizable() { return customizable; }
    public MealCustomizerPage.Preset getPreset() { return preset; }
    public String getCustomizationSummary() { return customizationSummary; }

    public void setCustomizable(boolean customizable) {
        this.customizable = customizable;
        updateEditButtonState();
    }

    public void setQuantity(int qty) {
        this.quantity = Math.max(1, qty);
        qtyLabel.setText(String.valueOf(this.quantity));
        updateTotal();
        syncDb();
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = Math.max(0, unitPrice);
        updateTotal();
        syncDb();
    }
}