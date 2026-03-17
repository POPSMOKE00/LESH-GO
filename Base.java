package org.example.backend.coreLogic;

import java.sql.SQLException;
import java.util.List;
import org.example.backend.database.CartDAO;
import org.example.backend.database.MenuItemDAO;
import org.example.backend.database.OrderDAO;

/**
 * The Base class acts as the main controller for cart and order logic.
 * It connects the menu, cart, order, and dining options together.
 */
public class Base {

    /**
     * Holds the menu that is currently loaded.
     */
    Menu menu;

    /**
     * Represents the current order being built by the user.
     */
    Order order;

    /**
     * The unique ID of the current cart in the database.
     */
    private int cartID;

    /**
     * Stores whether the order is takeaway or dine-in.
     * Default value is TAKEAWAY.
     */
    private DiningOption diningOption = DiningOption.TAKEAWAY; // default

    /**
     * Stores how dine-in service works.
     * Can be "register", "table", or null if takeaway is used.
     */
    private String dineinService = null; // "register" or "table", null for takeaway

    /**
     * Creates a new Base object.
     * Initializes a new order and creates a new cart in the database.
     */
    public Base() {
        // Create a new empty order in memory
        this.order = new Order();

        try {
            // Create a new cart in the database and store its ID
            this.cartID = CartDAO.createCart();
        } catch (SQLException e) {
            // Print error details if cart creation fails
            e.printStackTrace();
        }
    }

    // -----------------------------
    // Dining Option Methods
    // -----------------------------

    /**
     * Sets whether the order is takeaway or dine-in.
     *
     * @param option the chosen dining option
     */
    public void setDiningOption(DiningOption option) {
        this.diningOption = option;
    }

    /**
     * Returns the current dining option.
     *
     * @return the dining option
     */
    public DiningOption getDiningOption() {
        return this.diningOption;
    }

    /**
     * Sets how dine-in service is handled (register or table).
     *
     * @param service the dine-in service type
     */
    public void setDineinService(String service) {
        this.dineinService = service;
    }

    /**
     * Returns the dine-in service type.
     *
     * @return the dine-in service or null if takeaway
     */
    public String getDineinService() {
        return this.dineinService;
    }

    /**
     * Clears the current cart and starts a completely new order.
     * This is usually called after an order is completed.
     */
    public void clearCartAndStartNew() {
        try {
            // Remove all items from the current cart in the database
            CartDAO.clearCart(getCartID());

            // Create a new cart and store the new cart ID
            this.cartID = CartDAO.createCart();

            // Reset the order object in memory
            this.order = new Order();
        } catch (SQLException e) {
            // Print error details if database operation fails
            e.printStackTrace();
        }
    }

    /**
     * Clears all items from the current cart without creating a new one.
     */
    public void clearCart() {
        try {
            // Remove all items from the cart in the database
            CartDAO.clearCart(getCartID());
        } catch (SQLException e) {
            // Print error details if clearing fails
            e.printStackTrace();
        }
    }

    /**
     * Returns the ID of the current cart.
     *
     * @return the cart ID
     */
    public int getCartID() {
        return cartID;
    }

    /**
     * Completes the payment process for the current order.
     * Calculates the total price, saves the order, and returns it.
     *
     * @return the completed order
     * @throws SQLException if database operations fail
     */
    public Order completePayment() throws SQLException {
        // Get the total price of all items in the cart from the database
        double total = CartDAO.getCartTotal(getCartID());

        // Update the order price in memory
        order.updatePrice((float) total);

        // Save the order using the cart ID and order details
        OrderDAO.saveOrder(getCartID(), order);

        // Return the completed order
        return order;
    }

    /**
     * Returns the current order.
     *
     * @return the order
     */
    public Order getOrder() {
        return order;
    }

    /**
     * Returns the menu currently in use.
     *
     * @return the menu
     */
    public Menu getMenu() {
        return menu;
    }

    /**
     * Test method used to check if price updates work in JavaFX.
     */
    public void addToOrder() {
        // Create a test item
        Item test = new Item(
                "Cheese Burger",
                50,
                true,
                "Burger",
                "TempURL",
                "Tasty burger with chicken"
        );

        // Add the item to the order
        order.add(test);

        // Print debug messages
        System.out.println("Item added!!!");
        System.out.println("Order Price: " + order.getPrice());
    }

    /**
     * Adds an item to the current order.
     *
     * @param item the item to add
     */
    public void addToOrder(Orderable item) {
        order.add(item);
    }

    /**
     * Removes the last item added to the order.
     * If the order is empty, nothing happens.
     */
    public void removeFromOrder() {
        // Get the number of items in the order
        int size = order.getItems().size();

        // Check if the order is empty
        if (size == 0) {
            System.out.println("Empty Order!!");
            return;
        }

        // Remove the last item from the order
        order.remove(order.getItems().get(size - 1));
    }

    /**
     * Loads all menu items for a given category.
     *
     * @param categoryId the ID of the category to load
     */
    public void loadCategory(int categoryId) {
        try {
            // Load items from the database by category
            List<Item> items = MenuItemDAO.loadByCategory(categoryId);

            // Update the menu with the loaded items
            menu.setProducts(items);
        } catch (SQLException e) {
            // Print error details if loading fails
            e.printStackTrace();
        }
    }
}