package org.example.ui.customer;

import java.sql.SQLException;
import java.util.List;

import org.example.backend.coreLogic.Base;
import org.example.backend.coreLogic.DiningOption;
import org.example.backend.coreLogic.Order;
import org.example.backend.coreLogic.ServiceType;
import org.example.backend.database.OrderDAO;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.InputStream;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * OrderConfirmation representerar en bekräftelseskärm som visas efter genomförd betalning.
 * Skärmen visar order-ID (t.ex. 001, 039), en sammanfattning av beställningen (hämtad från DB),
 * samt en knapp för att bekräfta och starta en ny beställning (tom kundvagn) och återgå till menyn.
 */
public class OrderConfirmation {

    private final Base base;
    private final Order order;

    public OrderConfirmation(Base base, Order order) {
        this.base = base;
        this.order = order;
    }

    /**
     * Skapar och returnerar hela OrderConfirmation-skärmens UI.
     *
     * @return Parent som innehåller bekräftelseskärmens layout
     */
    public Parent getScreen() {
        StackPane root = new StackPane();
        root.setId("root");

        BorderPane mainLayout = new BorderPane();

        VBox center = createCenterContent();
        mainLayout.setCenter(center);

        BorderPane.setAlignment(center, Pos.CENTER);

        root.getChildren().add(mainLayout);
        return root;
    }

    /**
     * Skapar mittensektionen som visar orderID, sammanfattning och bekräftelseknapp.
     *
     * @return VBox med centralt innehåll
     */
    private VBox createCenterContent() {
        VBox centerBox = new VBox(25);
        centerBox.setAlignment(Pos.CENTER);
        centerBox.setPadding(new Insets(40));
        centerBox.setFillWidth(true);

        Label title = new Label("Order Confirmation");
        title.setId("titleText");

        Label orderIdLabel = new Label("Order ID: " + formatOrderId(order.getOrderID()));
        orderIdLabel.setId("orderIdText");

        VBox summaryBox = createSummaryBoxFromOrderDB();

        StackPane summaryWrapper = new StackPane(summaryBox);
        summaryWrapper.setAlignment(Pos.CENTER);

        ScrollPane summaryScroll = new ScrollPane(summaryWrapper);
        summaryScroll.setFitToWidth(true);
        summaryScroll.setFitToHeight(false);
        summaryScroll.setStyle("-fx-background-color: transparent;");
        summaryScroll.setPannable(true);
        summaryScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        summaryScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        summaryScroll.setPrefViewportHeight(450);
        summaryScroll.setId("summaryScroll");

        double subtotal = loadOrderTotalFromDB();
        double tax = subtotal * 0.25;
        double totalWithTax = subtotal + tax;

        Label totalLabel = new Label("Total: " + String.format("%.2f kr, inkl moms", totalWithTax));
        totalLabel.setId("totalText");

        Button confirmBtn = createConfirmButton();

        VBox orderTypeInfo = createOrderTypeInfo();

        centerBox.getChildren().addAll(
                title,
                orderIdLabel,
                orderTypeInfo,
                summaryScroll,
                totalLabel,
                confirmBtn
        );
        return centerBox;
    }

    /**
     * Skapar en VBox med rader för varje beställd produkt (namn, antal och radtotal),
     * där sammanfattningen hämtas från databasen via cartID.
     *
     * @return VBox med sammanfattningsrader
     */
    private VBox createSummaryBoxFromOrderDB() {
        VBox summaryBox = new VBox(10);
        summaryBox.setPadding(new Insets(20));
        summaryBox.setMaxWidth(900);
        summaryBox.setAlignment(Pos.CENTER);
        summaryBox.setId("summaryBox");

        try {
            int orderID = order.getOrderID();

            List<OrderDAO.OrderItemLine> itemLines = OrderDAO.loadOrderItems(orderID);
            List<OrderDAO.OrderComboLine> comboLines = OrderDAO.loadOrderCombos(orderID);

            if (itemLines.isEmpty() && comboLines.isEmpty()) {
                Label empty = new Label("Inga produkter hittades för ordern.");
                empty.setId("summaryEmpty");
                summaryBox.getChildren().add(empty);
                return summaryBox;
            }

            for (OrderDAO.OrderItemLine line : itemLines) {
                HBox row = new HBox(20);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMaxWidth(900);
                row.setFillHeight(true);
                row.setId("summaryRow");

                ImageView itemImage = new ImageView(loadSafeImage(line.getImageURL()));
                itemImage.setFitWidth(70);
                itemImage.setFitHeight(70);
                itemImage.setPreserveRatio(true);

                VBox nameBox = new VBox(4);
                nameBox.setAlignment(Pos.CENTER_LEFT);
                nameBox.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(nameBox, Priority.ALWAYS);

                Label nameLabel = new Label(line.getItemName());
                nameLabel.setId("summaryName");
                nameLabel.setMaxWidth(Double.MAX_VALUE);
                nameLabel.setAlignment(Pos.CENTER_LEFT);

                nameBox.getChildren().add(nameLabel);

                if (line.getCustomizationSummary() != null && !line.getCustomizationSummary().isBlank()) {
                    Label customizationLabel = new Label(line.getCustomizationSummary());
                    customizationLabel.setId("summaryComboItem");
                    customizationLabel.setWrapText(true);
                    customizationLabel.setMaxWidth(500);
                    customizationLabel.setAlignment(Pos.CENTER_LEFT);
                    nameBox.getChildren().add(customizationLabel);
                }

                Label qtyLabel = new Label(line.getQuantity() + "x");
                qtyLabel.setId("summaryQty");
                qtyLabel.setMinWidth(80);
                qtyLabel.setAlignment(Pos.CENTER);

                double rowTotal = line.getQuantity() * line.getItemPrice();
                Label rowTotalLabel = new Label(String.format("%.2f kr", rowTotal));
                rowTotalLabel.setId("summaryRowTotal");
                rowTotalLabel.setMinWidth(140);
                rowTotalLabel.setAlignment(Pos.CENTER_RIGHT);

                row.getChildren().addAll(itemImage, nameBox, qtyLabel, rowTotalLabel);
                summaryBox.getChildren().add(row);
            }

            for (OrderDAO.OrderComboLine combo : comboLines) {

                VBox comboBox = new VBox(6);
                comboBox.setAlignment(Pos.CENTER_LEFT);
                comboBox.setMaxWidth(900);
                comboBox.setPadding(new Insets(10));
                comboBox.setId("summaryRow");

                HBox comboRow = new HBox(20);
                comboRow.setAlignment(Pos.CENTER_LEFT);
                comboRow.setMaxWidth(900);

                ImageView comboImage = new ImageView(loadSafeImage(combo.getImageURL()));
                comboImage.setFitWidth(70);
                comboImage.setFitHeight(70);
                comboImage.setPreserveRatio(true);

                VBox comboNameBox = new VBox(4);
                comboNameBox.setAlignment(Pos.CENTER_LEFT);
                comboNameBox.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(comboNameBox, Priority.ALWAYS);

                Label comboNameLabel = new Label(
                    combo.getComboName()
                );
                comboNameLabel.setId("summaryName");
                comboNameLabel.setStyle("-fx-font-weight: bold;");
                comboNameLabel.setMaxWidth(Double.MAX_VALUE);
                comboNameLabel.setAlignment(Pos.CENTER_LEFT);

                comboNameBox.getChildren().add(comboNameLabel);

                Label comboQtyLabel = new Label(combo.getQuantity() + "x");
                comboQtyLabel.setId("summaryQty");
                comboQtyLabel.setMinWidth(80);
                comboQtyLabel.setAlignment(Pos.CENTER);

                double comboRowTotal = combo.getQuantity() * combo.getComboPrice();
                Label comboTotalLabel = new Label(String.format("%.2f kr", comboRowTotal));
                comboTotalLabel.setId("summaryRowTotal");
                comboTotalLabel.setMinWidth(140);
                comboTotalLabel.setAlignment(Pos.CENTER_RIGHT);

                comboRow.getChildren().addAll(comboImage, comboNameBox, comboQtyLabel, comboTotalLabel);
                comboBox.getChildren().add(comboRow);

                List<OrderDAO.OrderComboItemLine> comboItems =
                        OrderDAO.loadOrderComboItems(combo.getOrderComboID());

                for (OrderDAO.OrderComboItemLine comboItem : comboItems) {
                    VBox comboItemWrapper = new VBox(2);
                    comboItemWrapper.setAlignment(Pos.CENTER_LEFT);
                    comboItemWrapper.setPadding(new Insets(0, 0, 0, 90));

                    Label comboItemLabel = new Label(
                            "• " + comboItem.getItemName()
                    );
                    comboItemLabel.setId("summaryComboItem");
                    comboItemLabel.setWrapText(true);
                    comboItemLabel.setMaxWidth(700);
                    comboItemLabel.setAlignment(Pos.CENTER_LEFT);

                    comboItemWrapper.getChildren().add(comboItemLabel);

                    if (comboItem.getCustomizationSummary() != null && !comboItem.getCustomizationSummary().isBlank()) {
                        Label comboItemCustomization = new Label(comboItem.getCustomizationSummary());
                        comboItemCustomization.setId("summaryComboItem");
                        comboItemCustomization.setWrapText(true);
                        comboItemCustomization.setMaxWidth(700);
                        comboItemCustomization.setAlignment(Pos.CENTER_LEFT);
                        comboItemWrapper.getChildren().add(comboItemCustomization);
                    }

                    comboBox.getChildren().add(comboItemWrapper);
                }

                summaryBox.getChildren().add(comboBox);
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            Label error = new Label("Kunde inte läsa order från databasen.");
            error.setId("summaryEmpty");
            summaryBox.getChildren().add(error);
        }

        return summaryBox;
    }

    private Image loadSafeImage(String resourcePath) {
        try {
            if (resourcePath == null || resourcePath.isBlank()) {
                return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            }

            InputStream is = getClass().getResourceAsStream("/" + resourcePath);
            if (is == null) {
                return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            }

            Image img = new Image(is);
            if (img.isError()) {
                return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
            }

            return img;
        } catch (Exception e) {
            return new Image(getClass().getResourceAsStream("/Menu/items/placeholder.png"));
        }
    }

    /**
     * Skapar bekräftelseknappen som startar en ny beställning (ny tom cart)
     * och navigerar tillbaka till Menu.
     *
     * @return konfigurerad Button-instans
     */
    private Button createConfirmButton() {
        Button confirmBtn = new Button("Bekräfta");
        confirmBtn.setId("confirmBtn");

        confirmBtn.setOnAction(e -> {
            base.clearCartAndStartNew();
            switchToMenuScreen(confirmBtn);
        });

        return confirmBtn;
    }

    /**
     * Formaterar orderID till tre siffror (t.ex. 1 -> 001).
     *
     * @param orderId orderns numeriska ID
     * @return sträng med tre siffror
     */
    private String formatOrderId(int orderId) {
        return String.format("%03d", orderId);
    }

    /**
     * Beräknar total från DB-sammanfattningen.
     *
     * @return totalpris
     */
    private double loadOrderTotalFromDB() {
        double total = 0.0;

        try {
            int orderID = order.getOrderID();

            List<OrderDAO.OrderItemLine> itemLines = OrderDAO.loadOrderItems(orderID);
            for (OrderDAO.OrderItemLine line : itemLines) {
                total += line.getQuantity() * line.getItemPrice();
            }

            List<OrderDAO.OrderComboLine> comboLines = OrderDAO.loadOrderCombos(orderID);
            for (OrderDAO.OrderComboLine combo : comboLines) {
                total += combo.getQuantity() * combo.getComboPrice();
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
        }

        return total;
    }

    /**
     * Byter scen till Menu-skärmen.
     *
     * @param confirmBtn knappen som initierade scenbytet
     */
    private void switchToMenuScreen(Button confirmBtn) {
        Pane startRoot = StartPage.createStartScreen();
        Scene startScene = new Scene(startRoot, 1920, 1080);
        startScene.getStylesheets().add(StartPage.class.getResource("/CSS_Styling/Customer/StartPage/style.css").toExternalForm());
        Stage stage = StartPage.getStage();
        stage.setScene(startScene);
        stage.setMaximized(true);
        stage.setFullScreen(true);
    }

    private VBox createOrderTypeInfo() {
        VBox box = new VBox(8);
        box.setAlignment(Pos.CENTER);
        box.setId("orderTypeBox");

        String diningText =
                order.getDiningOption() == DiningOption.DINEIN
                        ? "Äta här"
                        : "Ta med";

        Label diningLabel = new Label("Beställning: " + diningText);
        diningLabel.setId("diningOptionText");

        box.getChildren().add(diningLabel);

        if (order.getDiningOption() == DiningOption.DINEIN) {
            String serviceText =
                    order.getServiceType() == ServiceType.TABLE
                            ? "Serveras vid bord"
                            : "Hämtas vid kassan";

            Label serviceLabel = new Label(serviceText);
            serviceLabel.setId("serviceTypeText");

            box.getChildren().add(serviceLabel);
        }

        return box;
    }

}