package com.example.ordermanagement.controller;

import com.example.ordermanagement.dto.OrderRequest;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.service.OrderQueryService;
import com.example.ordermanagement.service.OrderService;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final OrderQueryService queryService;
    public OrderController(OrderService orderService, OrderQueryService queryService) {
        this.orderService = orderService; this.queryService = queryService;
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(@Valid @RequestBody OrderRequest request) { return orderService.placeOrder(request); }
    @GetMapping
    public Page<OrderResponse> getOrders(@RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "orderDate,desc") String sort) {
        String[] parts = sort.split(",", 2);
        Sort ordering = parts.length == 2 && "desc".equalsIgnoreCase(parts[1])
                ? Sort.by(parts[0]).descending() : Sort.by(parts[0]).ascending();
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(1, Math.min(size, 100)), ordering);
        return queryService.getOrders(status, fromDate, toDate, pageable);
    }
    @GetMapping("/{id}") public OrderResponse getOrder(@PathVariable Long id) { return queryService.getOrder(id); }
}
