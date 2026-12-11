package com.example.recipe_shopper.list;

import java.util.List;

import com.example.recipe_shopper.recipe.RecipeSummary;

/**
 * A list as My Lists and Discover Lists show it: its details, how many recipes
 * the viewer can see in it, and the first few of those (newest first) for its
 * row of cards. isSaved is whether the viewer saved it (null when signed out).
 */
public record ListSummary(Long id, Long ownerId, String ownerUsername, String name, boolean isPrivate,
		boolean isFavorites, Boolean isSaved, long recipeCount, List<RecipeSummary> recipes) {
}
