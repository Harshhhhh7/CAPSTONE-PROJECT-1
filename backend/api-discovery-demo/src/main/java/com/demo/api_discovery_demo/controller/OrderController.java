
package com.demo.api_discovery_demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong orderIdGenerator = new AtomicLong(1000);

    // POST /api/orders
    @PostMapping
    public ResponseEntity<Order> createOrder(
            @RequestBody CreateOrderRequest request) {

        Long orderId = orderIdGenerator.incrementAndGet();

        Order order = new Order(
                orderId,
                request.productId(),
                request.quantity(),
                "CREATED"
        );

        orders.put(orderId, order);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(order);
    }

    // GET /api/orders/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrderById(
            @PathVariable Long id) {

        Order order = orders.get(id);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(order);
    }

    // Request DTO
    public record CreateOrderRequest(
            Long productId,
            Integer quantity
    ) {
    }

    // Response DTO
    public record Order(
            Long id,
            Long productId,
            Integer quantity,
            String status
    ) {
    }
}
