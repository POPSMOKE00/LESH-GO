package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.example.backend.coreLogic.Item;
import org.example.backend.coreLogic.Orderable;

public class CartDAO {

    /**
     * Represents one line in the cart summary.
     * Contains the product name, quantity, and price per item.
     *
     * This is used when showing a summary of the cart to the user.
     */
    public static class CartSummaryLine {

        /**
         * Name of the product.
         */
        private final String name;

        /**
         * How many of this product are in the cart.
         */
        private final int quantity;

        /**
         * Price per single item.
         */
        private final double unitPrice;

        private final String customizationSummary;

        /**
         * Creates a summary line for the cart.
         *
         * @param name the product name
         * @param quantity number of items
         * @param unitPrice price per item
         */
        public CartSummaryLine(String name, int quantity, double unitPrice, String customizationSummary) {
            this.name = name;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.customizationSummary = customizationSummary;
        }

        /**
         * Returns the product name.
         *
         * @return the name
         */
        public String getName() {
            return name;
        }

        /**
         * Returns the quantity of the product.
         *
         * @return the quantity
         */
        public int getQuantity() {
            return quantity;
        }

        /**
         * Returns the price per item.
         *
         * @return the unit price
         */
        public double getUnitPrice() {
            return unitPrice;
        }

        public String getCustomizationSummary() {
            return customizationSummary;
        }
    }

    /**
     * Loads a summary of all items in a cart.
     * Reads product names from the menuItems table and
     * quantity and price from the cartItems table.
     *
     * @param cartID the ID of the cart
     * @return a list of CartSummaryLine objects
     * @throws SQLException if a database error occurs
     */
    public static List<CartSummaryLine> loadCartSummary(int cartID) throws SQLException {

        // SQL query that joins cart items with menu items
        String sql =
                """
                    SELECT m.name, c.quantity, c.itemPrice, c.customizationSummary
                    FROM cartItems c
                    JOIN menuItems m ON c.itemID = m.itemID
                    WHERE c.cartID = ?
                    ORDER BY m.name
                """;

        // List to store summary lines
        List<CartSummaryLine> lines = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Set cart ID in the query
            stmt.setInt(1, cartID);

            // Execute query and read results
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    lines.add(new CartSummaryLine(
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("itemPrice"),
                            rs.getString("customizationSummary")
                    ));
                }
            }
        }

        return lines;
    }

    public static int createCart() throws SQLException {

        // Insert an empty row to generate a new cart ID
        String sql = "INSERT INTO cart () VALUES ()";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.executeUpdate();

            // Read the generated cart ID
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        // If no ID was generated, something went wrong
        throw new SQLException("Failed to create cart.");
    }

    public static void addItemToCart(int cartID, Orderable item) throws SQLException {

        // Insert a new item or increase quantity if it already exists
        String sql =
                """
                    INSERT INTO cartitems (cartID, itemID, quantity, itemPrice)
                    VALUES (?, ?, 1, ?)
                    ON DUPLICATE KEY UPDATE quantity = quantity + 1
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);
            stmt.setInt(2, item.getItemID());

            // Use BigDecimal to avoid floating-point precision issues
            stmt.setBigDecimal(3,
                    new BigDecimal(Float.toString(item.getPrice())));

            stmt.executeUpdate();
        }
    }

    public static void setCartItemQuantity(int cartID,
                                           int itemID,
                                           int quantity) throws SQLException {

        String sql =
                "UPDATE cartitems SET quantity = ? WHERE cartID = ? AND itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, quantity);
            stmt.setInt(2, cartID);
            stmt.setInt(3, itemID);

            stmt.executeUpdate();
        }
    }

    public static void removeCartItem(int cartID, int itemID) throws SQLException {

        String sql = "DELETE FROM cartitems WHERE cartID = ? AND itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);
            stmt.setInt(2, itemID);

            stmt.executeUpdate();
        }
    }

    public static void setCartItemQuantity(int cartID,
                                           int itemID,
                                           int quantity,
                                           float itemPrice) throws SQLException {

        String sql =
                """
                    INSERT INTO cartitems (cartID, itemID, quantity, itemPrice)
                    VALUES (?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        quantity = VALUES(quantity),
                        itemPrice = VALUES(itemPrice)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);
            stmt.setInt(2, itemID);
            stmt.setInt(3, quantity);

            // Convert float to BigDecimal for safe storage
            stmt.setBigDecimal(4,
                    new BigDecimal(Float.toString(itemPrice)));

            stmt.executeUpdate();
        }
    }

    public static List<Orderable> loadCartItems(int cartID) throws SQLException {

        // SQL query that joins cart items with menu items
        String sql =
                """
                    SELECT m.*, c.quantity
                    FROM cartitems c
                    JOIN menuItems m ON c.itemID = m.itemID
                    WHERE c.cartID = ?
                """;

        // List to store loaded items
        List<Orderable> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Set cart ID in the query
            stmt.setInt(1, cartID);

            try (ResultSet rs = stmt.executeQuery()) {

                // Convert each database row into an Item object
                while (rs.next()) {

                    Item item = new Item(
                            rs.getInt("itemID"),
                            rs.getString("name"),
                            rs.getFloat("price"),
                            true
                    );

                    // Set image URL after object creation
                    item.setImageURL(rs.getString("imageURL"));

                    items.add(item);
                }
            }
        }

        return items;
    }

    public static void clearCart(int cartID) throws SQLException {

        // SQL statements for deleting cart items and the cart itself
        String deleteCartItemsSQL = "DELETE FROM cartitems WHERE cartID = ?";
        String deleteCartSQL = "DELETE FROM cart WHERE cartID = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Disable auto-commit to start a transaction
            conn.setAutoCommit(false);

            try (PreparedStatement deleteItemsStmt =
                         conn.prepareStatement(deleteCartItemsSQL);
                 PreparedStatement deleteCartStmt =
                         conn.prepareStatement(deleteCartSQL)) {

                // Delete all items belonging to the cart
                deleteItemsStmt.setInt(1, cartID);
                deleteItemsStmt.executeUpdate();

                // Delete the cart itself
                deleteCartStmt.setInt(1, cartID);
                deleteCartStmt.executeUpdate();

                // Commit transaction if both deletes succeed
                conn.commit();

            } catch (SQLException ex) {
                // Roll back all changes if any delete fails
                conn.rollback();
                throw ex;
            }
        }
    }

    public static void deleteAllCarts() throws SQLException {

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Disable auto-commit to use a transaction
            conn.setAutoCommit(false);

            try (PreparedStatement clearItems =
                         conn.prepareStatement("DELETE FROM cartitems");
                 PreparedStatement clearCarts =
                         conn.prepareStatement("DELETE FROM cart")) {

                // Remove all cart items first
                clearItems.executeUpdate();

                // Remove all carts
                clearCarts.executeUpdate();

                // Commit changes
                conn.commit();

                System.out.println("All carts and cartItems deleted.");
            }
        }
    }

    public static double getCartTotal(int cartID) throws SQLException {

        // SQL query to calculate total cart price
        String sql =
                "SELECT COALESCE(SUM(quantity * itemPrice), 0) AS total " +
                        "FROM cartitems WHERE cartID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }
        }

        return 0.0;
    }

    public static void setItemQuantity(int cartID,
                                       int itemID,
                                       int quantity) throws SQLException {

        String sql =
                "UPDATE cartitems SET quantity = ? WHERE cartID = ? AND itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, quantity);
            stmt.setInt(2, cartID);
            stmt.setInt(3, itemID);

            stmt.executeUpdate();
        }
    }

    public static void setCartItemQuantity(int cartID,
                                           int itemID,
                                           int quantity,
                                           float itemPrice,
                                           String customizationSummary) throws SQLException {

        String sql =
                """
                    INSERT INTO cartitems (cartID, itemID, quantity, itemPrice, customizationSummary)
                    VALUES (?, ?, ?, ?, ?)
                    ON DUPLICATE KEY UPDATE
                        quantity = VALUES(quantity),
                        itemPrice = VALUES(itemPrice),
                        customizationSummary = VALUES(customizationSummary)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);
            stmt.setInt(2, itemID);
            stmt.setInt(3, quantity);
            stmt.setBigDecimal(4, new BigDecimal(Float.toString(itemPrice)));
            stmt.setString(5, customizationSummary);

            stmt.executeUpdate();
        }
    }

    public static void setCartItemCustom(
            int cartID,
            int itemID,
            int quantity,
            float itemPrice,
            String summary
    ) throws SQLException {

        String sql = """
        INSERT INTO cartItems (cartID, itemID, quantity, itemPrice, customizationSummary)
        VALUES (?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
            quantity = VALUES(quantity),
            itemPrice = VALUES(itemPrice),
            customizationSummary = VALUES(customizationSummary)
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);
            stmt.setInt(2, itemID);
            stmt.setInt(3, Math.max(1, quantity));
            stmt.setBigDecimal(4, new java.math.BigDecimal(Float.toString(itemPrice)));

            if (summary == null || summary.isBlank()) {
                stmt.setNull(5, java.sql.Types.VARCHAR);
            } else {
                stmt.setString(5, summary);
            }

            stmt.executeUpdate();
        }
    }
}

