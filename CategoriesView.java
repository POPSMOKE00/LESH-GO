package org.example.ui.admin.View;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.TextAlignment;

import org.example.backend.coreLogic.Category;
import org.example.backend.database.CategoryDAO;
import org.example.ui.admin.Edit.CategoryEditView;

import java.util.List;

public class CategoriesView extends VBox {

    private static final double CARD_WIDTH = 285;
    private static final double CARD_HEIGHT = 285;

    private final Runnable showDashboardCallback;

    public CategoriesView(Runnable showDashboardCallback) {
        this.showDashboardCallback = showDashboardCallback;
        getStylesheets().add(
                getClass().getResource("/CSS_Styling/Admin/AdminViews/CategoriesView.css").toExternalForm()
        );
        getStyleClass().add("categories-root");

        setPadding(new Insets(30));
        setSpacing(20);

        Label pageTitle = new Label("Categories");
        pageTitle.getStyleClass().add("categories-page-title");

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("categories-scroll");

        FlowPane cardsContainer = new FlowPane();
        cardsContainer.setFocusTraversable(false);
        cardsContainer.getStyleClass().add("categories-cards-container");

        cardsContainer.setHgap(20);
        cardsContainer.setVgap(20);
        cardsContainer.setPadding(new Insets(10));
        cardsContainer.setAlignment(Pos.TOP_LEFT);
        cardsContainer.prefWidthProperty().bind(scrollPane.widthProperty().subtract(20));

        cardsContainer.getChildren().add(createNewCategoryCard());

        try {
            List<Category> categories = CategoryDAO.loadAll();

            for (Category cat : categories) {
                cardsContainer.getChildren().add(createCategoryCard(cat));
            }

            scrollPane.setContent(cardsContainer);

            getChildren().addAll(pageTitle, scrollPane);
            VBox.setVgrow(scrollPane, Priority.ALWAYS);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private StackPane createNewCategoryCard() {
        StackPane card = new StackPane();
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.getStyleClass().add("category-card");

        Label plus = new Label("+");
        plus.getStyleClass().add("category-new-plus");

        card.getChildren().add(plus);

        card.setOnMouseClicked(e -> openCategoryEdit(null));

        addCardHoverEffect(card);

        return card;
    }

    private StackPane createCategoryCard(Category data) {
        StackPane card = new StackPane();
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.getStyleClass().add("category-card");

        VBox content = new VBox(5);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(10));
        content.getStyleClass().add("category-card-content");

        Label name = new Label(data.getName());
        name.getStyleClass().add("category-card-name");
        name.setTextAlignment(TextAlignment.CENTER);

        Label subtitle = new Label("Click here to edit");
        subtitle.getStyleClass().add("category-card-subtitle");
        subtitle.setTextAlignment(TextAlignment.CENTER);

        content.getChildren().addAll(name, subtitle);

        if (data.getImageURL() != null) {
            ImageView imageView = new ImageView(new Image(data.getImageURL()));
            imageView.setFitWidth(CARD_WIDTH);
            imageView.setFitHeight(CARD_HEIGHT);
            imageView.getStyleClass().add("category-card-image");
            card.getChildren().add(imageView);
        }

        card.getChildren().add(content);

        card.setOnMouseClicked(e -> openCategoryEdit(data));

        addCardHoverEffect(card);

        return card;
    }

    private void openCategoryEdit(Category category) {
        Pane parent = (Pane) getParent();

        Runnable goBackToCategories = () -> {
            CategoriesView newCategoriesView =
                    new CategoriesView(showDashboardCallback);

            parent.getChildren().setAll(newCategoriesView);
        };

        CategoryEditView editView = new CategoryEditView(
                category,
                goBackToCategories,
                goBackToCategories
        );

        parent.getChildren().setAll(editView);
    }

    private void addCardHoverEffect(StackPane card) {
        card.setOnMouseEntered(e -> card.getStyleClass().add("category-card-hover"));
        card.setOnMouseExited(e -> card.getStyleClass().remove("category-card-hover"));
    }

    public static class CategoryData {
        String name;
        String imageUrl;

        public CategoryData(String name, String imageUrl) {
            this.name = name;
            this.imageUrl = imageUrl;
        }
    }
}