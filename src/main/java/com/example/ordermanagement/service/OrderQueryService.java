package com.example.ordermanagement.service;

import com.example.ordermanagement.dto.OrderItemResponse;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.OrderRepository;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderQueryService {
    private final OrderRepository orderRepository;
    public OrderQueryService(OrderRepository orderRepository) { this.orderRepository = orderRepository; }
    public OrderResponse getOrder(Long id) {
        return orderRepository.findDetailedById(id).map(OrderQueryService::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }
    public Page<OrderResponse> getOrders(OrderStatus status, LocalDateTime fromDate, LocalDateTime toDate, Pageable pageable) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate))
            throw new IllegalArgumentException("fromDate must be before or equal to toDate");
        return orderRepository.search(status, fromDate, toDate, pageable).map(OrderQueryService::toResponse);
    }
    public Page<OrderResponse> getOrdersByCustomerId(Long customerId, Pageable pageable) {
        return orderRepository.findByCustomerIdWithDetails(customerId, pageable).map(OrderQueryService::toResponse);
    }
    public static OrderResponse toResponse(Order order) {
        return new OrderResponse(order.getId(), order.getCustomer().getId(), order.getStatus(), order.getOrderDate(),
                order.getSubtotal(), order.getDiscount(), order.getTotalAmount(), order.getItems().stream()
                .map(item -> new OrderItemResponse(item.getProduct().getId(), item.getProduct().getName(),
                        item.getQuantity(), item.getUnitPrice(), item.getLineTotal())).toList());
    }
}
