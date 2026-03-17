package org.example.backend.database;

import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class ComboCartDAO {

    // =========================
    // DTO: Combo in cart
    // =========================

    public static class CartComboEntry {

        private final int cartComboID;
        private final int comboID;
        private final String comboName;
        private final int quantity;
        private final double comboPrice;
        private final String imageURL;

        public CartComboEntry(int cartComboID, int comboID, String comboName, int quantity, double comboPrice, String imageURL) {
            this.cartComboID = cartComboID;
            this.comboID = comboID;
            this.comboName = comboName;
            this.quantity = quantity;
            this.comboPrice = comboPrice;
            this.imageURL = imageURL;
        }

        public int getCartComboID() { return cartComboID; }
        public int getComboID() { return comboID; }
        public String getComboName() { return comboName; }
        public int getQuantity() { return quantity; }
        public double getComboPrice() { return comboPrice; }
        public String getImageURL() { return imageURL; }
    }

    // =========================
    // DTO: Item inside combo
    // =========================

    public static class CartComboItemEntry {

        private final int itemID;
        private final String itemName;
        private final int quantity;
        private final double itemPrice;
        private final String customizationSummary;

        public CartComboItemEntry(int itemID, String itemName, int quantity, double itemPrice, String customizationSummary) {
            this.itemID = itemID;
            this.itemName = itemName;
            this.quantity = quantity;
            this.itemPrice = itemPrice;
            this.customizationSummary = customizationSummary;
        }

        public int getItemID() { return itemID; }
        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public double getItemPrice() { return itemPrice; }
        public String getCustomizationSummary() { return customizationSummary; }
    }

    // =====================================================
    // 1) ADD COMBO TO CART
    // =====================================================

    public static int addComboToCart(
            int cartID,
            Combo combo,
            Map<Integer, Integer> itemQuantities,
            Map<Integer, Double> customizedUnitPrices,
            Map<Integer, String> customizationSummaries,
            double comboPrice
    ) throws SQLException {

        String insertComboSQL = """
            INSERT INTO cartCombos (cartID, comboID, quantity, comboPrice)
            VALUES (?, ?, ?, ?)
        """;

        String insertItemSQL = """
            INSERT INTO cartComboItems (cartComboID, itemID, quantity, itemPrice, customizationSummary)
            VALUES (?, ?, ?, ?, ?)
        """;

        String itemPriceSQL = "SELECT price FROM menuItems WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {

            conn.setAutoCommit(false);

            try {

                int cartComboID;

                // ---- insert combo row ----

                try (PreparedStatement stmt =
                             conn.prepareStatement(insertComboSQL, Statement.RETURN_GENERATED_KEYS)) {

                    stmt.setInt(1, cartID);
                    stmt.setInt(2, combo.getComboID());
                    stmt.setInt(3, 1);
                    stmt.setBigDecimal(4, BigDecimal.valueOf(comboPrice));

                    stmt.executeUpdate();

                    try (ResultSet rs = stmt.getGeneratedKeys()) {
                        if (!rs.next()) {
                            throw new SQLException("Failed to create cartCombo.");
                        }
                        cartComboID = rs.getInt(1);
                    }
                }

                // ---- insert combo items ----

                try (PreparedStatement priceStmt = conn.prepareStatement(itemPriceSQL);
                     PreparedStatement itemStmt = conn.prepareStatement(insertItemSQL)) {

                    for (Map.Entry<Integer, Integer> e : itemQuantities.entrySet()) {

                        int itemID = e.getKey();
                        int qty = Math.max(1, e.getValue());

                        double itemPrice = 0.0;

                        priceStmt.setInt(1, itemID);

                        try (ResultSet rs = priceStmt.executeQuery()) {
                            if (rs.next()) {
                                itemPrice = rs.getDouble(1);
                            }
                        }

                        if (customizedUnitPrices != null && customizedUnitPrices.containsKey(itemID)) {
                            itemPrice = customizedUnitPrices.get(itemID);
                        }

                        String customizationSummary = null;
                        if (customizationSummaries != null) {
                            customizationSummary = customizationSummaries.get(itemID);
                        }

                        itemStmt.setInt(1, cartComboID);
                        itemStmt.setInt(2, itemID);
                        itemStmt.setInt(3, qty);
                        itemStmt.setBigDecimal(4, BigDecimal.valueOf(itemPrice));
                        itemStmt.setString(5, customizationSummary);

                        itemStmt.addBatch();
                    }

                    itemStmt.executeBatch();
                }

                conn.commit();
                return cartComboID;

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // =====================================================
    // 2) LOAD COMBOS IN CART
    // =====================================================

    public static List<CartComboEntry> loadCartCombos(int cartID) throws SQLException {

        String sql = """
            SELECT
                cc.cartComboID,
                cc.comboID,
                c.name,
                cc.quantity,
                cc.comboPrice,
                c.imageURL
            FROM cartCombos cc
            JOIN combos c ON c.comboID = cc.comboID
            WHERE cc.cartID = ?
            ORDER BY cc.cartComboID
        """;

        List<CartComboEntry> combos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartID);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    combos.add(new CartComboEntry(
                            rs.getInt("cartComboID"),
                            rs.getInt("comboID"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("comboPrice"),
                            rs.getString("imageURL")
                    ));
                }
            }
        }

        return combos;
    }

    // =====================================================
    // 3) LOAD ITEMS INSIDE A COMBO
    // =====================================================

    public static List<CartComboItemEntry> loadCartComboItems(int cartComboID) throws SQLException {

        String sql = """
            SELECT
                cci.itemID,
                mi.name,
                cci.quantity,
                cci.itemPrice,
                cci.customizationSummary
            FROM cartComboItems cci
            JOIN menuItems mi ON mi.itemID = cci.itemID
            WHERE cci.cartComboID = ?
            ORDER BY mi.name
        """;

        List<CartComboItemEntry> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartComboID);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    items.add(new CartComboItemEntry(
                            rs.getInt("itemID"),
                            rs.getString("name"),
                            rs.getInt("quantity"),
                            rs.getDouble("itemPrice"),
                            rs.getString("customizationSummary")
                    ));
                }
            }
        }

        return items;
    }

    // =====================================================
    // 4) REMOVE COMBO FROM CART
    // =====================================================

    public static void removeCartCombo(int cartComboID) throws SQLException {

        String sql = "DELETE FROM cartCombos WHERE cartComboID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartComboID);
            stmt.executeUpdate();
        }
    }

    public static void updateCartComboItems(
        int cartComboID, 
        Map<Integer, Integer> itemQuantities,
        Map<Integer, Double> customizedUnitPrices,
        Map<Integer, String> customizationSummaries,
        double comboPrice
        ) throws SQLException {

        String deleteSQL = "DELETE FROM cartComboItems WHERE cartComboID = ?";
        String insertSQL = """
            INSERT INTO cartComboItems (cartComboID, itemID, quantity, itemPrice, customizationSummary)
            VALUES (?, ?, ?, ?, ?)
        """;
        String itemPriceSQL = "SELECT price FROM menuItems WHERE itemID = ?";

        String updateComboPriceSQL = """
            UPDATE cartCombos
            SET comboPrice = ?
            WHERE cartComboID = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // 1) remove old combo item selections
                try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSQL)) {
                    deleteStmt.setInt(1, cartComboID);
                    deleteStmt.executeUpdate();
                }

                try (PreparedStatement updateComboStmt = conn.prepareStatement(updateComboPriceSQL)) {
                    updateComboStmt.setBigDecimal(1, BigDecimal.valueOf(comboPrice));
                    updateComboStmt.setInt(2, cartComboID);
                    updateComboStmt.executeUpdate();
                }

                // 2) insert the new combo item selections
                try (PreparedStatement priceStmt = conn.prepareStatement(itemPriceSQL);
                    PreparedStatement insertStmt = conn.prepareStatement(insertSQL)) {

                    for (Map.Entry<Integer, Integer> e : itemQuantities.entrySet()) {
                        int itemID = e.getKey();
                        int qty = Math.max(1, e.getValue());

                        double itemPrice = 0.0;

                        priceStmt.setInt(1, itemID);
                        try (ResultSet rs = priceStmt.executeQuery()) {
                            if (rs.next()) {
                                itemPrice = rs.getDouble(1);
                            }
                        }

                        if (customizedUnitPrices != null && customizedUnitPrices.containsKey(itemID)) {
                            itemPrice = customizedUnitPrices.get(itemID);
                        }

                        String customizationSummary = null;
                        if (customizationSummaries != null) {
                            customizationSummary = customizationSummaries.get(itemID);
                        }


                        insertStmt.setInt(1, cartComboID);
                        insertStmt.setInt(2, itemID);
                        insertStmt.setInt(3, qty);
                        insertStmt.setBigDecimal(4, BigDecimal.valueOf(itemPrice));
                        insertStmt.setString(5, customizationSummary);
                        insertStmt.addBatch();
                    }

                    insertStmt.executeBatch();
                }

                conn.commit();

            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
