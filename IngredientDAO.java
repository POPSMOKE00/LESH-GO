package org.example.backend.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.example.backend.coreLogic.Ingredient;
import org.example.backend.coreLogic.Item;

/**
 * Data Access Object (DAO) for Ingredient objects.
 *
 * This class handles all database operations related to ingredients.
 */
public class IngredientDAO {

    /**
     * Loads all ingredients from the database.
     *
     * @return a list of all ingredients ordered by name
     * @throws SQLException if a database error occurs
     */
    public static List<Ingredient> loadAll() throws SQLException {

        String sql =
                """
                    SELECT ingredientID, name, imageURL
                    FROM ingredients
                    ORDER BY name
                """;

        List<Ingredient> ingredients = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Convert each database row into an Ingredient object
            while (rs.next()) {
                ingredients.add(new Ingredient(
                        rs.getInt("ingredientID"),
                        rs.getString("name"),
                        rs.getString("imageURL")
                ));
            }
        }

        return ingredients;
    }

    public static List<Ingredient> loadByMenuItem(int itemId) throws SQLException {

        String sql = "SELECT i.IngredientID, i.Name, i.ImageURL FROM ingredients i JOIN menuitemingredients mi ON i.IngredientID = mi.ingredientID WHERE mi.menuItemID = ? ";

        List<Ingredient> ingredients = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, itemId);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Ingredient ingredient = new Ingredient(
                        rs.getInt("IngredientID"),
                        rs.getString("Name"),
                        rs.getString("imageURL")
                );

                ingredients.add(ingredient);
            }
        }

        return ingredients;
    }

    public static boolean hasIngredients(int itemId) throws SQLException {
        String sql = "SELECT 1 FROM menuitemingredients WHERE menuItemID = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Insert new ingredient
    public static void insert(Ingredient ingredient) throws SQLException {

        String sql =
                """
                    INSERT INTO ingredients (name, imageURL)
                    VALUES (?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ingredient.getName());
            ps.setString(2, ingredient.getImageURL());
            ps.executeUpdate();
        }
    }

    /**
     * Updates an existing ingredient in the database.
     *
     * @param ingredient the ingredient with updated values
     * @throws SQLException if a database error occurs
     */
    public static void update(Ingredient ingredient) throws SQLException {

        String sql =
                """
                    UPDATE ingredients
                    SET name = ?, imageURL = ?
                    WHERE ingredientID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, ingredient.getName());
            ps.setString(2, ingredient.getImageURL());
            ps.setInt(3, ingredient.getIngredientID());
            ps.executeUpdate();
        }
    }

    // Update menuItemIngredient table when edit menuitem - ingredient relations
    public static void updateMenuItemIngredients(int itemId, List<Integer> ingredientIds) throws SQLException {

        try (Connection conn = DatabaseConnection.getConnection()) {

            // remove old relations
            try (PreparedStatement delete = conn.prepareStatement(
                    "DELETE FROM menuitemingredients WHERE menuItemID = ?")) {
                delete.setInt(1, itemId);
                delete.executeUpdate();
            }

            // insert new ones
            try (PreparedStatement insert = conn.prepareStatement(
                    "INSERT INTO menuitemingredients (menuItemID, ingredientID) VALUES (?, ?)")) {

                for (int ingId : ingredientIds) {
                    insert.setInt(1, itemId);
                    insert.setInt(2, ingId);
                    insert.addBatch();
                }

                insert.executeBatch();
            }
        }
    }

    // Delete ingredient
    public static void delete(int ingredientID) throws SQLException {

        String sql =
                """
                    DELETE FROM ingredients
                    WHERE ingredientID = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, ingredientID);
            ps.executeUpdate();
        }
    }

    public static int getIngredientPrice(int ingredientId) throws SQLException {
        String sql = "SELECT price FROM IngredientsPrice WHERE ingredientID = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, ingredientId);

            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getInt("price");
            }
        }

        return 0;
    }

    public static void updateIngredientPrice(int ingredientId, int newPrice) throws SQLException {

        String sql = """
        INSERT INTO IngredientsPrice (ingredientID, price)
        VALUES (?, ?)
        ON DUPLICATE KEY UPDATE price = VALUES(price)
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, ingredientId);
            ps.setInt(2, newPrice);

            ps.executeUpdate();
        }
    }
}