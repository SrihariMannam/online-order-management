package com.example.ordermanagement.service;

import com.example.ordermanagement.dto.CustomerRequest;
import com.example.ordermanagement.dto.CustomerResponse;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.Customer;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.CustomerRepository;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

	private final CustomerRepository customerRepository;
	private final OrderQueryService orderQueryService;

	public CustomerService(CustomerRepository customerRepository, OrderQueryService orderQueryService) {
		this.customerRepository = customerRepository;
		this.orderQueryService = orderQueryService;
	}

	@Transactional
	public CustomerResponse registerCustomer(CustomerRequest request) {
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		if (customerRepository.existsByEmail(email)) {
			throw new ConflictException("A customer with this email already exists");
		}

		Customer customer = new Customer(request.name().trim(), email, request.phone().trim());
		return toResponse(customerRepository.save(customer));
	}

	public CustomerResponse getCustomerById(Long id) {
		return toResponse(findCustomer(id));
	}

	public Page<CustomerResponse> getCustomers(Pageable pageable) {
		return customerRepository.findAll(pageable).map(this::toResponse);
	}

	public Page<OrderResponse> getCustomerOrderHistory(Long customerId, Pageable pageable) {
		findCustomer(customerId);
		return orderQueryService.getOrdersByCustomerId(customerId, pageable);
	}

	private Customer findCustomer(Long id) {
		return customerRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
	}

	private CustomerResponse toResponse(Customer customer) {
		return new CustomerResponse(
				customer.getId(), customer.getName(), customer.getEmail(), customer.getPhone(), customer.getCreatedAt());
	}
}
