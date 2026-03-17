package org.example.ui.customer;

import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

import org.example.backend.coreLogic.Base;
import org.example.backend.coreLogic.Category;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.DiningOption;
import org.example.backend.coreLogic.Item;
import org.example.backend.database.CartDAO;
import org.example.backend.database.CategoryDAO;
import org.example.backend.database.ComboCartDAO;
import org.example.backend.database.ComboDAO;
import org.example.backend.database.MenuItemDAO;
import org.example.backend.uiBackend.AppSettings;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

public class Menu {

    private static final Locale SV = Locale.forLanguageTag("sv-SE");

    private final Base base;
    private VBox orderList;
    private VBox productGrid;
    private CartOverlay cartOverlay;

    private javafx.animation.Timeline idleTimer;
    private StackPane timeoutOverlay;
    private boolean isTimedOut = false;

    private HBox activeOverlay = null;

    private final DiningOption diningOption;

    public Menu(Base base, DiningOption option) {
        this.base = base;
        this.diningOption = option;
    }

    public Menu(Base base) {
        this(base, DiningOption.TAKEAWAY);
    }

    public Menu() {
        this(new Base(), DiningOption.TAKEAWAY);
    }

    public CartOverlay getCartOverlay() {
        return cartOverlay;
    }

    public Parent getScreen() {
        orderList = new VBox(10);
        orderList.setId("orderList");

        productGrid = new VBox(10);
        productGrid.setPadding(new Insets(10));
        productGrid.setAlignment(Pos.TOP_CENTER);

        StackPane stackRoot = new StackPane();

        Button cartBtn = new Button("Till Kundvagn");
        cartBtn.setId("cartBtn");

        VBox orderBox = createOrderBox(cartBtn);
        BorderPane topBar = createTopBar(stackRoot);
        HBox mainContent = createMainContent(orderBox);

        VBox rootContent = new VBox(
                topBar,
                createCategoryScroll(),
                mainContent
        );
        rootContent.setId("root");

        stackRoot.getChildren().add(rootContent);

        cartOverlay = new CartOverlay(orderList, this, base);
        StackPane overlay = cartOverlay.getCartOverlay(stackRoot);
        overlay.setVisible(false);
        stackRoot.getChildren().add(overlay);

        cartBtn.setOnAction(e -> {
            cartOverlay.refreshComboSection();

            if (isCartEmptyDbSafe()) {
                showEmptyCartPopup(stackRoot);
            } else {
                overlay.setVisible(true);
            }
        });

        stackRoot.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                startIdleTimer(stackRoot, newScene);
            }
        });

        refreshRightSideCartFromDb();
        return stackRoot;
    }

    private BorderPane createTopBar(StackPane stackRoot) {
        BorderPane topBar = new BorderPane();
        topBar.setPadding(new Insets(10));

        Button cancelBtn = new Button("Avbryt Beställning");
        cancelBtn.setId("cancelBtn");
        cancelBtn.setOnAction(e -> showCancelConfirmation(stackRoot));

        Button buyButton = new Button("Till Betalning");
        buyButton.setId("buyButton");
        buyButton.setOnAction(e -> {
            if (isCartEmptyDbSafe()) {
                showEmptyCartPopup(stackRoot);
            } else {
                refreshOrderTotalFromDbSafe();
                switchToPaymentScreen(buyButton);
            }
        });

        ImageView logo = new ImageView(new Image("Menu/kiosk.jpg"));
        logo.setFitHeight(30);
        logo.setPreserveRatio(true);
        logo.setId("logo");

        HBox centerBox = new HBox(logo);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setId("centerBox");

        topBar.setLeft(cancelBtn);
        topBar.setCenter(centerBox);
        topBar.setRight(buyButton);

        return topBar;
    }

    private ScrollPane createCategoryScroll() {
        HBox hbox = new HBox(10);
        hbox.setId("hbox");

        try {
            var categories = CategoryDAO.loadAll();
            for (Category category : categories) {
                InputStream catStream = getClass().getClassLoader().getResourceAsStream(category.getImageURL());
                ImageView catImg = null;

                if (catStream != null) {
                    catImg = new ImageView(new Image(catStream));
                    catImg.setFitWidth(100);
                    catImg.setFitHeight(100);
                    catImg.setPreserveRatio(true);
                } else {
                    System.err.println("Category image not found: " + category.getImageURL());
                }

                Button categoryBtn = new Button(category.getName(), catImg);
                categoryBtn.setContentDisplay(ContentDisplay.TOP);
                categoryBtn.setPrefSize(100, 100);
                categoryBtn.setId("categoryBtn");

                int categoryID = category.getId();
                categoryBtn.setOnAction(e -> populateProducts(productGrid, categoryID));

                hbox.getChildren().add(categoryBtn);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        ScrollPane scrollPane = new ScrollPane(hbox);
        scrollPane.setId("scrollPane");
        scrollPane.setMinHeight(140);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setPannable(true);
        scrollPane.setFitToHeight(true);

        return scrollPane;
    }

    private HBox createMainContent(VBox orderBox) {
        populateProducts(productGrid, 1);

        ScrollPane productScrollPane = new ScrollPane(productGrid);
        productScrollPane.setFitToWidth(true);
        productScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        productScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        productScrollPane.setPannable(true);
        productScrollPane.setPadding(new Insets(10));
        productScrollPane.setId("productScrollPane");
        HBox.setHgrow(productScrollPane, Priority.ALWAYS);

        return new HBox(productScrollPane, orderBox);
    }

    private VBox createOrderBox(Button cartBtn) {
        VBox scrollContent = new VBox(10);

        ScrollPane scrollPane = new ScrollPane(orderList);
        scrollPane.setId("scrollPane2");
        scrollPane.setPrefSize(200, 300);
        scrollPane.setMinWidth(200);
        scrollPane.setMinHeight(200);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setPannable(true);
        scrollPane.setFitToHeight(true);
        scrollContent.getChildren().add(scrollPane);

        Label priceLabel = new Label();
        priceLabel.textProperty().bind(base.getOrder().getUIprice().asString("%.2f kr"));
        StackPane price = new StackPane(priceLabel);
        price.setId("orderPrice");
        price.setPrefSize(10, 50);
        scrollContent.getChildren().add(price);

        scrollContent.getChildren().add(cartBtn);
        scrollContent.setAlignment(Pos.TOP_CENTER);

        return scrollContent;
    }

    private HBox createProductRow() {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER);
        return row;
    }

    public void refreshRightSideCartFromDb() {
        if (orderList == null) return;

        orderList.getChildren().clear();

        try {
            var itemLines = CartDAO.loadCartSummary(base.getCartID());
            for (CartDAO.CartSummaryLine line : itemLines) {
                String text = line.getName()
                        + " " + line.getQuantity() + "x - "
                        + formatPrice((float) (line.getQuantity() * line.getUnitPrice()));

                if (line.getCustomizationSummary() != null && !line.getCustomizationSummary().isBlank()) {
                    text += "\n" + line.getCustomizationSummary();
                }

                Label lbl = new Label(text);
                lbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: black;");
                lbl.setWrapText(true);
                orderList.getChildren().add(lbl);
            }

            var combos = ComboCartDAO.loadCartCombos(base.getCartID());
            for (ComboCartDAO.CartComboEntry combo : combos) {

                String comboHeader = combo.getComboName()
                        + " " + combo.getQuantity() + "x - "
                        + formatPrice((float) (combo.getQuantity() * combo.getComboPrice()));

                Label comboLbl = new Label(comboHeader);
                comboLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: black;");
                comboLbl.setWrapText(true);
                orderList.getChildren().add(comboLbl);

                VBox childBox = new VBox(2);
                childBox.setPadding(new Insets(0, 0, 6, 14));

                var comboItems = ComboCartDAO.loadCartComboItems(combo.getCartComboID());
                for (ComboCartDAO.CartComboItemEntry child : comboItems) {
                    String childText = child.getQuantity() + "x " + child.getItemName();

                    if (child.getCustomizationSummary() != null && !child.getCustomizationSummary().isBlank()) {
                        childText += " (" + child.getCustomizationSummary() + ")";
                    }

                    Label childLbl = new Label(childText);
                    childLbl.setWrapText(true);
                    childLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #555;");
                    childBox.getChildren().add(childLbl);
                }

                orderList.getChildren().add(childBox);
            }

            refreshOrderTotalFromDbSafe();

        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public Base getBase() {
        return base;
    }

    private void populateProducts(VBox productGrid, int categoryID) {
        productGrid.getChildren().clear();

        if (activeOverlay != null) {
            activeOverlay.setVisible(false);
            activeOverlay = null;
        }

        int columns = 3;
        HBox currentRow = null;

        productGrid.setOnMouseClicked(e -> {
            if (activeOverlay != null) {
                activeOverlay.setVisible(false);
                activeOverlay = null;
            }
        });

        try {
            List<Item> items = MenuItemDAO.loadByCategory(categoryID);
            List<Combo> combos = ComboDAO.loadByCategory(categoryID);

            for (int i = 0; i < items.size(); i++) {
                Item item = items.get(i);
                if (i % columns == 0) {
                    currentRow = createProductRow();
                    productGrid.getChildren().add(currentRow);
                }

                Button productBtn = new Button();
                productBtn.setPrefSize(242, 270);
                productBtn.setStyle("-fx-background-color: #ffffff;");

                String productName = item.getName();
                String imagePath = item.getImageURL();
                float baseUnitPrice = item.getPrice();

                HBox actionOverlay = new HBox(15);
                actionOverlay.setAlignment(Pos.CENTER);
                actionOverlay.setStyle("-fx-background-color: white;");
                actionOverlay.setVisible(false);

                Label overlayPrice = new Label(formatPrice(baseUnitPrice));
                overlayPrice.setId("priceLabel");

                Button triggerBtn = new Button("Lägg till");
                triggerBtn.setPrefSize(100, 35);
                triggerBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 5;");

                triggerBtn.setOnAction(ev -> {
                    StackPane root = (StackPane) productGrid.getScene().getRoot();

                    if (shouldOpenMealCustomizer(item, categoryID, imagePath)) {
                        openMealCustomizer(root, item, productName, imagePath, baseUnitPrice);
                    } else {
                        addBasicToCart(item, productName, imagePath, baseUnitPrice);
                    }

                    actionOverlay.setVisible(false);
                    activeOverlay = null;
                    ev.consume();
                });

                actionOverlay.getChildren().addAll(overlayPrice, triggerBtn);

                productBtn.setOnMouseClicked(ev -> {
                    if (activeOverlay != null && activeOverlay != actionOverlay) {
                        activeOverlay.setVisible(false);
                    }
                    actionOverlay.setVisible(true);
                    activeOverlay = actionOverlay;
                    ev.consume();
                });

                ImageView img = new ImageView(loadSafeImage(imagePath));
                img.setFitWidth(180);
                img.setFitHeight(180);
                img.setPreserveRatio(false);

                Label nameLabel = new Label(productName);
                nameLabel.setWrapText(true);
                nameLabel.setMaxWidth(200);
                nameLabel.setAlignment(Pos.CENTER);
                nameLabel.setTextAlignment(TextAlignment.CENTER);

                Label priceLabel = new Label(formatPrice(baseUnitPrice));
                priceLabel.setId("priceLabel");

                BorderPane productCard = new BorderPane();
                VBox topBox = new VBox(5, img, nameLabel);
                topBox.setAlignment(Pos.TOP_CENTER);
                productCard.setTop(topBox);

                StackPane bottomStack = new StackPane(priceLabel, actionOverlay);
                bottomStack.setAlignment(Pos.CENTER);
                productCard.setBottom(bottomStack);

                productBtn.setGraphic(productCard);
                currentRow.getChildren().add(productBtn);
            }

            for (int i = 0; i < combos.size(); i++) {
                Combo combo = combos.get(i);
                if (i % columns == 0) {
                    currentRow = createProductRow();
                    productGrid.getChildren().add(currentRow);
                }

                Button productBtn = new Button();
                productBtn.setPrefSize(242, 270);
                productBtn.setStyle("-fx-background-color: #ffffff;");

                String productName = combo.getName();
                String imagePath = combo.getImageURL();
                float price = combo.getPrice();

                productBtn.setOnAction(e -> {
                    StackPane stackRoot = (StackPane) productGrid.getScene().getRoot();

                    ComboCustomize view = new ComboCustomize(
                            combo,
                            stackRoot,
                            List.copyOf(stackRoot.getChildren()),
                            this
                    );

                    view.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                    view.setPrefSize(stackRoot.getWidth(), stackRoot.getHeight());
                    StackPane.setAlignment(view, Pos.CENTER);

                    view.setStyle("-fx-background-color: #f6f6f6;");

                    view.prefWidthProperty().bind(stackRoot.widthProperty());
                    view.prefHeightProperty().bind(stackRoot.heightProperty());

                    stackRoot.getChildren().add(view);
                });

                ImageView img = new ImageView(loadSafeImage(imagePath));
                img.setFitWidth(180);
                img.setFitHeight(180);
                img.setPreserveRatio(false);

                Label nameLabel = new Label(productName);
                nameLabel.setWrapText(true);
                nameLabel.setMaxWidth(200);
                nameLabel.setAlignment(Pos.CENTER);
                nameLabel.setTextAlignment(TextAlignment.CENTER);

                Label priceLabel = new Label(formatPrice(price));
                priceLabel.setId("priceLabel");

                BorderPane productCard = new BorderPane();
                VBox topBox = new VBox(5, img, nameLabel);
                topBox.setAlignment(Pos.TOP_CENTER);
                productCard.setTop(topBox);
                productCard.setBottom(priceLabel);
                BorderPane.setAlignment(priceLabel, Pos.CENTER);

                productBtn.setGraphic(productCard);
                currentRow.getChildren().add(productBtn);
            }

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private boolean shouldOpenMealCustomizer(Item item, int categoryID, String imagePath) {
        try {
            return org.example.backend.database.IngredientDAO.hasIngredients(item.getItemID());
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private void openMealCustomizer(StackPane stackRoot, Item item, String productName, String imagePath, float baseUnitPrice) {
        if (cartOverlay == null) return;

        stackRoot.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));

        org.example.backend.database.MealCustomizerDataLoader.Data data;
        try {
            data = org.example.backend.database.MealCustomizerDataLoader.load(1);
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
                productName,
                imagePath,
                baseUnitPrice,
                1,
                (MealCustomizerPage.Preset) null,
                data.addOns(),
                ingredientNames,
                (result) -> {
                    cartOverlay.addOrUpdateCustom(
                            item.getItemID(),
                            productName,
                            baseUnitPrice,
                            result.unitPrice(),
                            imagePath,
                            result.preset(),
                            result.summary(),
                            result.quantity()
                    );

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

                    refreshRightSideCartFromDb();
                    refreshOrderTotalFromDbSafe();
                    Stage currentStage = (Stage) stackRoot.getScene().getWindow();
                    stackRoot.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId()));
                    switchToRecommendPageFromStage(currentStage);
                },
                () -> stackRoot.getChildren().removeIf(n -> "mealCustomizerOverlay".equals(n.getId())),
                false
        );

        Parent overlay = page.buildOverlay();
        stackRoot.getChildren().add(overlay);
    }

    private void addBasicToCart(Item item, String productName, String imagePath, float baseUnitPrice) {
        Stage stage = (Stage) productGrid.getScene().getWindow();
        try {
            CartDAO.addItemToCart(base.getCartID(), item);
            cartOverlay.updateCartItems(item.getItemID(), productName, formatPrice(baseUnitPrice), imagePath);
            refreshRightSideCartFromDb();
            refreshOrderTotalFromDbSafe();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        switchToRecommendPageFromStage(stage);
    }

    private void switchToRecommendPage() {
        Stage stage = null;
        try {
            if (productGrid != null && productGrid.getScene() != null) {
                stage = (Stage) productGrid.getScene().getWindow();
            }
        } catch (Exception ignored) {}
        if (stage == null) stage = StartPage.getStage();
        if (stage == null) return;
        switchToRecommendPageFromStage(stage);
    }

    private void switchToRecommendPageFromStage(Stage stage) {
        if (stage == null) return;
        RecommendPage recommendPage = new RecommendPage(base, stage);
        Scene recommendScene = new Scene(recommendPage.getScreen(), 1920, 1080);
        try {
            recommendScene.getStylesheets().add(
                    getClass().getResource("/CSS_Styling/Customer/RecommendedPage/style.css").toExternalForm()
            );
        } catch (Exception ignored) {}
        stage.setScene(recommendScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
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

    private String formatPrice(float price) {
        return String.format(SV, "%.2f kr", price);
    }

    private boolean isCartEmptyDbSafe() {
        try {
            boolean noItems = CartDAO.loadCartSummary(base.getCartID()).isEmpty();
            boolean noCombos = org.example.backend.database.ComboCartDAO.loadCartCombos(base.getCartID()).isEmpty();
            return noItems && noCombos;
        } catch (SQLException e) {
            e.printStackTrace();
            return base.getOrder().getUIprice().get() <= 0.0001;
        }
    }

    private void refreshOrderTotalFromDbSafe() {
        try {
            double itemTotal = CartDAO.getCartTotal(base.getCartID());

            double comboTotal = 0.0;
            var combos = org.example.backend.database.ComboCartDAO.loadCartCombos(base.getCartID());
            for (var combo : combos) {
                comboTotal += combo.getQuantity() * combo.getComboPrice();
            }

            double subtotal = itemTotal + comboTotal;
            base.getOrder().updatePrice((float) subtotal);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void showCancelConfirmation(Parent parent) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.5);");
        overlay.setPrefSize(800, 600);

        VBox confirmBox = new VBox(20);
        confirmBox.setAlignment(Pos.CENTER);
        confirmBox.setPadding(new Insets(30));
        confirmBox.setStyle("-fx-background-color: #fcf2e8; -fx-background-radius: 15; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.5), 10,0,0,2);");

        Label message = new Label("Är du säker? Beställningen kommer att tas bort.");
        message.setStyle("-fx-font-size: 24px; -fx-text-fill: #222;");

        HBox buttons = new HBox(20);
        buttons.setAlignment(Pos.CENTER);

        Button yesBtn = new Button("Ja, avbryt");
        yesBtn.setId("buyButton");
        Button noBtn = new Button("Nej");
        noBtn.setId("cancelBtn");

        buttons.getChildren().addAll(yesBtn, noBtn);
        confirmBox.getChildren().addAll(message, buttons);
        overlay.getChildren().add(confirmBox);

        ((StackPane) parent).getChildren().add(overlay);

        yesBtn.setOnAction(ev -> {
            base.clearCart();
            Pane startRoot = StartPage.createStartScreen();
            Scene startScene = new Scene(startRoot, 1920, 1080);
            startScene.getStylesheets().add(StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm());
            Stage stage = StartPage.getStage();
            stage.setScene(startScene);
            stage.setMaximized(true);
            stage.setFullScreen(true);
        });

        noBtn.setOnAction(ev -> ((StackPane) parent).getChildren().remove(overlay));
    }

    private void startIdleTimer(StackPane stackRoot, Scene scene) {
        int total = Math.max(1, AppSettings.getTimeoutSeconds());
        int warnAt = Math.max(1, total - 10);

        idleTimer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(warnAt),
                ae -> showTimeoutWarning(stackRoot)
        ));
        idleTimer.setCycleCount(1);
        idleTimer.playFromStart();

        scene.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
            if (!isTimedOut) idleTimer.playFromStart();
        });

        scene.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_MOVED, e -> {
            if (!isTimedOut) idleTimer.playFromStart();
        });

        scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (!isTimedOut) idleTimer.playFromStart();
        });
    }

    private void showTimeoutWarning(StackPane stackRoot) {
        if (stackRoot.getScene() == null || stackRoot.getScene().getWindow() == null) {
            return;
        }

        isTimedOut = true;

        if (timeoutOverlay != null) {
            stackRoot.getChildren().remove(timeoutOverlay);
            timeoutOverlay = null;
        }

        timeoutOverlay = new StackPane();
        timeoutOverlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.7);");

        VBox miniBox = new VBox(20);
        miniBox.setMaxSize(450, 250);
        miniBox.setAlignment(Pos.CENTER);
        miniBox.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15; -fx-border-color: #333; -fx-border-radius: 15;");

        Label msg = new Label("Är du kvar?");
        msg.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: black;");

        Label subMsg = new Label("Beställningen avbryts om 10 sekunder.");
        subMsg.setStyle("-fx-font-size: 16px; -fx-text-fill: #555;");

        Button stayBtn = new Button("Jag är kvar");
        stayBtn.setPrefSize(250, 60);
        stayBtn.setId("buyButton");

        stayBtn.setOnAction(e -> {
            stackRoot.getChildren().remove(timeoutOverlay);
            timeoutOverlay = null;
            isTimedOut = false;

            int total = Math.max(1, AppSettings.getTimeoutSeconds());
            int warnAt = Math.max(1, total - 10);

            idleTimer.stop();
            idleTimer.getKeyFrames().setAll(new javafx.animation.KeyFrame(
                    javafx.util.Duration.seconds(warnAt),
                    ae -> showTimeoutWarning(stackRoot)
            ));
            idleTimer.playFromStart();
        });

        miniBox.getChildren().addAll(msg, subMsg, stayBtn);
        timeoutOverlay.getChildren().add(miniBox);
        stackRoot.getChildren().add(timeoutOverlay);

        Stage capturedStage = (Stage) stackRoot.getScene().getWindow();

        javafx.animation.PauseTransition finalCountdown =
                new javafx.animation.PauseTransition(javafx.util.Duration.seconds(10));

        finalCountdown.setOnFinished(e -> {
            if (!isTimedOut) return;
            Stage stageToUse = capturedStage;
            if (stageToUse == null) stageToUse = StartPage.getStage();
            if (stageToUse == null) return;

            base.clearCart();
            Pane startRoot = StartPage.createStartScreen();
            Scene startScene = new Scene(startRoot, 1920, 1080);
            startScene.getStylesheets().add(StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm());
            stageToUse.setScene(startScene);
            stageToUse.setMaximized(true);
            stageToUse.setFullScreen(true);
        });

        finalCountdown.playFromStart();
    }

    public void showEmptyCartPopup(StackPane stackRoot) {
        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(0, 0, 0, 0.5);");

        VBox miniBox = new VBox(20);
        miniBox.setMaxSize(400, 200);
        miniBox.setAlignment(Pos.CENTER);
        miniBox.setStyle("-fx-background-color: white; -fx-padding: 30; -fx-background-radius: 15; -fx-border-color: #333; -fx-border-radius: 15;");

        Label msg = new Label("Din varukorg är tom");
        msg.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: black;");

        Button okBtn = new Button("OK");
        okBtn.setPrefSize(100, 40);
        okBtn.setStyle("-fx-cursor: hand;");
        okBtn.setOnAction(e -> stackRoot.getChildren().remove(overlay));

        miniBox.getChildren().addAll(msg, okBtn);
        overlay.getChildren().add(miniBox);
        stackRoot.getChildren().add(overlay);
    }

    public void switchToPaymentScreen(Button sourceButton) {
        if (idleTimer != null) idleTimer.stop();

        refreshOrderTotalFromDbSafe();

        Payment payScreen = new Payment(base);
        Scene payScene = new Scene(payScreen.getScreen(), 1920, 1080);
        payScene.getStylesheets().add(
                getClass().getResource("/CSS_Styling/Customer/Payment/style.css").toExternalForm()
        );

        Stage stage = (Stage) sourceButton.getScene().getWindow();
        stage.setScene(payScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }
}