package com.example.ordermanagement.controller;

import com.example.ordermanagement.dto.CustomerRequest;
import com.example.ordermanagement.dto.CustomerResponse;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

	private final CustomerService customerService;

	public CustomerController(CustomerService customerService) {
		this.customerService = customerService;
	}

	@PostMapping
	public ResponseEntity<CustomerResponse> registerCustomer(@Valid @RequestBody CustomerRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(customerService.registerCustomer(request));
	}

	@GetMapping
	public Page<CustomerResponse> getCustomers(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
		return customerService.getCustomers(pageable);
	}

	@GetMapping("/{id}")
	public CustomerResponse getCustomer(@PathVariable Long id) {
		return customerService.getCustomerById(id);
	}

	@GetMapping("/{id}/orders")
	public Page<OrderResponse> getCustomerOrders(
			@PathVariable Long id, @PageableDefault(size = 20, sort = "orderDate") Pageable pageable) {
		return customerService.getCustomerOrderHistory(id, pageable);
	}
}
