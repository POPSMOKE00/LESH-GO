package org.example.ui.admin.View;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;

import org.example.backend.coreLogic.Category;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Ingredient;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.CategoryDAO;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.IngredientDAO;
import org.example.backend.database.MenuItemDAO;
import org.example.ui.admin.Edit.IngredientsEditView;
import org.example.ui.admin.Edit.ProductsEditView;
import org.example.ui.admin.Edit.WelcomeEditView;
import org.example.ui.customer.StartPage;


public class DashboardView extends BorderPane {

    private VBox dashboardContainer;
    private StackPane mainContent;

    public DashboardView() {
        /*
        setLeft(createSidebar());
        setCenter(createDashboard());
        getStyleClass().add("root");
         */

        VBox sidebar = createSidebar();
        setLeft(sidebar);

        mainContent = new StackPane();
        dashboardContainer = createDashboard();
        mainContent.getChildren().add(dashboardContainer);
        setCenter(mainContent);
    }

    public Pane getScreen() {
        return this;
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.setPadding(new Insets(20));
        sidebar.setMinWidth(230);
        sidebar.setPrefWidth(230);
        sidebar.getStyleClass().add("sidebar");

        Label titleSmall = new Label("RESTAURANT");
        titleSmall.getStyleClass().add("sidebar-small");

        Label title = new Label("Admin Panel");
        title.getStyleClass().add("sidebar-title");

        Button dashboard = new Button("Dashboard");
        dashboard.getStyleClass().add("sidebar-button-active");
        dashboard.setOnAction(e -> mainContent.getChildren().setAll(dashboardContainer));

        Button kategorier = new Button("Kategorier");
        kategorier.setOnAction(e -> showCategoriesScreen());
        Button produkter = new Button("Produkter");
        produkter.setOnAction(e -> showProductsScreen());
        Button kombos = new Button("Måltider");
        kombos.setOnAction(e -> showCombosScreen());
        Button ingredienser = new Button("Ingredienser");
        ingredienser.setOnAction(e -> showIngredientsScreen());

        Button inställningar = new Button("Inställningar");
        inställningar.setOnAction(e -> showSettingsScreen());



        Button back = new Button("Back");
        back.getStyleClass().add("sidebar-button");
        back.setOnAction(e -> goBackToStart());

        sidebar.getChildren().addAll(
                titleSmall,
                title,
                dashboard,
                kategorier,
                produkter,
                kombos,
                ingredienser,
                inställningar,
                back
        );

        return sidebar;
    }

    private void goBackToStart() {
        Pane startRoot = StartPage.createStartScreen();
        Scene startScene = new Scene(startRoot, 1920, 1080);

        startScene.getStylesheets().add(
                StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm()
        );

        javafx.stage.Stage stage = StartPage.getStage();
        stage.setScene(startScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }

    private VBox createDashboard() {
        VBox container = new VBox(20);
        container.setPadding(new Insets(30));
        container.getStyleClass().add("dashboard");

        Label title = new Label("Dashboard");
        title.getStyleClass().add("dashboard-title");

        HBox cardsRow = new HBox(20);
        cardsRow.setFillHeight(true);

        VBox col1 = createColumnCard(
                "Kategorier",
                loadCategoryRows().size(),
                loadCategoryRows()
        );

        List<Node> productRows = loadItemRowsByCategory();

        VBox col2 = createColumnCard(
                "Items",
                productRows.size(),
                productRows
        );


        List<Node> comboRows = loadComboRows();

        VBox col3 = createColumnCard(
                "Måltider",
                comboRows.size(),
                comboRows
        );

        List<Node> ingredientRows = loadIngredientRows();

        VBox col4 = createColumnCard(
                "Ingredienser",
                ingredientRows.size(),
                ingredientRows
        );

        for (VBox card : List.of(col1, col2, col3, col4)) {
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setMaxWidth(Double.MAX_VALUE);
        }

        cardsRow.getChildren().addAll(col1, col2, col3, col4);

        VBox.setVgrow(cardsRow, Priority.ALWAYS);

        container.getChildren().addAll(title, cardsRow);
        return container;
    }

    private VBox createColumnCard(String headerTitle, int count, List<Node> rows) {
        VBox card = new VBox(12);
        card.getStyleClass().add("dashboard-card");
        card.setPadding(new Insets(16));
        card.setMaxHeight(Double.MAX_VALUE);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("card-header");

        Label title = new Label(headerTitle);
        title.getStyleClass().add("card-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label(String.valueOf(count));
        badge.getStyleClass().add("card-count");

        header.getChildren().addAll(title, spacer, badge);

        VBox list = new VBox(10);
        list.getStyleClass().add("card-list");
        list.getChildren().addAll(rows);

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("card-scroll");

        VBox.setVgrow(scroll, Priority.ALWAYS);

        card.getChildren().addAll(header, scroll);
        return card;
    }

    private Node row(String name, String sub, String price) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("list-row");

        VBox text = new VBox(2);

        Label title = new Label(name);
        title.getStyleClass().add("row-title");

        text.getChildren().add(title);

        if (sub != null && !sub.isBlank()) {
            Label subtitle = new Label(sub);
            subtitle.getStyleClass().add("row-sub");
            text.getChildren().add(subtitle);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label priceLbl = new Label(price == null ? "" : price);
        priceLbl.getStyleClass().add("row-price");
        priceLbl.setVisible(price != null);
        priceLbl.setManaged(price != null);

        Button edit = new Button("✎");
        edit.getStyleClass().add("edit-button");

        row.getChildren().addAll(text, spacer, priceLbl, edit);
        return row;
    }

    private void showCategoriesScreen() {
        CategoriesView categoriesView = new CategoriesView(() -> mainContent.getChildren().setAll(dashboardContainer));
        mainContent.getChildren().setAll(categoriesView);
    }

    private List<Node> loadCategoryRows() {
        List<Node> rows = new ArrayList<>();

        try {
            List<Category> categories = CategoryDAO.loadAll();

            for (Category category : categories) {
                rows.add(row(category.getName(), null, null)); // row() returns Node ✔
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return rows;
    }

    //JlSett
    private void showSettingsScreen() {
    SettingsView settingsView = new SettingsView(
            () -> mainContent.getChildren().setAll(dashboardContainer),
            () -> {
                WelcomeEditView editView = new WelcomeEditView(() -> showSettingsScreen());
                mainContent.getChildren().setAll(editView);
            }
    );
    mainContent.getChildren().setAll(settingsView);
}


    private List<Node> loadItemRowsByCategory() {
        List<Node> rows = new ArrayList<>();

        try {
            List<Category> categories = CategoryDAO.loadAll();

            for (Category category : categories) {

                // 1️⃣ Category header row
                Label categoryHeader = new Label(category.getName());
                categoryHeader.getStyleClass().add("category-header");
                rows.add(categoryHeader);

                // 2️⃣ Load items for this category
                List<Item> items = MenuItemDAO.loadByCategory(category.getId());

                for (Item item : items) {
                    rows.add(
                            row(
                                    item.getName(),
                                    null, // or category.getName() if you want
                                    item.getPrice() + " kr"
                            )
                    );
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return rows;
    }

    private List<Node> loadComboRows() {
        List<Node> rows = new ArrayList<>();

        try {
            List<Combo> combos =
                    ComboDAO.loadAll();

            for (Combo combo : combos) {
                rows.add(
                        row(
                                combo.getName(),
                                null, // or e.g. "Combo" / category later
                                combo.getPrice() + " kr"
                        )
                );
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return rows;
    }

    private void showIngredientsScreen() {

        IngredientsView ingredientsView = new IngredientsView(
                () -> {
                    IngredientsEditView editView =
                            new IngredientsEditView(null, this::showIngredientsScreen);
                    mainContent.getChildren().setAll(editView);
                },
                ingredient -> {
                    IngredientsEditView editView =
                            new IngredientsEditView(ingredient, this::showIngredientsScreen);
                    mainContent.getChildren().setAll(editView);
                }
        );

        mainContent.getChildren().setAll(ingredientsView);
    }
    private List<Node> loadIngredientRows() {
        List<Node> rows = new ArrayList<>();

        try {
            List<Ingredient> ingredients =
                    IngredientDAO.loadAll();

            for (Ingredient ingredient : ingredients) {
                rows.add(
                        row(
                            ingredient.getName(),
                            null,
                            null
                        )
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return rows;
    }

    private void showCombosScreen() {
        CombosView combosView = new CombosView(() -> mainContent.getChildren().setAll(dashboardContainer));
        mainContent.getChildren().setAll(combosView);
    }

    private void showProductsScreen() {

        ProductsView productsView = new ProductsView(
                () -> {
                    ProductsEditView editView =
                            new ProductsEditView(null, this::showProductsScreen);
                    mainContent.getChildren().setAll(editView);
                },
                (Item product) -> {
                    ProductsEditView editView =
                            new ProductsEditView(product, this::showProductsScreen);
                    mainContent.getChildren().setAll(editView);
                }
        );

        mainContent.getChildren().setAll(productsView);
    }
}