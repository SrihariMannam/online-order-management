package com.example.ordermanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.service.OrderLifecycleService;
import com.example.ordermanagement.service.OrderQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderLifecycleController.class)
class OrderLifecycleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderLifecycleService orderLifecycleService;

    @MockitoBean
    private OrderQueryService orderQueryService;

    @Test
    void updatesOrderStatus() throws Exception {
	Order order = mock(Order.class);
	when(orderLifecycleService.updateStatus(7L, OrderStatus.PAID)).thenReturn(order);
	when(orderQueryService.toResponse(order)).thenReturn(null);

	mockMvc.perform(patch("/api/orders/7/status")
			.contentType("application/json")
			.content("{\"status\":\"PAID\"}"))
		.andExpect(status().isOk());

	verify(orderLifecycleService).updateStatus(7L, OrderStatus.PAID);
	verify(orderQueryService).toResponse(order);
    }

    @Test
    void cancellationEndpointDelegatesToCancellationService() throws Exception {
	Order order = mock(Order.class);
	when(orderLifecycleService.cancelOrder(7L)).thenReturn(order);
	when(orderQueryService.toResponse(order)).thenReturn(null);

	mockMvc.perform(post("/api/orders/7/cancel"))
		.andExpect(status().isOk());

	verify(orderLifecycleService).cancelOrder(7L);
	verify(orderQueryService).toResponse(order);
    }

    @Test
    void rejectsMissingStatus() throws Exception {
	mockMvc.perform(patch("/api/orders/7/status")
			.contentType("application/json")
			.content("{}"))
		.andExpect(status().isBadRequest());
    }

    @Test
    void mapsInvalidTransitionToConflict() throws Exception {
	when(orderLifecycleService.updateStatus(7L, OrderStatus.SHIPPED))
		.thenThrow(new ConflictException("Invalid transition"));

	mockMvc.perform(patch("/api/orders/7/status")
			.contentType("application/json")
			.content("{\"status\":\"SHIPPED\"}"))
		.andExpect(status().isConflict());
    }

    @Test
    void mapsMissingOrderToNotFound() throws Exception {
	when(orderLifecycleService.cancelOrder(404L))
		.thenThrow(new ResourceNotFoundException("Order not found"));

	mockMvc.perform(post("/api/orders/404/cancel"))
		.andExpect(status().isNotFound());
    }
}
