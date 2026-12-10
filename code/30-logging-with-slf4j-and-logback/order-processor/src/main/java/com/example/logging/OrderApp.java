package com.example.logging;

import com.example.logging.repo.OrderRepository;
import com.example.logging.service.Order;
import com.example.logging.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class OrderApp {
    // one logger per class, named after the class
    private static final Logger log = LoggerFactory.getLogger(OrderApp.class);

    public static void main(String[] args) {
        log.info("order processor starting");

        OrderService service = new OrderService(new OrderRepository());
        List<Order> orders = List.of(
                new Order(1, "book", 2, 15.0),
                new Order(2, "laptop", 1, 1200.0),
                new Order(3, "pen", 0, 1.5),     // invalid quantity
                new Order(1, "book", 2, 15.0));  // same id again

        int ok = 0;
        for (Order order : orders) {
            if (service.process(order)) {
                ok++;
            }
        }
        log.info("done: {} of {} orders processed", ok, orders.size());
    }
}
