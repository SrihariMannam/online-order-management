package com.example.ordermanagement.dto;

import com.example.ordermanagement.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, Long customerId, OrderStatus status, LocalDateTime orderDate,
                            BigDecimal subtotal, BigDecimal discount, BigDecimal totalAmount,
                            List<OrderItemResponse> items) {}
