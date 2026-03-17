package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.example.backend.coreLogic.Combo;
import org.example.backend.coreLogic.Item;

public class ComboDAO {

    private ComboDAO() {}

    public static List<Combo> loadAll() throws SQLException {
        String sql =
                """
                    SELECT comboID, name, comboPrice, imageURL, description
                    FROM combos
                    ORDER BY comboID
                """;

        List<Combo> combos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                combos.add(mapCombo(rs));
            }
        }

        return combos;
    }

    public static Combo loadById(int comboId) throws SQLException {
        String sql =
                """
                    SELECT comboID, name, comboPrice, imageURL, description
                    FROM combos
                    WHERE comboID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, comboId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCombo(rs);
                }
            }
        }

        return null;
    }

    public static int insert(Combo combo) throws SQLException {
        String sql =
                """
                    INSERT INTO combos (name, description, comboPrice, imageURL)
                    VALUES (?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql,
                        Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, combo.getName());
            ps.setString(2, combo.getDesc());
            ps.setBigDecimal(3, new java.math.BigDecimal(String.valueOf(combo.getPrice())));
            ps.setString(4, combo.getImageURL());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException("Inserting combo failed, no generated key returned.");
    }

    public static void update(Combo combo) throws SQLException {
        String sql =
                """
                    UPDATE combos
                    SET name = ?, description = ?, comboPrice = ?, imageURL = ?
                    WHERE comboID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, combo.getName());
            ps.setString(2, combo.getDesc());
            ps.setBigDecimal(3, new java.math.BigDecimal(String.valueOf(combo.getPrice())));
            ps.setString(4, combo.getImageURL());
            ps.setInt(5, combo.getComboID());

            ps.executeUpdate();
        }
    }

    public static void delete(int comboId) throws SQLException {
        // Clean relations first (in case FK doesn't cascade on these tables)
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement ps =
                             conn.prepareStatement(
                                     "DELETE FROM comboItems WHERE comboID = ?")) {
                    ps.setInt(1, comboId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps =
                             conn.prepareStatement(
                                     "DELETE FROM comboCategories WHERE comboID = ?")) {
                    ps.setInt(1, comboId);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps =
                             conn.prepareStatement(
                                     "DELETE FROM combos WHERE comboID = ?")) {
                    ps.setInt(1, comboId);
                    ps.executeUpdate();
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

    // ----------------------------
    // Queries: by category
    // ----------------------------

    public static List<Combo> loadByCategory(int categoryId) throws SQLException {
        String sql =
                """
                    SELECT c.comboID, c.name, c.comboPrice, c.imageURL, c.description
                    FROM combos c
                    JOIN comboCategories cc ON cc.comboID = c.comboID
                    WHERE cc.categoryID = ?
                    ORDER BY c.comboID
                """;

        List<Combo> combos = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, categoryId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    combos.add(mapCombo(rs));
                }
            }
        }

        return combos;
    }

    // ----------------------------
    // Relations: comboItems
    // ----------------------------

    /**
     * Keeps the existing signature (items only), but note it discards quantity.
     */
    public static List<Item> loadComboItems(int comboID) throws SQLException {
        Map<Item, Integer> withQty = loadComboItemsWithQty(comboID);
        return new ArrayList<>(withQty.keySet());
    }

    /**
     * Returns Item -> quantity for a combo.
     */
    public static Map<Item, Integer> loadComboItemsWithQty(int comboID) throws SQLException {
        String sql =
                """
                    SELECT
                        mi.itemID,
                        mi.name,
                        mi.price,
                        mi.imageURL,
                        mi.description,
                        ci.quantity
                    FROM comboItems ci
                    JOIN menuItems mi ON mi.itemID = ci.itemID
                    WHERE ci.comboID = ?
                    ORDER BY mi.itemID
                """;

        // LinkedHashMap preserves order from query
        Map<Item, Integer> items = new LinkedHashMap<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, comboID);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Item item = mapItem(rs);
                    int qty = rs.getInt("quantity");
                    items.put(item, qty);
                }
            }
        }

        return items;
    }

    /**
     * Replace all comboItems rows for a combo (delete then insert).
     * itemIdToQty: key=itemID, value=quantity
     */
    public static void updateComboItems(int comboID, Map<Integer, Integer> itemIdToQty)
            throws SQLException {
        String deleteSql = "DELETE FROM comboItems WHERE comboID = ?";
        String insertSql = "INSERT INTO comboItems (comboID, itemID, quantity) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                    del.setInt(1, comboID);
                    del.executeUpdate();
                }

                if (itemIdToQty != null && !itemIdToQty.isEmpty()) {
                    try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                        for (Map.Entry<Integer, Integer> e : itemIdToQty.entrySet()) {
                            int itemId = e.getKey();
                            int qty = e.getValue() == null ? 1 : e.getValue();

                            ins.setInt(1, comboID);
                            ins.setInt(2, itemId);
                            ins.setInt(3, Math.max(qty, 1));
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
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

    // ----------------------------
    // Relations: comboCategories
    // ----------------------------

    public static List<Integer> loadComboCategoryIds(int comboID) throws SQLException {
        String sql =
                """
                    SELECT categoryID
                    FROM comboCategories
                    WHERE comboID = ?
                    ORDER BY categoryID
                """;

        List<Integer> ids = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, comboID);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("categoryID"));
                }
            }
        }

        return ids;
    }

    /**
     * Replace all comboCategories rows for a combo (delete then insert).
     */
    public static void updateComboCategories(int comboID, List<Integer> categoryIds)
            throws SQLException {
        String deleteSql = "DELETE FROM comboCategories WHERE comboID = ?";
        String insertSql = "INSERT INTO comboCategories (comboID, categoryID) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                    del.setInt(1, comboID);
                    del.executeUpdate();
                }

                if (categoryIds != null && !categoryIds.isEmpty()) {
                    try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                        for (Integer categoryId : categoryIds) {
                            if (categoryId == null) {
                                continue;
                            }
                            ins.setInt(1, comboID);
                            ins.setInt(2, categoryId);
                            ins.addBatch();
                        }
                        ins.executeBatch();
                    }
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

    // ----------------------------
    // Helpers
    // ----------------------------

    private static Combo mapCombo(ResultSet rs) throws SQLException {
        return new Combo(
                rs.getInt("comboID"),
                rs.getString("name"),
                rs.getFloat("comboPrice"),
                rs.getString("imageURL"),
                rs.getString("description"));
    }

    /**
     * Maps a menu item row. Assumes Item has constructor
     * (id, name, price, boolean) like your current code.
     * If your Item constructor differs, adjust here only.
     */
    private static Item mapItem(ResultSet rs) throws SQLException {
        Item item = new Item(
                rs.getInt("itemID"),
                rs.getString("name"),
                rs.getFloat("price"),
                true);

        // Keep your existing conventions
        item.setImageURL(rs.getString("imageURL"));
        item.changeDescription(rs.getString("description"));

        return item;
    }

    public static class TypedComboLine {
        private final String typeName;
        private final Item item;
        private final int qty;

        public TypedComboLine(String typeName, Item item, int qty) {
            this.typeName = typeName;
            this.item = item;
            this.qty = qty;
        }

        public String getTypeName() { return typeName; }
        public Item getItem() { return item; }
        public int getQty() { return qty; }
    }

    public static List<TypedComboLine> loadComboItemsWithType(int comboID) throws SQLException {
        String sql = """
            SELECT
                t.name AS typeName,
                mi.itemID,
                mi.name,
                mi.price,
                mi.imageURL,
                mi.description,
                ci.quantity
            FROM comboItems ci
            JOIN menuItems mi ON mi.itemID = ci.itemID
            LEFT JOIN menuItemTypes mit ON mit.itemID = mi.itemID
            LEFT JOIN types t ON t.typeID = mit.typeID
            WHERE ci.comboID = ?
            ORDER BY t.typeID, mi.name
        """;

        List<TypedComboLine> out = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, comboID);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String typeName = rs.getString("typeName");
                    if (typeName == null || typeName.isBlank()) typeName = "Övrigt";

                    Item item = mapItem(rs);
                    int qty = rs.getInt("quantity");

                    out.add(new TypedComboLine(typeName, item, qty));
                }
            }
        }
        return out;
    }
}
