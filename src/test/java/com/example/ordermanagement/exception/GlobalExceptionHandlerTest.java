package com.example.ordermanagement.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void mapsResourceNotFoundTo404() {
		var response = handler.handleNotFound(new ResourceNotFoundException("Customer missing"), request());

		assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
		assertEquals("Customer missing", response.getBody().message());
		assertEquals("/api/customers/9", response.getBody().path());
	}

	@Test
	void mapsConflictAndUniqueConstraintViolationTo409WithoutDatabaseDetails() {
		var duplicate = handler.handleConflict(new ConflictException("Duplicate email"), request());
		var constraint = handler.handleConflict(new DataIntegrityViolationException("raw database detail"), request());

		assertEquals(HttpStatus.CONFLICT, duplicate.getStatusCode());
		assertEquals("Duplicate email", duplicate.getBody().message());
		assertEquals(HttpStatus.CONFLICT, constraint.getStatusCode());
		assertFalse(constraint.getBody().message().contains("raw database detail"));
	}

	@Test
	void mapsBeanValidationFieldsTo400() {
		BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "customerRequest");
		bindingResult.addError(new FieldError("customerRequest", "email", "Email must be valid"));
		MethodArgumentNotValidException exception = new MethodArgumentNotValidException(null, bindingResult);

		var response = handler.handleValidation(exception, request());

		assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
		assertEquals(Map.of("email", "Email must be valid"), response.getBody().fieldErrors());
	}

	private HttpServletRequest request() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRequestURI("/api/customers/9");
		return request;
	}
}
