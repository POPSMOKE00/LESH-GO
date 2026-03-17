package org.example.ui.customer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class MealCustomizerPage {

    private static final Locale SV = Locale.forLanguageTag("sv-SE");

    public static class Preset {
        private final Set<String> removedIngredients;
        private final Set<String> extraIngredients;

        public Preset(Set<String> removedIngredients, Set<String> extraIngredients) {
            this.removedIngredients = (removedIngredients == null)
                    ? new HashSet<>()
                    : new HashSet<>(removedIngredients);
            this.extraIngredients = (extraIngredients == null)
                    ? new HashSet<>()
                    : new HashSet<>(extraIngredients);
        }

        public Set<String> getRemovedIngredients() {
            return new HashSet<>(removedIngredients);
        }

        public Set<String> getExtraIngredients() {
            return new HashSet<>(extraIngredients);
        }

        public static Preset empty() {
            return new Preset(new HashSet<>(), new HashSet<>());
        }
    }

    public record AddOn(String name, int priceKr) {}

    public record Result(int quantity, float unitPrice, String summary, Preset preset) {}

    public interface OnDone { void handle(Result result); }
    public interface OnCancel { void run(); }

    private final String title;
    private final String imagePath;
    private final float basePrice;

    private final List<AddOn> addOns;
    private final List<String> ingredientNames;

    private final OnDone onDone;
    private final OnCancel onCancel;

    private int qty;
    private final Set<String> removedIngredients;
    private final Set<String> extraIngredients;

    private Label priceLabel;
    private Label qtyTopLabel;
    private final boolean comboMode;

    public MealCustomizerPage(
        String title,
        String imagePath,
        float basePrice,
        int initialQty,
        Preset initialPreset,
        List<AddOn> addOns,
        List<String> ingredientNames,
        OnDone onDone,
        OnCancel onCancel
    ) {
        this(title, imagePath, basePrice, initialQty, initialPreset, addOns, ingredientNames, onDone, onCancel, false);
    }

    public MealCustomizerPage(
            String title,
            String imagePath,
            float basePrice,
            int initialQty,
            Preset initialPreset,
            List<AddOn> addOns,
            List<String> ingredientNames,
            OnDone onDone,
            OnCancel onCancel,
            boolean comboMode
    ) {
        this.title = title;
        this.imagePath = imagePath;
        this.basePrice = basePrice;

        this.addOns = (addOns == null) ? List.of() : addOns;
        this.ingredientNames = (ingredientNames == null) ? List.of() : ingredientNames;

        this.onDone = onDone;
        this.onCancel = onCancel;

        this.qty = Math.max(1, initialQty);
        this.comboMode = comboMode;

        Preset preset = (initialPreset == null) ? Preset.empty() : initialPreset;
        this.removedIngredients = new HashSet<>(preset.getRemovedIngredients());
        this.extraIngredients = new HashSet<>(preset.getExtraIngredients());
    }

    public Parent buildOverlay() {
        StackPane overlay = new StackPane();
        overlay.setId("mealCustomizerOverlay");
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.55);");
        overlay.setPadding(new Insets(30));

        BorderPane card = new BorderPane();
        card.setMaxWidth(1200);
        card.setStyle("""
            -fx-background-color: #f7efe6;
            -fx-background-radius: 20;
            -fx-padding: 20;
        """);

        HBox top = new HBox(15);
        top.setAlignment(Pos.CENTER_LEFT);

        Button back = new Button("Tillbaka");
        back.setStyle("-fx-background-color: transparent; -fx-text-fill: #b00020; -fx-font-size: 18px; -fx-font-weight: bold;");
        back.setOnAction(e -> onCancel.run());

        Label titleLbl = new Label(title.toUpperCase());
        titleLbl.setStyle("-fx-font-size: 28px; -fx-font-weight: 800;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        qtyTopLabel = new Label(qty + " st");
        qtyTopLabel.setStyle("-fx-background-color: white; -fx-padding: 10 18; -fx-background-radius: 12; -fx-font-size: 18px; -fx-font-weight: bold;");

        priceLabel = new Label();
        priceLabel.setStyle("-fx-background-color: #195f2b; -fx-text-fill: white; -fx-padding: 10 18; -fx-background-radius: 12; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button done = new Button("Klar");
        done.setStyle("-fx-background-color: #195f2b; -fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold; -fx-padding: 10 18; -fx-background-radius: 12;");
        done.setOnAction(e -> {
            float unit = calcUnitPrice();
            Preset preset = new Preset(removedIngredients, extraIngredients);
            String summary = buildSummary();
            onDone.handle(new Result(qty, unit, summary, preset));
        });

        if (comboMode) {
            top.getChildren().addAll(back, titleLbl, spacer, done);
        } else {
            top.getChildren().addAll(back, titleLbl, spacer, qtyTopLabel, priceLabel, done);
        }
        card.setTop(top);

        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(15, 10, 10, 10));

        ImageView img = new ImageView(loadSafeImage(imagePath));
        img.setFitWidth(160);
        img.setFitHeight(120);
        img.setPreserveRatio(true);

        VBox qtyBox = new VBox(10);
        qtyBox.setAlignment(Pos.CENTER_LEFT);

        Label qtyTitle = new Label("Antal");
        qtyTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        HBox qtyControls = new HBox(10);
        qtyControls.setAlignment(Pos.CENTER_LEFT);

        Button minusQty = new Button("-");
        minusQty.setPrefSize(44, 44);

        Button plusQty = new Button("+");
        plusQty.setPrefSize(44, 44);

        Label qtyBig = new Label(String.valueOf(qty));
        qtyBig.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-min-width: 40px;");
        qtyBig.setAlignment(Pos.CENTER);

        minusQty.setOnAction(e -> {
            if (qty > 1) {
                qty--;
                qtyBig.setText(String.valueOf(qty));
                qtyTopLabel.setText(qty + " st");
                updatePriceLabel();
            }
        });

        plusQty.setOnAction(e -> {
            qty++;
            qtyBig.setText(String.valueOf(qty));
            qtyTopLabel.setText(qty + " st");
            updatePriceLabel();
        });

        qtyControls.getChildren().addAll(minusQty, qtyBig, plusQty);
        qtyBox.getChildren().addAll(qtyTitle, qtyControls);

        header.getChildren().clear();
        if (comboMode) {
            header.getChildren().add(img);
        } else {
            header.getChildren().addAll(img, qtyBox);
        }

        VBox center = new VBox(10, header, makeIngredientColumn());
        VBox.setVgrow(center, Priority.ALWAYS);
        card.setCenter(center);

        overlay.getChildren().add(card);

        updatePriceLabel();
        return overlay;
    }

    private VBox makeIngredientColumn() {
        VBox col = new VBox(10);
        col.setPrefWidth(900);
        col.setStyle("-fx-background-color: #fbf7f2; -fx-background-radius: 18; -fx-padding: 18;");

        Label h = new Label("Anpassa ingredienser");
        h.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        VBox list = new VBox(12);

        for (String ing : ingredientNames) {
            int priceKr = getPriceForIngredient(ing);

            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-padding: 12;");

            Label nameLabel = new Label(ing);
            nameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

            Label priceLabelLocal = new Label(priceKr > 0 ? "+" + priceKr + ":- extra" : "");
            priceLabelLocal.setStyle("-fx-text-fill: #444;");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button removeBtn = new Button(removedIngredients.contains(ing) ? "Behåll" : "Ta bort");
            removeBtn.setPrefWidth(110);
            removeBtn.setStyle(removedIngredients.contains(ing)
                    ? "-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;"
                    : "-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");

            Button extraBtn = new Button(extraIngredients.contains(ing) ? "Ingen extra" : "Extra");
            extraBtn.setPrefWidth(110);
            extraBtn.setDisable(priceKr <= 0);
            extraBtn.setStyle(extraIngredients.contains(ing)
                    ? "-fx-background-color: #757575; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;"
                    : "-fx-background-color: #ff9800; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");

            removeBtn.setOnAction(e -> {
                if (removedIngredients.contains(ing)) {
                    removedIngredients.remove(ing);
                    removeBtn.setText("Ta bort");
                    removeBtn.setStyle("-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");
                } else {
                    removedIngredients.add(ing);
                    extraIngredients.remove(ing);

                    removeBtn.setText("Behåll");
                    removeBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");

                    extraBtn.setText("Extra");
                    extraBtn.setStyle("-fx-background-color: #ff9800; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");
                }
                updatePriceLabel();
            });

            extraBtn.setOnAction(e -> {
                if (extraIngredients.contains(ing)) {
                    extraIngredients.remove(ing);
                    extraBtn.setText("Extra");
                    extraBtn.setStyle("-fx-background-color: #ff9800; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");
                } else {
                    extraIngredients.add(ing);
                    removedIngredients.remove(ing);

                    extraBtn.setText("Ingen extra");
                    extraBtn.setStyle("-fx-background-color: #757575; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");

                    removeBtn.setText("Ta bort");
                    removeBtn.setStyle("-fx-background-color: #d32f2f; -fx-text-fill: white; -fx-background-radius: 8; -fx-font-size: 13px; -fx-font-weight: bold;");
                }
                updatePriceLabel();
            });

            row.getChildren().addAll(nameLabel, priceLabelLocal, spacer, removeBtn, extraBtn);
            list.getChildren().add(row);
        }

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        scroll.setPrefViewportHeight(520);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        col.getChildren().addAll(h, scroll);
        return col;
    }

    private int getPriceForIngredient(String ingredientName) {
        for (AddOn addOn : addOns) {
            if (addOn.name().equalsIgnoreCase(ingredientName)) {
                return addOn.priceKr();
            }
        }
        return 0;
    }

    private Image loadSafeImage(String resourcePath) {
        try {
            if (resourcePath == null) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            var is = getClass().getResourceAsStream("/" + resourcePath);
            if (is == null) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            Image img = new Image(is);
            if (img.isError()) return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            return img;
        } catch (Exception e) {
            return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
        }
    }

    private float calcUnitPrice() {
        int extrasSum = 0;
        for (String ing : extraIngredients) {
            extrasSum += getPriceForIngredient(ing);
        }
        return basePrice + extrasSum;
    }

    private void updatePriceLabel() {
        if (comboMode) {
            return;
        }

        float unit = calcUnitPrice();
        float total = unit * qty;
        priceLabel.setText(String.format(SV, "%.2f kr", total));
    }

    private String buildSummary() {
        List<String> parts = new ArrayList<>();

        if (!removedIngredients.isEmpty()) {
            parts.add("Utan: " + removedIngredients.stream().sorted().collect(Collectors.joining(", ")));
        }

        if (!extraIngredients.isEmpty()) {
            parts.add("Extra: " + extraIngredients.stream().sorted().collect(Collectors.joining(", ")));
        }

        return String.join(" | ", parts);
    }
}