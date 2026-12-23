package com.example.ordermanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ordermanagement.dto.CustomerRequest;
import com.example.ordermanagement.dto.CustomerResponse;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.Customer;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.CustomerRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

	@Mock
	private CustomerRepository customerRepository;

	@Mock
	private OrderQueryService orderQueryService;

	private CustomerService customerService;

	@BeforeEach
	void setUp() {
		customerService = new CustomerService(customerRepository, orderQueryService);
	}

	@Test
	void registerCustomerSavesNormalizedCustomerAndMapsResponse() {
		CustomerRequest request = new CustomerRequest("  Alex Doe  ", "  ALEX@example.com ", " 12345 ");
		when(customerRepository.existsByEmail("alex@example.com")).thenReturn(false);
		when(customerRepository.save(org.mockito.ArgumentMatchers.any(Customer.class))).thenAnswer(invocation -> {
			Customer saved = invocation.getArgument(0);
			saved.setId(12L);
			saved.setCreatedAt(LocalDateTime.parse("2026-01-02T03:04:05"));
			return saved;
		});

		CustomerResponse response = customerService.registerCustomer(request);

		assertEquals(12L, response.id());
		assertEquals("Alex Doe", response.name());
		assertEquals("alex@example.com", response.email());
		assertEquals("12345", response.phone());
		verify(customerRepository).save(org.mockito.ArgumentMatchers.any(Customer.class));
	}

	@Test
	void registerCustomerRejectsDuplicateEmail() {
		when(customerRepository.existsByEmail("alex@example.com")).thenReturn(true);

		assertThrows(ConflictException.class,
				() -> customerService.registerCustomer(new CustomerRequest("Alex", "alex@example.com", "12345")));
		verify(customerRepository, never()).save(org.mockito.ArgumentMatchers.any(Customer.class));
	}

	@Test
	void getCustomerByIdReturnsCustomerAndMissingIdIsNotFound() {
		Customer customer = customer("alex@example.com");
		when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
		when(customerRepository.findById(99L)).thenReturn(Optional.empty());

		assertEquals(1L, customerService.getCustomerById(1L).id());
		assertThrows(ResourceNotFoundException.class, () -> customerService.getCustomerById(99L));
	}

	@Test
	void getCustomersMapsPagedResults() {
		Pageable pageable = PageRequest.of(0, 1);
		Page<Customer> customers = new PageImpl<>(java.util.List.of(customer("alex@example.com")), pageable, 2);
		when(customerRepository.findAll(pageable)).thenReturn(customers);

		Page<CustomerResponse> result = customerService.getCustomers(pageable);

		assertEquals(1, result.getNumberOfElements());
		assertEquals(2, result.getTotalElements());
		assertEquals("alex@example.com", result.getContent().getFirst().email());
	}

	@Test
	void getCustomerOrderHistoryValidatesCustomerAndDelegatesPagination() {
		Pageable pageable = PageRequest.of(1, 5);
		Customer customer = customer("alex@example.com");
		when(customerRepository.findById(4L)).thenReturn(Optional.of(customer));
		when(customerRepository.findById(5L)).thenReturn(Optional.empty());
		Page<OrderResponse> orders = Page.empty(pageable);
		when(orderQueryService.getOrdersByCustomerId(4L, pageable)).thenReturn(orders);

		assertEquals(orders, customerService.getCustomerOrderHistory(4L, pageable));
		assertThrows(ResourceNotFoundException.class,
				() -> customerService.getCustomerOrderHistory(5L, pageable));
		verify(orderQueryService).getOrdersByCustomerId(4L, pageable);
		verify(orderQueryService, never()).getOrdersByCustomerId(5L, pageable);
	}

	private Customer customer(String email) {
		Customer customer = new Customer("Alex Doe", email, "12345");
		customer.setId(1L);
		customer.setCreatedAt(LocalDateTime.parse("2026-01-02T03:04:05"));
		return customer;
	}
}
