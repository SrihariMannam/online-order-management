package com.example.ordermanagement.controller;

import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.dto.OrderStatusUpdateRequest;
import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.service.OrderLifecycleService;
import com.example.ordermanagement.service.OrderQueryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderLifecycleController {

	private final OrderLifecycleService orderLifecycleService;
	private final OrderQueryService orderQueryService;

	public OrderLifecycleController(OrderLifecycleService orderLifecycleService,
									OrderQueryService orderQueryService) {
		this.orderLifecycleService = orderLifecycleService;
		this.orderQueryService = orderQueryService;
	}

	@PatchMapping("/{id}/status")
	public OrderResponse updateStatus(@PathVariable Long id,
									 @Valid @RequestBody OrderStatusUpdateRequest request) {
		Order updatedOrder = orderLifecycleService.updateStatus(id, request.getStatus());
		return orderQueryService.toResponse(updatedOrder);
	}

	@PostMapping("/{id}/cancel")
	public OrderResponse cancelOrder(@PathVariable Long id) {
		Order cancelledOrder = orderLifecycleService.cancelOrder(id);
		return orderQueryService.toResponse(cancelledOrder);
	}
}
