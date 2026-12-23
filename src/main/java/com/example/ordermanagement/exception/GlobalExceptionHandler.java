package com.example.ordermanagement.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(
			ResourceNotFoundException exception, HttpServletRequest request) {
		return response(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
	public ResponseEntity<ErrorResponse> handleConflict(Exception exception, HttpServletRequest request) {
		String message = exception instanceof ConflictException
				? exception.getMessage()
				: "A record with the supplied unique value already exists";
		return response(HttpStatus.CONFLICT, message, request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(
			MethodArgumentNotValidException exception, HttpServletRequest request) {
		Map<String, String> fieldErrors = new TreeMap<>();
		for (FieldError error : exception.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return response(HttpStatus.BAD_REQUEST, "Request validation failed", request, fieldErrors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolation(
			ConstraintViolationException exception, HttpServletRequest request) {
		Map<String, String> fieldErrors = new TreeMap<>();
		exception.getConstraintViolations().forEach(violation ->
				fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));
		return response(HttpStatus.BAD_REQUEST, "Request validation failed", request, fieldErrors);
	}

	@ExceptionHandler({
		HttpMessageNotReadableException.class,
		MissingServletRequestParameterException.class,
		MethodArgumentTypeMismatchException.class
	})
	public ResponseEntity<ErrorResponse> handleBadRequest(Exception exception, HttpServletRequest request) {
		return response(HttpStatus.BAD_REQUEST, "Request is missing or contains invalid input", request, Map.of());
	}

	private ResponseEntity<ErrorResponse> response(
			HttpStatus status, String message, HttpServletRequest request, Map<String, String> fieldErrors) {
		ErrorResponse body = new ErrorResponse(
				OffsetDateTime.now(), status.value(), message, request.getRequestURI(), fieldErrors);
		return ResponseEntity.status(status).body(body);
	}
}
