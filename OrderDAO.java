package org.example.backend.database;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import org.example.backend.coreLogic.Order;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object (DAO) for orders.
 *
 * This class is responsible for saving completed orders
 * and their items into the database.
 */
public class OrderDAO {


    /**
     * Saves an order and all its items to the database.
     *
     * The order itself is saved in the "orders" table,
     * and the items are copied from the cart into "orderItems".
     *
     * @param cartID the cart that contains the items
     * @param order  the order object with price and dining information
     * @throws SQLException if any database error occurs
     */
    public static void saveOrder(int cartID, Order order) throws SQLException {

        // Insert the main order record
        String insertOrderSQL =
                """
                    INSERT INTO orders (totalPrice, diningOption, dineinService)
                    VALUES (?, ?, ?)
                """;

        // Copy all items from the cart into orderItems
        String insertOrderItemsFromCartSQL =
                """
                    INSERT INTO orderItems (orderID, itemID, quantity, itemPrice, customizationSummary)
                    SELECT ?, c.itemID, c.quantity, c.itemPrice, c.customizationSummary
                    FROM cartItems c
                    WHERE c.cartID = ?
                """;

        String loadCartCombosSQL = """
                    SELECT cartComboID, comboID, quantity, comboPrice
                    FROM cartCombos
                    WHERE cartID = ?
                    ORDER BY cartComboID
                """;

        String insertOrderComboSQL = """
                    INSERT INTO orderCombos (orderID, comboID, quantity, comboPrice)
                    VALUES (?, ?, ?, ?)
                """;

        String loadCartComboItemsSQL = """
                    SELECT itemID, quantity, itemPrice, customizationSummary
                    FROM cartComboItems
                    WHERE cartComboID = ?
                    ORDER BY itemID
                """;

        String insertOrderComboItemsSQL = """
                    INSERT INTO orderComboItems (orderComboID, itemID, quantity, itemPrice, customizationSummary)
                    VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Start transaction so everything is saved together
            conn.setAutoCommit(false);

            try (PreparedStatement orderStmt =
                         conn.prepareStatement(insertOrderSQL, Statement.RETURN_GENERATED_KEYS)) {

                // Set total order price
                orderStmt.setBigDecimal(
                        1, BigDecimal.valueOf(order.getPrice())
                );

                // Convert dining option enum to lowercase string for the database
                // Example: TAKEAWAY → "takeaway"
                orderStmt.setString(
                        2, order.getDiningOption().name().toLowerCase()
                );

                // Set dine-in service type if present, otherwise store NULL
                // Example: REGISTER → "register"
                if (order.getServiceType() != null) {
                    orderStmt.setString(
                            3, order.getServiceType().name().toLowerCase()
                    );
                } else {
                    orderStmt.setNull(3, Types.VARCHAR);
                }

                // Insert order into database
                orderStmt.executeUpdate();

                // Read the generated orderID and store it in the Order object
                try (ResultSet rs = orderStmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        order.setOrderID(rs.getInt(1));
                    } else {
                        throw new SQLException("Failed to obtain orderID.");
                    }
                }
            }

            // Insert all cart items into orderItems for this order
            try (PreparedStatement itemStmt =
                         conn.prepareStatement(insertOrderItemsFromCartSQL)) {

                itemStmt.setInt(1, order.getOrderID());
                itemStmt.setInt(2, cartID);
                itemStmt.executeUpdate();
            }

            Map<Integer, Integer> cartComboToOrderCombo = new LinkedHashMap<>();

            try (PreparedStatement loadCartCombosStmt = conn.prepareStatement(loadCartCombosSQL);
                 PreparedStatement insertOrderComboStmt =
                         conn.prepareStatement(insertOrderComboSQL, Statement.RETURN_GENERATED_KEYS)) {

                loadCartCombosStmt.setInt(1, cartID);

                try (ResultSet rs = loadCartCombosStmt.executeQuery()) {
                    while (rs.next()) {
                        int cartComboID = rs.getInt("cartComboID");

                        insertOrderComboStmt.setInt(1, order.getOrderID());
                        insertOrderComboStmt.setInt(2, rs.getInt("comboID"));
                        insertOrderComboStmt.setInt(3, rs.getInt("quantity"));
                        insertOrderComboStmt.setBigDecimal(4, rs.getBigDecimal("comboPrice"));
                        insertOrderComboStmt.executeUpdate();

                        try (ResultSet keys = insertOrderComboStmt.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("Failed to obtain orderComboID.");
                            }
                            cartComboToOrderCombo.put(cartComboID, keys.getInt(1));
                        }
                    }
                }
            }

            try (PreparedStatement loadCartComboItemsStmt = conn.prepareStatement(loadCartComboItemsSQL);
                 PreparedStatement insertOrderComboItemsStmt = conn.prepareStatement(insertOrderComboItemsSQL)) {

                for (Map.Entry<Integer, Integer> e : cartComboToOrderCombo.entrySet()) {
                    int cartComboID = e.getKey();
                    int orderComboID = e.getValue();

                    loadCartComboItemsStmt.setInt(1, cartComboID);

                    try (ResultSet rs = loadCartComboItemsStmt.executeQuery()) {
                        while (rs.next()) {
                            insertOrderComboItemsStmt.setInt(1, orderComboID);
                            insertOrderComboItemsStmt.setInt(2, rs.getInt("itemID"));
                            insertOrderComboItemsStmt.setInt(3, rs.getInt("quantity"));
                            insertOrderComboItemsStmt.setBigDecimal(4, rs.getBigDecimal("itemPrice"));
                            insertOrderComboItemsStmt.setString(5, rs.getString("customizationSummary"));
                            insertOrderComboItemsStmt.addBatch();
                        }
                    }
                }

                insertOrderComboItemsStmt.executeBatch();
            }

            // Commit transaction if everything succeeded
            conn.commit();
        }
    }

    public static class OrderItemLine {
        private final String itemName;
        private final int quantity;
        private final double itemPrice;
        private final String imageURL;
        private final String customizationSummary;

        public OrderItemLine(String itemName, int quantity, double itemPrice, String imageURL, String customizationSummary) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.itemPrice = itemPrice;
            this.imageURL = imageURL;
            this.customizationSummary = customizationSummary;
        }

        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public double getItemPrice() { return itemPrice; }
        public String getImageURL() { return imageURL; }
        public String getCustomizationSummary() { return customizationSummary; }
    }

    public static List<OrderItemLine> loadOrderItems(int orderID) throws SQLException {

        String sql = """
            SELECT mi.name, oi.quantity, oi.itemPrice, mi.imageURL, oi.customizationSummary
            FROM orderItems oi
            JOIN menuItems mi ON mi.itemID = oi.itemID
            WHERE oi.orderID = ?
            ORDER BY mi.name
        """;

        List<OrderItemLine> result = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderID);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(new OrderItemLine(
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("itemPrice"),
                            rs.getString("imageURL"),
                            rs.getString("customizationSummary")
                    ));
                }
            }
        }

        return result;
    }

    public static class OrderComboLine {
        private final String comboName;
        private final int quantity;
        private final double comboPrice;
        private final int orderComboID;
        private final String imageURL;

        public OrderComboLine(String comboName, int quantity, double comboPrice, int orderComboID, String imageURL) {
            this.comboName = comboName;
            this.quantity = quantity;
            this.comboPrice = comboPrice;
            this.orderComboID = orderComboID;
            this.imageURL = imageURL;
        }

        public String getComboName() { return comboName; }
        public int getQuantity() { return quantity; }
        public double getComboPrice() { return comboPrice; }
        public int getOrderComboID() { return orderComboID; }
        public String getImageURL() { return imageURL; }
    }

    public static class OrderComboItemLine {
        private final String itemName;
        private final int quantity;
        private final double itemPrice;
        private final String customizationSummary;

        public OrderComboItemLine(String itemName, int quantity, double itemPrice, String customizationSummary) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.itemPrice = itemPrice;
            this.customizationSummary = customizationSummary;
        }

        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public double getItemPrice() { return itemPrice; }
        public String getCustomizationSummary() { return customizationSummary; }
    }

    public static List<OrderComboLine> loadOrderCombos(int orderID) throws SQLException {

        String sql = """
            SELECT oc.orderComboID, c.name, oc.quantity, oc.comboPrice, c.imageURL
            FROM orderCombos oc
            JOIN combos c ON c.comboID = oc.comboID
            WHERE oc.orderID = ?
            ORDER BY oc.orderComboID
        """;

        List<OrderComboLine> result = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderID);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(new OrderComboLine(
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("comboPrice"),
                            rs.getInt("orderComboID"),
                            rs.getString("imageURL")
                    ));
                }
            }
        }

        return result;
    }

    public static List<OrderComboItemLine> loadOrderComboItems(int orderComboID) throws SQLException {

        String sql = """
            SELECT mi.name, oci.quantity, oci.itemPrice, oci.customizationSummary
            FROM orderComboItems oci
            JOIN menuItems mi ON mi.itemID = oci.itemID
            WHERE oci.orderComboID = ?
            ORDER BY mi.name
        """;

        List<OrderComboItemLine> result = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderComboID);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    result.add(new OrderComboItemLine(
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("itemPrice"),
                            rs.getString("customizationSummary")
                    ));
                }
            }
        }

        return result;
    }
}