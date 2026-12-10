package com.example.logging.service;

import com.example.logging.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final double LARGE_ORDER = 1000.0;

    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
    }

    public boolean process(Order order) {
        log.info("processing order {} ({} x {})", order.id(), order.quantity(), order.item());
        try {
            validate(order);
            log.debug("order {} total = {}", order.id(), order.total());
            if (order.total() > LARGE_ORDER) {
                log.warn("order {} is large: {}", order.id(), order.total());
            }
            return repository.save(order);
        } catch (IllegalArgumentException e) {
            // the exception as the last argument: logged with its stack trace
            log.error("order {} rejected", order.id(), e);
            return false;
        }
    }

    private void validate(Order order) {
        if (order.quantity() <= 0) {
            throw new IllegalArgumentException("quantity must be positive, was " + order.quantity());
        }
    }
}
