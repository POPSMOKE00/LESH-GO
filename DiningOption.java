package org.example.backend.coreLogic;

/**
 * The DiningOption enum represents the type of dining for an order.
 * It can either be TAKEAWAY (to go) or DINEIN (eat at the restaurant).
 */
public enum DiningOption {
    /**
     * The order is to go / takeaway.
     */
    TAKEAWAY,

    /**
     * The order will be eaten inside the restaurant.
     */
    DINEIN
}