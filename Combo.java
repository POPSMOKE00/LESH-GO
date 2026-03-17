package org.example.backend.coreLogic;

/**
 * The Combo class represents a combo meal.
 * A combo is an orderable item made up of multiple products
 * sold together for a single price.
 */
public class Combo implements Orderable {

    /**
     * The unique ID of the combo.
     * Used to identify this combo in the system and database.
     */
    int comboID;

    /**
     * The name of the combo.
     */
    String name;

    /**
     * A short description explaining what the combo contains.
     */
    String desc;

    /**
     * The total price of the combo.
     */
    float price;

    /**
     * The URL or path to the image representing the combo.
     */
    String imageURL;

    /**
     * Creates a new Combo object.
     *
     * @param comboID the unique ID of the combo
     * @param name the name of the combo
     * @param price the price of the combo
     * @param imageURL the image URL for the combo
     * @param desc a description of the combo
     */
    public Combo(int comboID, String name, float price, String imageURL, String desc) {
        this.comboID = comboID;
        this.name = name;
        this.price = price;
        this.imageURL = imageURL;
        this.desc = desc;
    }

    /**
     * Indicates that this item is a combo.
     *
     * @return true because this object represents a combo
     */
    public Boolean isCombo() {
        return true;
    }

    /**
     * Returns the item ID.
     * For combos, this is the same as the combo ID.
     *
     * @return the combo ID
     */
    public int getItemID() {
        return comboID;
    }

    /**
     * Returns the combo ID.
     *
     * @return the combo ID
     */
    public int getComboID() {
        return comboID;
    }

    /**
     * Returns the name of the combo.
     *
     * @return the combo name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the price of the combo.
     *
     * @return the combo price
     */
    public float getPrice() {
        return price;
    }

    /**
     * Returns the image URL of the combo.
     *
     * @return the image URL
     */
    public String getImageURL() {
        return imageURL;
    }

    /**
     * Returns the description of the combo.
     *
     * @return the combo description
     */
    public String getDesc() {
        return desc;
    }

    /**
     * Compares this combo with another object.
     * Two combos are considered equal if they have the same combo ID.
     *
     * @param o the object to compare with
     * @return true if both objects represent the same combo
     */
    @Override
    public boolean equals(Object o) {
        // Check if both references point to the same object
        if (this == o) {
            return true;
        }

        // Check if the other object is a Combo
        if (!(o instanceof Combo)) {
            return false;
        }

        // Cast the object and compare combo IDs
        Combo other = (Combo) o;
        return comboID == other.comboID;
    }

    /**
     * Generates a hash code for the combo.
     * Uses the combo ID to stay consistent with equals().
     *
     * @return the hash code of the combo
     */
    @Override
    public int hashCode() {
        return Integer.hashCode(comboID);
    }
}