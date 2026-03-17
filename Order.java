package org.example.backend.coreLogic;

import java.util.ArrayList;
import java.util.List;
import javafx.beans.property.FloatProperty;
import javafx.beans.property.SimpleFloatProperty;

/**
 * The Order class represents a single customer order.
 * It tracks the items in the order, the total price, and options like dining type and service type.
 * Also provides a property for JavaFX UI binding.
 */
public class Order {

    /**
     * The unique ID of the order (used in the database).
     */
    private int orderID;

    /**
     * The total price of the order.
     */
    private float orderPrice;

    /**
     * A JavaFX FloatProperty used for binding the price to the UI.
     * Allows automatic updates in the user interface when the price changes.
     */
    private FloatProperty UIprice = new SimpleFloatProperty(0);

    /**
     * The list of items currently in the order.
     */
    private ArrayList<Orderable> curOrder;

    /**
     * Constructor to create a new empty order.
     */
    public Order() {
        this.orderPrice = 0;
        this.curOrder = new ArrayList<>();
    }

    /**
     * Stores the dining option for this order (TAKEAWAY or DINEIN).
     */
    private DiningOption diningOption = DiningOption.TAKEAWAY;

    /**
     * Returns the current dining option for the order.
     *
     * @return the dining option
     */
    public DiningOption getDiningOption() {
        return diningOption;
    }

    /**
     * Sets the dining option for the order.
     *
     * @param option the new dining option
     */
    public void setDiningOption(DiningOption option) {
        this.diningOption = option;
    }

    /**
     * Stores the service type for dine-in orders.
     * Example: REGISTER or TABLE. Default is REGISTER.
     */
    private ServiceType serviceType = ServiceType.REGISTER; // default

    /**
     * Sets the service type for this order.
     *
     * @param type the new service type
     */
    public void setServiceType(ServiceType type) {
        this.serviceType = type;
    }

    /**
     * Returns the current service type of the order.
     *
     * @return the service type
     */
    public ServiceType getServiceType() {
        return serviceType;
    }

    /**
     * Returns the total price of the order.
     *
     * @return the order price
     */
    public float getPrice() {
        return orderPrice;
    }

    /**
     * Returns the JavaFX FloatProperty for UI binding.
     * Automatically updates in the UI when the price changes.
     *
     * @return the UI price property
     */
    public FloatProperty getUIprice() {
        return UIprice;
    }

    /**
     * Returns the unique order ID.
     *
     * @return the order ID
     */
    public int getOrderID() {
        return orderID;
    }

    /**
     * Sets the unique order ID (usually from the database).
     *
     * @param ID the new order ID
     */
    public void setOrderID(int ID) {
        this.orderID = ID;
    }

    /**
     * Returns the list of items in the order.
     *
     * @return list of Orderable items
     */
    public List<Orderable> getItems() {
        return curOrder;
    }

    /**
     * Updates the total price of the order and the UI price property.
     *
     * @param newPrice the new total price
     */
    public void updatePrice(float newPrice) {
        this.orderPrice = newPrice;
        UIprice.set(newPrice);
    }

    /**
     * Adds a product (item or combo) to the order.
     * Also updates the total price.
     *
     * @param product the product to add
     */
    public void add(Orderable product) {
        curOrder.add(product);
        updatePrice(orderPrice + product.getPrice());
    }

    /**
     * Removes a product (item or combo) from the order.
     * Also updates the total price.
     *
     * @param product the product to remove
     */
    public void remove(Orderable product) {
        curOrder.remove(product);
        updatePrice(orderPrice - product.getPrice());
    }

    /**
     * Returns a string representation of the order.
     * Shows all items currently in the order.
     *
     * @return string representation of the order
     */
    @Override
    public String toString() {
        return curOrder.toString();
    }
}