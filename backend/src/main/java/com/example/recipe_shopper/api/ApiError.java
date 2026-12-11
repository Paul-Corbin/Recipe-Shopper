package com.example.recipe_shopper.api;

/** The body of every error response: a message the frontend can show as is. */
public record ApiError(String message) {
}
