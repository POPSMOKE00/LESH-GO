package org.example.backend.coreLogic;

/**
 * The Ingredient class represents a single ingredient used in menu items.
 * Each ingredient has an ID (if it exists in the database), a name, and an optional image.
 */
public class Ingredient {

    /**
     * Unique ID of the ingredient in the database.
     * If the ingredient is new and not yet inserted, this may remain uninitialized.
     */
    private int ingredientID;

    /**
     * The name of the ingredient.
     * Example: "Cheese", "Tomato", "Lettuce".
     */
    private String name;

    /**
     * URL or path to an image representing the ingredient.
     */
    private String imageURL;

    /**
     * Constructor for ingredients that already exist in the database.
     *
     * @param ingredientID the unique ID of the ingredient
     * @param name the name of the ingredient
     * @param imageURL the image URL for the ingredient
     */
    public Ingredient(int ingredientID, String name, String imageURL) {
        this.ingredientID = ingredientID;
        this.name = name;
        this.imageURL = imageURL;
    }

    /**
     * Constructor for new ingredients that are not yet in the database.
     *
     * @param name the name of the ingredient
     * @param imageURL the image URL for the ingredient
     */
    public Ingredient(String name, String imageURL) {
        this.name = name;
        this.imageURL = imageURL;
    }

    /**
     * Returns the ingredient ID.
     *
     * @return the ingredient ID
     */
    public int getIngredientID() {
        return ingredientID;
    }

    /**
     * Returns the name of the ingredient.
     *
     * @return the ingredient name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the image URL of the ingredient.
     *
     * @return the image URL
     */
    public String getImageURL() {
        return imageURL;
    }

    /**
     * Sets a new name for the ingredient.
     *
     * @param name the new name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Sets a new image URL for the ingredient.
     *
     * @param imageURL the new image URL
     */
    public void setImageURL(String imageURL) {
        this.imageURL = imageURL;
    }
}