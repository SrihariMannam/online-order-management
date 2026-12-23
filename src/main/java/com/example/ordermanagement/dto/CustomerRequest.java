package com.example.ordermanagement.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
	@NotBlank(message = "Name is required")
	@Size(max = 150, message = "Name must not exceed 150 characters")
	String name,
	@NotBlank(message = "Email is required")
	@Email(message = "Email must be valid")
	@Size(max = 254, message = "Email must not exceed 254 characters")
	String email,
	@NotBlank(message = "Phone is required")
	@Size(max = 30, message = "Phone must not exceed 30 characters")
	String phone) {
}
