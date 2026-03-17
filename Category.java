package org.example.backend.coreLogic;

/**
 * The Category class represents a menu category.
 * Examples could be "Burgers", "Drinks", or "Desserts".
 * Each category has an ID, a name, and an image.
 */
public class Category {

    /**
     * The unique ID of the category.
     * This is usually used to identify the category in the database.
     */
    private int id;

    /**
     * The name of the category.
     * Example: "Pizza", "Burgers".
     */
    private String name;

    /**
     * The URL or path to an image that represents this category.
     */
    private String imageURL;

    /**
     * Creates a new Category object.
     *
     * @param id the unique identifier of the category
     * @param name the display name of the category
     * @param imageURL the image URL for the category
     */
    public Category(int id, String name, String imageURL) {
        this.id = id;
        this.name = name;
        this.imageURL = imageURL;
    }

    /**
     * Returns the category ID.
     *
     * @return the category ID
     */
    public int getId() {
        return id;
    }

    /**
     * Returns the category name.
     *
     * @return the category name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the image URL of the category.
     *
     * @return the image URL
     */
    public String getImageURL() {
        return imageURL;
    }

    /**
     * Updates the name of the category.
     *
     * @param name the new category name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Updates the image URL of the category.
     *
     * @param URL the new image URL
     */
    public void setImageURL(String URL) {
        this.imageURL = URL;
    }

    /**
     * Updates the category ID.
     * This is usually only done when syncing with a database.
     *
     * @param id the new category ID
     */
    public void setId(int id) {
        this.id = id;
    }
}