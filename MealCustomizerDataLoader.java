package org.example.backend.database;

import org.example.ui.customer.MealCustomizerPage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class MealCustomizerDataLoader {

    private MealCustomizerDataLoader() {}

    public record Data(
            List<MealCustomizerPage.AddOn> addOns
    ) {}

    public static Data load(Integer seed) throws SQLException {
        List<MealCustomizerPage.AddOn> addOns = loadIngredientsAsAddOns(seed);
        return new Data(addOns);
    }

    private static List<MealCustomizerPage.AddOn> loadIngredientsAsAddOns(Integer seed) throws SQLException {
        String sql = """
            SELECT ingredientID, name
            FROM ingredients
            ORDER BY name
        """;

        Random rnd = (seed == null) ? new Random() : new Random(seed);

        List<MealCustomizerPage.AddOn> out = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String name = rs.getString("name");
                int priceKr = 5 + rnd.nextInt(16);
                out.add(new MealCustomizerPage.AddOn(name, priceKr));
            }
        }
        return out;
    }
}