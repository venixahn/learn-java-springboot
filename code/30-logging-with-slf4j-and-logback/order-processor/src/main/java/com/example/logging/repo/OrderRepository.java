package com.example.logging.repo;

import com.example.logging.service.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

public class OrderRepository {
    private static final Logger log = LoggerFactory.getLogger(OrderRepository.class);

    private final Map<Integer, Order> stored = new HashMap<>();

    public boolean save(Order order) {
        log.debug("saving order {}", order.id());      // below WARN: filtered out
        if (stored.containsKey(order.id())) {
            log.warn("order {} already stored, ignoring the duplicate", order.id());
            return false;
        }
        stored.put(order.id(), order);
        log.info("order {} stored ({} in total)", order.id(), stored.size()); // below WARN too
        return true;
    }
}
