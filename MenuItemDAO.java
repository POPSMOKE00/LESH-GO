package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.example.backend.coreLogic.Item;

/**
 * Data Access Object (DAO) for menu items.
 *
 * This class is responsible for loading, inserting, updating,
 * and deleting menu items in the database.
 */
public class MenuItemDAO {

    /**
     * Loads a single menu item from the database using its ID.
     *
     * @param itemID the ID of the item to load
     * @return the Item if found, otherwise null
     * @throws SQLException if a database error occurs
     */
    public static Item loadById(int itemID) throws SQLException {

        String sql =
                "SELECT itemID, name, price, ImageURL, description FROM menuItems WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // Set which item we want to load
            ps.setInt(1, itemID);

            try (ResultSet rs = ps.executeQuery()) {

                // If a row exists, convert it to an Item object
                if (rs.next()) {
                    Item item = new Item(
                            rs.getInt("itemID"),
                            rs.getString("name"),
                            rs.getFloat("price"),
                            true
                    );

                    item.setImageURL(rs.getString("ImageURL"));
                    item.changeDescription(rs.getString("description"));

                    return item;
                } else {
                    // No item found with this ID
                    return null;
                }
            }
        }
    }

    /**
     * Loads all menu items that belong to a specific category.
     *
     * @param categoryId the category ID to filter by
     * @return a list of items in the given category
     * @throws SQLException if a database error occurs
     */
    public static List<Item> loadByCategory(int categoryId) throws SQLException {

        String sql =
                """
                    SELECT mi.itemID, mi.name, mi.price, mi.ImageURL, mi.description
                    FROM menuItems mi
                    JOIN menuItemCategories mic ON mi.itemID = mic.itemID
                    WHERE mic.categoryID = ?
                """;

        List<Item> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // Set which category to load items from
            ps.setInt(1, categoryId);

            ResultSet rs = ps.executeQuery();

            // Convert each database row into an Item object
            while (rs.next()) {
                Item item = new Item(
                        rs.getInt("itemID"),
                        rs.getString("name"),
                        rs.getFloat("price"),
                        true
                );

                item.setImageURL(rs.getString("ImageURL"));
                item.changeDescription(rs.getString("description"));

                items.add(item);
            }
        }

        return items;
    }

    /**
     * Loads all menu items from the database.
     *
     * @return a list of all items ordered by name
     * @throws SQLException if a database error occurs
     */
    public static List<Item> loadAll() throws SQLException {

        String sql =
                "SELECT itemID, name, price, imageURL, description FROM menuItems ORDER BY name";

        List<Item> items = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Convert every row into an Item object
            while (rs.next()) {
                Item item = new Item(
                        rs.getInt("itemID"),
                        rs.getString("name"),
                        rs.getFloat("price"),
                        true
                );

                item.setImageURL(rs.getString("imageURL"));
                item.changeDescription(rs.getString("description"));

                items.add(item);
            }
        }

        return items;
    }

    /**
     * Deletes a menu item and all its related links
     * (combos and categories) from the database.
     *
     * @param itemID the ID of the item to delete
     * @throws SQLException if a database error occurs
     */
    public static void deleteItem(int itemID) throws SQLException {

        // Remove item from combos
        String deleteComboLinks = "DELETE FROM comboitems WHERE itemID = ?";

        // Remove item from categories
        String deleteCategoryLinks = "DELETE FROM menuitemcategories WHERE itemID = ?";

        // Remove the item itself
        String deleteItem = "DELETE FROM menuitems WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Start transaction
            conn.setAutoCommit(false);

            try (
                    PreparedStatement ps1 = conn.prepareStatement(deleteComboLinks);
                    PreparedStatement ps2 = conn.prepareStatement(deleteCategoryLinks);
                    PreparedStatement ps3 = conn.prepareStatement(deleteItem)
            ) {

                ps1.setInt(1, itemID);
                ps1.executeUpdate();

                ps2.setInt(1, itemID);
                ps2.executeUpdate();

                ps3.setInt(1, itemID);
                ps3.executeUpdate();

                // All deletes successful
                conn.commit();
            }
            catch (SQLException e) {
                // Undo changes if anything fails
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Inserts a new menu item into the database.
     * The generated item ID is written back into the Item object.
     *
     * @param item the item to insert
     * @throws Exception if a database error occurs
     */
    public static void insert(Item item) throws Exception {

        String sql =
                "INSERT INTO menuitems (name, price, description, imageURL) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, item.getName());
            stmt.setFloat(2, item.getPrice());
            stmt.setString(3, item.getDesc());
            stmt.setString(4, item.getImageURL());

            stmt.executeUpdate();

            // Read the generated item ID and store it in the object
            ResultSet keys = stmt.getGeneratedKeys();
            if (keys.next()) {
                item.setItemID(keys.getInt(1));
            }
        }
    }

    /**
     * Updates an existing menu item in the database.
     *
     * @param item the item containing updated values
     * @throws Exception if a database error occurs
     */
    public static void update(Item item) throws Exception {

        String sql =
                "UPDATE menuitems SET name = ?, price = ?, description = ?, imageURL = ? WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, item.getName());
            stmt.setFloat(2, item.getPrice());
            stmt.setString(3, item.getDesc());
            stmt.setString(4, item.getImageURL());
            stmt.setInt(5, item.getItemID());

            stmt.executeUpdate();
        }
    }

    public static Integer getCategoryIdForItem(int itemID) throws Exception {
        String sql = "SELECT categoryID FROM menuitemcategories WHERE itemID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, itemID);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("categoryID");
            }
        }
        return null;
    }

    public static void restoreItemCategory(int itemID, int categoryID) throws Exception {
        String sql =
                """
                    INSERT INTO menuitemcategories (itemID, categoryID)
                    VALUES (?, ?)
                    ON DUPLICATE KEY UPDATE categoryID = categoryID
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, itemID);
            stmt.setInt(2, categoryID);
            stmt.executeUpdate();
        }
    }
}