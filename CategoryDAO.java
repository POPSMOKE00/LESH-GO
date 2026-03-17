package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.example.backend.coreLogic.Category;

/**
 * Data Access Object (DAO) for category-related database operations.
 * Handles CRUD operations and category-to-item/combo relations.
 */
public class CategoryDAO {

    /**
     * Loads all categories from the database.
     *
     * @return a list of all categories ordered by category ID
     * @throws SQLException if a database error occurs
     */
    public static List<Category> loadAll() throws SQLException {

        String sql =
                "SELECT categoryID, name, imageURL FROM categories ORDER BY categoryID";

        List<Category> categories = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Convert each row into a Category object
            while (rs.next()) {
                categories.add(
                        new Category(
                                rs.getInt("categoryID"),
                                rs.getString("name"),
                                rs.getString("imageURL")
                        )
                );
            }
        }

        return categories;
    }

    /**
     * Updates an existing category's name and image URL.
     *
     * @param category the category to update
     * @throws SQLException if a database error occurs
     */
    public static void update(Category category) throws SQLException {

        String sql =
                "UPDATE categories SET name = ?, imageURL = ? WHERE categoryID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, category.getName());
            ps.setString(2, category.getImageURL());
            ps.setInt(3, category.getId());

            ps.executeUpdate();
        }
    }

    /**
     * Updates which menu items belong to a category.
     * Existing relations are removed and replaced with the provided list.
     *
     * Uses a transaction to ensure consistency.
     *
     * @param categoryId the category ID
     * @param itemIds list of item IDs belonging to the category
     * @throws SQLException if a database error occurs
     */
    public static void updateCategoryItems(int categoryId,
                                           List<Integer> itemIds)
            throws SQLException {

        String deleteSql =
                "DELETE FROM menuItemCategories WHERE categoryID = ?";
        String insertSql =
                "INSERT INTO menuItemCategories (categoryID, itemID) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Start transaction
            conn.setAutoCommit(false);

            // 1. Remove existing relations
            try (PreparedStatement deleteStmt =
                         conn.prepareStatement(deleteSql)) {

                deleteStmt.setInt(1, categoryId);
                deleteStmt.executeUpdate();
            }

            // 2. Insert new relations
            try (PreparedStatement insertStmt =
                         conn.prepareStatement(insertSql)) {

                for (int itemId : itemIds) {
                    insertStmt.setInt(1, categoryId);
                    insertStmt.setInt(2, itemId);
                    insertStmt.addBatch();
                }

                insertStmt.executeBatch();
            }

            // Commit changes
            conn.commit();
        }
    }

    /**
     * Inserts a new category into the database.
     *
     * @param category the category to insert
     * @return the generated category ID
     * @throws SQLException if insertion fails
     */
    public static int insert(Category category) throws SQLException {

        String sql =
                "INSERT INTO categories (name, imageURL) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, category.getName());
            ps.setString(2, category.getImageURL());
            ps.executeUpdate();

            // Retrieve generated category ID
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        throw new SQLException("Failed to insert category, no ID returned");
    }

    /**
     * Deletes a category and all related menu item relations.
     * Uses a transaction to keep data consistent.
     *
     * @param categoryId the category ID to delete
     * @throws SQLException if a database error occurs
     */
    public static void delete(int categoryId) throws SQLException {

        String deleteRelations =
                "DELETE FROM menuitemcategories WHERE categoryID = ?";
        String deleteCategory =
                "DELETE FROM categories WHERE categoryID = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Start transaction
            conn.setAutoCommit(false);

            try (PreparedStatement ps1 =
                         conn.prepareStatement(deleteRelations);
                 PreparedStatement ps2 =
                         conn.prepareStatement(deleteCategory)) {

                ps1.setInt(1, categoryId);
                ps1.executeUpdate();

                ps2.setInt(1, categoryId);
                ps2.executeUpdate();

                // Commit both deletes
                conn.commit();

            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Updates which combos belong to a category.
     * Existing relations are removed and replaced.
     *
     * @param categoryId the category ID
     * @param comboIds list of combo IDs (nullable)
     * @throws SQLException if a database error occurs
     */
    public static void updateCategoryCombos(int categoryId,
                                            List<Integer> comboIds)
            throws SQLException {

        String deleteSql =
                "DELETE FROM comboCategories WHERE categoryID = ?";
        String insertSql =
                "INSERT INTO comboCategories (comboID, categoryID) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Start transaction
            conn.setAutoCommit(false);

            try {
                // Remove old relations
                try (PreparedStatement del =
                             conn.prepareStatement(deleteSql)) {

                    del.setInt(1, categoryId);
                    del.executeUpdate();
                }

                // Insert new relations if provided
                if (comboIds != null && !comboIds.isEmpty()) {
                    try (PreparedStatement ins =
                                 conn.prepareStatement(insertSql)) {

                        for (Integer comboId : comboIds) {
                            if (comboId == null) {
                                continue;
                            }

                            ins.setInt(1, comboId);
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
                // Restore default auto-commit behavior
                conn.setAutoCommit(true);
            }
        }
    }
}