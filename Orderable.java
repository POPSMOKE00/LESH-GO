package org.example.backend.coreLogic;

/**
 * The Orderable interface defines a common set of methods for anything that can be added to an order.
 * Both single items (Item) and combos (Combo) implement this interface.
 */
public interface Orderable {

    /**
     * Returns the unique ID of the orderable item.
     *
     * @return the item ID
     */
    int getItemID();

    /**
     * Returns the price of the item or combo.
     *
     * @return the price
     */
    float getPrice();

    /**
     * Returns the name of the item or combo.
     *
     * @return the name
     */
    String getName();

    /**
     * Returns the image URL representing the item or combo.
     *
     * @return the image URL
     */
    String getImageURL();

    /**
     * Returns a short description of the item or combo.
     *
     * @return the description
     */
    String getDesc();

    /**
     * Indicates whether this object is a combo or a single item.
     *
     * @return true if this is a combo, false otherwise
     */
    Boolean isCombo();
}