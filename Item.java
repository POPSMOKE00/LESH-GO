package org.example.backend.coreLogic;

import java.util.ArrayList;

/**
 * The Item class represents a single product on the menu.
 * It is an Orderable item, meaning it can be added to an order.
 * Each item can have a name, price, category, image, description, and optional ingredients.
 */
public class Item implements Orderable {

    /**
     * The unique ID of the item in the database.
     */
    int itemID;

    /**
     * The name of the item.
     * Example: "Cheese Burger"
     */
    String name;

    /**
     * The price of the item.
     */
    float price;

    /**
     * The category of the item.
     * Example: "Burger", "Drink"
     */
    String category;

    /**
     * URL or path to an image representing the item.
     */
    String imageURL;

    /**
     * A description of the item.
     */
    String desc;

    /**
     * Optional list of ingredients for the item.
     */
    ArrayList<Ingredient> ingredients;

    /**
     * Indicates if the item is active and available to order.
     */
    boolean active;

    /**
     * Constructor used when creating a new item in Java (not yet in the database).
     *
     * @param name the name of the item
     * @param price the price of the item
     * @param active whether the item is active
     * @param category the category of the item
     * @param imageURL the image URL for the item
     * @param desc a description of the item
     */
    public Item(String name, float price, boolean active,
                String category, String imageURL, String desc) {
        this.name = name;
        this.price = price;
        this.active = active;
        this.category = category;
        this.imageURL = imageURL;
        this.desc = desc;
    }

    /**
     * Constructor for items loaded from the database (with known itemID).
     *
     * @param itemID the unique ID of the item
     * @param name the name of the item
     * @param price the price of the item
     * @param active whether the item is active
     */
    public Item(int itemID, String name, float price, boolean active) {
        this.itemID = itemID;
        this.name = name;
        this.price = price;
        this.active = active;
    }

    /**
     * Sets the item ID.
     *
     * @param id the new item ID
     */
    public void setItemID(int id) {
        this.itemID = id;
    }

    /**
     * Indicates whether this item is a combo.
     *
     * @return false because this is a single item, not a combo
     */
    public Boolean isCombo() {
        return false;
    }

    /**
     * Changes the name of the item.
     *
     * @param name the new name
     */
    public void changeName(String name) {
        this.name = name;
    }

    /**
     * Changes the price of the item.
     *
     * @param price the new price
     */
    public void changePrice(int price) {
        this.price = price;
    }

    /**
     * Sets a new image URL for the item.
     *
     * @param URL the new image URL
     */
    public void setImageURL(String URL) {
        this.imageURL = URL;
    }

    /**
     * Changes the description of the item.
     *
     * @param desc the new description
     */
    public void changeDescription(String desc) {
        this.desc = desc;
    }

    /**
     * Adds an ingredient to the item.
     *
     * @param ingredient the ingredient to add
     */
    public void addIngredients(Ingredient ingredient) {
        ingredients.add(ingredient);
    }

    /**
     * Returns the price of the item.
     *
     * @return the price
     */
    public float getPrice() {
        return this.price;
    }

    /**
     * Returns the name of the item.
     *
     * @return the name
     */
    public String getName() {
        return this.name;
    }

    /**
     * Returns the category of the item.
     *
     * @return the category
     */
    public String getCategory() {
        return this.category;
    }

    /**
     * Returns the image URL of the item.
     *
     * @return the image URL
     */
    public String getImageURL() {
        return this.imageURL;
    }

    /**
     * Returns the description of the item.
     *
     * @return the description
     */
    public String getDesc() {
        return this.desc;
    }

    /**
     * Returns the unique item ID.
     *
     * @return the item ID
     */
    public int getItemID() {
        return this.itemID;
    }

    /**
     * Returns the item as a string (its name).
     * Useful for testing or printing the item.
     *
     * @return the item name
     */
    @Override
    public String toString() {
        return this.name;
    }

    /**
     * Compares this item with another object.
     * Two items are considered equal if they have the same item ID.
     *
     * @param o the object to compare with
     * @return true if both objects represent the same item
     */
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (!(o instanceof Item)) {
            return false;
        }

        Item item = (Item) o;
        return itemID == item.itemID;
    }

    /**
     * Generates a hash code for the item.
     * Uses the item ID to stay consistent with equals().
     *
     * @return the hash code of the item
     */
    @Override
    public int hashCode() {
        return Integer.hashCode(itemID);
    }
}