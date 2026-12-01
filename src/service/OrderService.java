package service;
import model.Order;
import exception.InvalidOrderException;
import exception.InvalidOrderException;
import exception.OutOfStockException;
import model.Order;
import model.OrderItem;
import model.OrderStatus;

import java.util.LinkedHashMap;
import java.util.Map;

public class OrderService {
    //Add the dependencies
    private CustomerService customerService;
    private InventoryService inventoryService;

    public OrderService(CustomerService customerService, InventoryService inventoryService) {
        this.customerService = customerService;
        this.inventoryService = inventoryService;
    }

    //Create order
    public Order createOrder(Order order)
            throws InvalidOrderException {

        if (order == null) {
            throw new InvalidOrderException(
                    "Order cannot be null"
            );
        }

        if (order.getCustomer() == null) {
            throw new InvalidOrderException(
                    "Customer is required"
            );
        }

        if (order.getItems() == null ||
                order.getItems().isEmpty()) {

            throw new InvalidOrderException(
                    "Order must contain at least one item"
            );
        }

        for (OrderItem item : order.getItems()) {

            if (item == null || item.getProduct() == null) {
                throw new InvalidOrderException(
                        "Every order item needs a product"
                );
            }

            if (item.getQuantity() <= 0) {
                throw new InvalidOrderException(
                        "Quantity must be greater than 0 for product: "
                                + item.getProduct().getName()
                );
            }
        }

        return order;
    }

    //Processing order
    public void processOrder(Order order)
            throws InvalidOrderException, OutOfStockException {

        createOrder(order);

        order.setStatus(OrderStatus.PROCESSING);

        int warehouseId =
                1;

        //Add up the quantity per product, so an order that lists the
        //same product twice is checked against its combined quantity
        Map<Integer, Integer> totalByProduct = new LinkedHashMap<>();
        Map<Integer, String> nameByProduct = new LinkedHashMap<>();

        for (OrderItem item : order.getItems()) {

            int productId =
                    item.getProduct().getId();

            totalByProduct.merge(productId, item.getQuantity(), Integer::sum);
            nameByProduct.put(productId, item.getProduct().getName());
        }

        //Check all stock first
        for (Map.Entry<Integer, Integer> entry : totalByProduct.entrySet()) {

            if (!inventoryService.hasStock(
                    entry.getKey(),
                    warehouseId,
                    entry.getValue())) {

                order.setStatus(OrderStatus.PENDING);

                throw new OutOfStockException(
                        "Not enough stock for product: "
                                + nameByProduct.get(entry.getKey())
                );
            }
        }

        //Remove stock
        for (Map.Entry<Integer, Integer> entry : totalByProduct.entrySet()) {

            inventoryService.removeStock(
                    entry.getKey(),
                    warehouseId,
                    entry.getValue()
            );
        }

        //Complete order
        order.setStatus(OrderStatus.COMPLETED);
    }
}
