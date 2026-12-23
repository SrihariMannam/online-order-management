package com.example.ordermanagement.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.ordermanagement.entity.Customer;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
class CustomerRepositoryTest {

	@Autowired
	private CustomerRepository customerRepository;

	@Test
	void savesAndFindsCustomerByEmailWithCreatedAt() {
		Customer saved = customerRepository.saveAndFlush(new Customer("Alex Doe", "alex@example.com", "12345"));

		Customer found = customerRepository.findByEmail("alex@example.com").orElseThrow();

		assertEquals(saved.getId(), found.getId());
		assertEquals("Alex Doe", found.getName());
		assertTrue(found.getCreatedAt() != null);
		assertTrue(customerRepository.existsByEmail("alex@example.com"));
	}

	@Test
	void supportsPagedCustomerRetrieval() {
		customerRepository.saveAll(List.of(
				new Customer("Alex", "alex@example.com", "111"),
				new Customer("Sam", "sam@example.com", "222"),
				new Customer("Taylor", "taylor@example.com", "333")));

		Page<Customer> firstPage = customerRepository.findAll(PageRequest.of(0, 2));

		assertEquals(2, firstPage.getNumberOfElements());
		assertEquals(3, firstPage.getTotalElements());
	}
}
