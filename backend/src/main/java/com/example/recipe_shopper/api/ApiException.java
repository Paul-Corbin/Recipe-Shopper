package com.example.recipe_shopper.api;

import org.springframework.http.HttpStatus;

/** Thrown by controllers to answer with a status and a message for the user. */
public class ApiException extends RuntimeException {

	private final HttpStatus status;

	public ApiException(HttpStatus status, String message) {
		super(message);
		this.status = status;
	}

	public HttpStatus getStatus() {
		return status;
	}
}
