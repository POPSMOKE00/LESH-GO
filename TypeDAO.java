package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

import org.example.backend.coreLogic.Item;

/**
 * Data Access Object (DAO) for item types.
 *
 * This class handles loading and assigning "types" to menu items.
 * A type can be things like size, category, or classification.
 */
public class TypeDAO {

    /**
     * Private constructor to prevent creating instances.
     * This class is meant to be used only with static methods.
     */
    private TypeDAO() {}

    /**
     * Loads all types from the database as ID → name.
     *
     * @return a map where key = typeID and value = type name
     * @throws SQLException if a database error occurs
     */
    public static Map<Integer, String> loadAllIdToName() throws SQLException {

        String sql =
                """
                    SELECT typeID, name
                    FROM types
                    ORDER BY name
                """;

        // LinkedHashMap keeps the order from the database
        Map<Integer, String> map = new LinkedHashMap<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Store each typeID with its name
            while (rs.next()) {
                map.put(rs.getInt("typeID"), rs.getString("name"));
            }
        }

        return map;
    }

    /**
     * Loads all types from the database as name → ID.
     *
     * @return a map where key = type name and value = typeID
     * @throws SQLException if a database error occurs
     */
    public static Map<String, Integer> loadAllNameToId() throws SQLException {

        String sql =
                """
                    SELECT typeID, name
                    FROM types
                    ORDER BY name
                """;

        Map<String, Integer> map = new LinkedHashMap<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Store each name with its typeID
            while (rs.next()) {
                map.put(rs.getString("name"), rs.getInt("typeID"));
            }
        }

        return map;
    }

    /**
     * Gets the type ID for a given type name.
     *
     * @param typeName the name of the type
     * @return the typeID, or null if not found
     * @throws SQLException if a database error occurs
     */
    public static Integer getTypeIdByName(String typeName) throws SQLException {

        String sql = "SELECT typeID FROM types WHERE name = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, typeName);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("typeID");
                }
            }
        }

        return null;
    }

    /**
     * Gets the type name for a given type ID.
     *
     * @param typeId the type ID
     * @return the type name, or null if not found
     * @throws SQLException if a database error occurs
     */
    public static String getTypeNameById(int typeId) throws SQLException {

        String sql = "SELECT name FROM types WHERE typeID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, typeId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }
        }

        return null;
    }

    /**
     * Gets the type name for a menu item.
     *
     * @param itemId the item ID
     * @return the type name, or null if the item has no type
     * @throws SQLException if a database error occurs
     */
    public static String getTypeNameForItem(int itemId) throws SQLException {

        String sql =
                """
                    SELECT t.name
                    FROM menuItemTypes mit
                    JOIN types t ON t.typeID = mit.typeID
                    WHERE mit.itemID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("name");
                }
            }
        }

        return null;
    }

    /**
     * Gets the type ID for a menu item.
     *
     * @param itemId the item ID
     * @return the typeID, or null if the item has no type
     * @throws SQLException if a database error occurs
     */
    public static Integer getTypeIdForItem(int itemId) throws SQLException {

        String sql =
                """
                    SELECT mit.typeID
                    FROM menuItemTypes mit
                    WHERE mit.itemID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("typeID");
                }
            }
        }

        return null;
    }

    /**
     * Returns a map of itemID → type name for multiple items.
     * Items without a type are not included in the result.
     *
     * @param itemIds collection of item IDs
     * @return map of itemID to type name
     * @throws SQLException if a database error occurs
     */
    public static Map<Integer, String> getTypeNamesForItems(Collection<Integer> itemIds)
            throws SQLException {

        Map<Integer, String> result = new HashMap<>();

        // Nothing to do if the list is empty
        if (itemIds == null || itemIds.isEmpty()) {
            return result;
        }

        // Build SQL IN (?, ?, ?) dynamically
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < itemIds.size(); i++) {
            if (i > 0) in.append(",");
            in.append("?");
        }

        String sql =
                """
                    SELECT mit.itemID, t.name
                    FROM menuItemTypes mit
                    JOIN types t ON t.typeID = mit.typeID
                    WHERE mit.itemID IN (""" + in + ")";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // Fill the IN(...) parameters
            int idx = 1;
            for (Integer id : itemIds) {
                ps.setInt(idx++, id);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getInt("itemID"), rs.getString("name"));
                }
            }
        }

        return result;
    }

    /**
     * Assigns a type to an item.
     * If the item already has a type, it is replaced.
     *
     * @param itemId the item ID
     * @param typeId the type ID
     * @throws SQLException if a database error occurs
     */
    public static void setTypeForItem(int itemId, int typeId) throws SQLException {

        String sql =
                """
                    INSERT INTO menuItemTypes (itemID, typeID)
                    VALUES (?, ?)
                    ON DUPLICATE KEY UPDATE typeID = VALUES(typeID)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            ps.setInt(2, typeId);
            ps.executeUpdate();
        }
    }

    /**
     * Removes the type assignment from an item.
     *
     * @param itemId the item ID
     * @throws SQLException if a database error occurs
     */
    public static void clearTypeForItem(int itemId) throws SQLException {

        String sql = "DELETE FROM menuItemTypes WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            ps.executeUpdate();
        }
    }

    public static List<Item> loadByTypeName(String typeName) throws SQLException {
        boolean isOther =
                typeName == null
                        || typeName.isBlank()
                        || typeName.trim().equalsIgnoreCase("Övrigt")
                        || typeName.trim().equalsIgnoreCase("Ovrigt");

        String sql = isOther
                ? """
                    SELECT mi.itemID, mi.name, mi.price, mi.imageURL, mi.description
                    FROM menuItems mi
                    LEFT JOIN menuItemTypes mit ON mit.itemID = mi.itemID
                    WHERE mit.itemID IS NULL
                    ORDER BY mi.name
                """
                : """
                    SELECT mi.itemID, mi.name, mi.price, mi.imageURL, mi.description
                    FROM menuItems mi
                    JOIN menuItemTypes mit ON mit.itemID = mi.itemID
                    JOIN types t ON t.typeID = mit.typeID
                    WHERE t.name = ?
                    ORDER BY mi.name
                """;

        List<Item> out = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)) {

            if (!isOther) ps.setString(1, typeName);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Item item = new Item(
                            rs.getInt("itemID"),
                            rs.getString("name"),
                            rs.getFloat("price"),
                            true
                    );
                    item.setImageURL(rs.getString("imageURL"));
                    item.changeDescription(rs.getString("description"));
                    out.add(item);
                }
            }
        }

        return out;
    }
}