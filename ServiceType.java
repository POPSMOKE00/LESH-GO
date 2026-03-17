package org.example.backend.coreLogic;

/**
 * The ServiceType enum represents the way a dine-in order is served.
 * REGISTER means the customer orders at the register.
 * TABLE means the order is associated with a table in the restaurant.
 */
public enum ServiceType {
    /**
     * Customer orders at the register (default).
     */
    REGISTER,

    /**
     * Order is linked to a table in the restaurant.
     */
    TABLE
}