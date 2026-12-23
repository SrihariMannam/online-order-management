package com.example.ordermanagement.exception;

import java.time.OffsetDateTime;
import java.util.Map;

public record ErrorResponse(
		OffsetDateTime timestamp,
		int status,
		String message,
		String path,
		Map<String, String> fieldErrors) {

	public ErrorResponse {
		fieldErrors = fieldErrors == null ? Map.of() : Map.copyOf(fieldErrors);
	}
}
