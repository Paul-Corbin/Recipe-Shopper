package com.example.recipe_shopper;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Empties the test database. Test classes that share a Spring context share its
 * in-memory database too, so each one clears it first, in an order the foreign
 * keys allow.
 */
public final class TestDatabase {

	private static final String[] TABLES = {
			"user_saved_lists", "recipe_list_recipes", "recipe_lists",
			"recipe_images", "recipe_ingredients", "recipe_steps", "recipes", "users"};

	private TestDatabase() {
	}

	public static void clear(JdbcTemplate jdbc) {
		for (String table : TABLES) {
			jdbc.update("delete from " + table);
		}
	}
}
