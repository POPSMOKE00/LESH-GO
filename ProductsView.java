package org.example.ui.admin.View;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;

import java.util.List;
import java.util.function.Consumer;

import org.example.backend.coreLogic.Item;
import org.example.backend.database.MenuItemDAO;

public class ProductsView extends StackPane {

    private final Runnable onAddProduct;
    private final Consumer<Item> onEditProduct;

    private final FlowPane productsGrid;

    public ProductsView(
            Runnable onAddProduct,
            Consumer<Item> onEditProduct
    ) {
        this.onAddProduct = onAddProduct;
        this.onEditProduct = onEditProduct;

        getStyleClass().add("products-view-root");
        getStylesheets().add(
                getClass().getResource("/CSS_Styling/Admin/AdminViews/Productsview.css").toExternalForm()
        );

        HBox topBar = new HBox();
        topBar.getStyleClass().add("products-topbar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(16));

        Label title = new Label("Produkter");
        title.getStyleClass().add("products-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("Lägg till produkt");
        addBtn.getStyleClass().add("primary-button");
        addBtn.setOnAction(e -> onAddProduct.run());

        topBar.getChildren().addAll(title, spacer, addBtn);

        productsGrid = new FlowPane();
        productsGrid.getStyleClass().add("products-grid");
        productsGrid.setHgap(20);
        productsGrid.setVgap(20);
        productsGrid.setPadding(new Insets(20));
        productsGrid.setAlignment(Pos.TOP_CENTER);

        ScrollPane scroll = new ScrollPane(productsGrid);
        scroll.getStyleClass().add("products-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        BorderPane layout = new BorderPane();
        layout.setTop(topBar);
        layout.setCenter(scroll);

        BorderPane.setMargin(scroll, new Insets(20, 0, 0, 0));

        getChildren().add(layout);

        loadProducts();
    }

    private void loadProducts() {
        productsGrid.getChildren().clear();

        try {
            List<Item> products = MenuItemDAO.loadAll();

            for (Item p: products) {
                productsGrid.getChildren().add(createProductCard(p));
            }

        } catch (Exception e) {
            e.printStackTrace();
            showInfoModal("Kunde inte ladda produkter från databasen.");
        }
    }

    private Node createProductCard(Item item) {
        VBox card = new VBox(10);
        card.getStyleClass().add("product-card");
        card.setAlignment(Pos.CENTER);

        ImageView image = new ImageView();
        image.setFitWidth(120);
        image.setFitHeight(120);
        image.setPreserveRatio(true);

        try {
            Image img = new Image(
                    getClass().getResourceAsStream("/" + item.getImageURL())
            );
            image.setImage(img);
        } catch (Exception ignored) {
            System.out.print("Could not load image: " + item.getImageURL());
        }

        Label name = new Label(item.getName());
        name.getStyleClass().add("product-name");
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);

        Label price = new Label(item.getPrice() + " kr");
        price.getStyleClass().add("product-price");

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER);

        Button edit = new Button("Redigera");
        edit.getStyleClass().add("icon-button");
        edit.setOnAction(e -> onEditProduct.accept(item));

        Button delete = new Button("🗑");
        delete.getStyleClass().add("icon-button");
        delete.setOnAction(e -> showDeleteConfirm(item));

        actions.getChildren().addAll(edit, delete);

        card.getChildren().addAll(image, name, price, actions);
        return card;
    }

    private void showDeleteConfirm(Item product) {
        StackPane overlay = createOverlay();

        VBox modal = createModal(
                "Ta bort produkt?",
                "Vill du ta bort \"" + product.getName() + "\"?\n Om produkten är en del av en combo så kommer combon också add readeras. Detta går inte att ångra."
        );

        Button yes = new Button("Ta bort");
        yes.getStyleClass().add("danger-button");

        Button no = new Button("Avbryt");
        no.getStyleClass().add("secondary-button");

        HBox buttons = new HBox(12, yes, no);
        buttons.setAlignment(Pos.CENTER);

        modal.getChildren().add(buttons);
        overlay.getChildren().add(modal);
        getChildren().add(overlay);

        no.setOnAction(e -> getChildren().remove(overlay));

        yes.setOnAction(e -> {
            try {
                MenuItemDAO.deleteItem(product.getItemID());
                getChildren().remove(overlay);
                loadProducts();
                showInfoModal("Produkten har tagits bort");
            } catch (Exception ex) {
                ex.printStackTrace();
                showInfoModal("Kunde inte ta bort produkten");
            }
        });
    }

    private void showInfoModal(String message) {
        StackPane overlay = createOverlay();
        VBox modal = createModal("Klart", message);

        Button ok = new Button("OK");
        ok.getStyleClass().add("primary-button");
        ok.setOnAction(e -> getChildren().remove(overlay));

        modal.getChildren().add(ok);
        overlay.getChildren().add(modal);
        getChildren().add(overlay);
    }

    private StackPane createOverlay() {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("modal-overlay");

        overlay.prefWidthProperty().bind(widthProperty());
        overlay.prefHeightProperty().bind(heightProperty());

        return overlay;
    }

    private VBox createModal(String titleText, String bodyText) {
        VBox modal = new VBox(16);
        modal.getStyleClass().add("modal");

        Label title = new Label(titleText);
        title.getStyleClass().add("modal-title");

        Label body = new Label(bodyText);
        body.getStyleClass().add("modal-text");
        body.setWrapText(true);
        body.setTextAlignment(TextAlignment.CENTER);

        modal.setAlignment(Pos.CENTER);
        modal.getChildren().addAll(title, body);
        return modal;
    }
}