package org.example.ui.admin.View;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;

import org.example.backend.coreLogic.Combo;
import org.example.backend.database.ComboDAO;
import org.example.ui.admin.Edit.ComboEditView;

import java.util.List;

public class CombosView extends VBox {

    private static final double CARD_WIDTH = 285;
    private static final double CARD_HEIGHT = 285;

    private final Runnable showDashboardCallback;

    public CombosView(Runnable showDashboardCallback) {
        this.showDashboardCallback = showDashboardCallback;
        this.getStylesheets().add(getClass().getResource("/CSS_Styling/Admin/AdminViews/CombosView.css").toExternalForm());

        getStyleClass().add("combos-root");

        setPadding(new Insets(30));
        setSpacing(20);

        Label pageTitle = new Label("Combos");
        pageTitle.getStyleClass().add("combos-page-title");

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("combos-scroll");

        FlowPane cardsContainer = new FlowPane();
        cardsContainer.setFocusTraversable(false);
        cardsContainer.getStyleClass().add("combos-cards-container");

        cardsContainer.setHgap(20);
        cardsContainer.setVgap(20);
        cardsContainer.setPadding(new Insets(10));
        cardsContainer.setAlignment(Pos.TOP_LEFT);
        cardsContainer.prefWidthProperty().bind(scrollPane.widthProperty().subtract(20));

        cardsContainer.getChildren().add(createNewComboCard());

        try {
            List<Combo> combos = ComboDAO.loadAll();
            for (Combo combo : combos) {
                cardsContainer.getChildren().add(createComboCard(combo));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        scrollPane.setContent(cardsContainer);
        getChildren().addAll(pageTitle, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
    }

    private StackPane createNewComboCard() {
        StackPane card = new StackPane();
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.getStyleClass().add("combo-card");

        Label plus = new Label("+");
        plus.getStyleClass().add("combo-new-plus");

        card.getChildren().add(plus);

        card.setOnMouseClicked(e -> openComboEdit(null));

        addCardHoverEffect(card);
        return card;
    }

    private StackPane createComboCard(Combo data) {
        StackPane card = new StackPane();
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.getStyleClass().add("combo-card");

        VBox content = new VBox(6);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(10));
        content.getStyleClass().add("combo-card-content");

        Label name = new Label(data.getName());
        name.getStyleClass().add("combo-card-name");
        name.setTextAlignment(TextAlignment.CENTER);

        Label price = new Label(String.format("%.0f kr", data.getPrice()));
        price.getStyleClass().add("combo-card-price");
        price.setTextAlignment(TextAlignment.CENTER);

        Label subtitle = new Label("Click here to edit");
        subtitle.getStyleClass().add("combo-card-subtitle");
        subtitle.setTextAlignment(TextAlignment.CENTER);

        content.getChildren().addAll(name, price, subtitle);

        if (data.getImageURL() != null && !data.getImageURL().isBlank()) {
            try {
                ImageView imageView = new ImageView(new Image(data.getImageURL()));
                imageView.setFitWidth(CARD_WIDTH);
                imageView.setFitHeight(CARD_HEIGHT);
                imageView.getStyleClass().add("combo-card-image");
                card.getChildren().add(imageView);
            } catch (Exception ignored) {
                // If image path/url is invalid, just show card without image.
            }
        }

        card.getChildren().add(content);

        card.setOnMouseClicked(e -> openComboEdit(data));

        addCardHoverEffect(card);
        return card;
    }

    private void openComboEdit(Combo combo) {
        Pane parent = (Pane) getParent();

        Runnable goBackToCombos = () -> {
            CombosView newCombosView = new CombosView(showDashboardCallback);
            parent.getChildren().setAll(newCombosView);
        };

        ComboEditView editView = new ComboEditView(
                combo,
                goBackToCombos,
                goBackToCombos
        );

        parent.getChildren().setAll(editView);
    }

    private void addCardHoverEffect(StackPane card) {
        card.setOnMouseEntered(e -> card.getStyleClass().add("combo-card-hover"));
        card.setOnMouseExited(e -> card.getStyleClass().remove("combo-card-hover"));
    }
}
