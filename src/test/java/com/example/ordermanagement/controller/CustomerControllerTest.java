package com.example.ordermanagement.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ordermanagement.dto.CustomerRequest;
import com.example.ordermanagement.dto.CustomerResponse;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.service.CustomerService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @Test
    void postCustomerReturnsCreatedResponse() throws Exception {
	when(customerService.registerCustomer(any(CustomerRequest.class))).thenReturn(
		new CustomerResponse(1L, "Alex Doe", "alex@example.com", "12345", LocalDateTime.parse("2026-01-02T03:04:05")));

	mockMvc.perform(post("/api/customers")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name":"Alex Doe","email":"alex@example.com","phone":"12345"}
				"""))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.id").value(1))
		.andExpect(jsonPath("$.email").value("alex@example.com"));
    }

    @Test
    void invalidCustomerRequestReturnsFieldErrors() throws Exception {
	mockMvc.perform(post("/api/customers")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name":"","email":"not-an-email","phone":""}
				"""))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.status").value(400))
		.andExpect(jsonPath("$.path").value("/api/customers"))
		.andExpect(jsonPath("$.fieldErrors.name").exists())
		.andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void malformedCustomerRequestReturnsBadRequest() throws Exception {
	mockMvc.perform(post("/api/customers")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{"))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void getCustomerReturnsNotFoundContract() throws Exception {
	when(customerService.getCustomerById(44L)).thenThrow(new ResourceNotFoundException("Customer not found with id: 44"));

	mockMvc.perform(get("/api/customers/44"))
		.andExpect(status().isNotFound())
		.andExpect(jsonPath("$.status").value(404))
		.andExpect(jsonPath("$.message").value("Customer not found with id: 44"));
    }

    @Test
    void duplicateCustomerReturnsConflictContract() throws Exception {
	when(customerService.registerCustomer(any(CustomerRequest.class)))
		.thenThrow(new ConflictException("A customer with this email already exists"));

	mockMvc.perform(post("/api/customers")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name":"Alex","email":"alex@example.com","phone":"12345"}
				"""))
		.andExpect(status().isConflict())
		.andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void customerOrdersUsePagedHistoryService() throws Exception {
	when(customerService.getCustomerOrderHistory(eq(7L), any(Pageable.class)))
		.thenReturn(Page.<OrderResponse>empty(PageRequest.of(0, 20)));

	mockMvc.perform(get("/api/customers/7/orders?page=0&size=20"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.content").isArray())
		.andExpect(jsonPath("$.totalElements").value(0));
    }
}
