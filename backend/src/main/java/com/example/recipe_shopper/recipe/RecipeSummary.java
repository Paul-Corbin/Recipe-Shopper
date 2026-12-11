package com.example.recipe_shopper.recipe;

/** A recipe as its card shows it: no ingredients or steps. */
public record RecipeSummary(Long id, Long ownerId, String name, String description, String imageUrl,
		Integer prepMinutes, Integer cookMinutes, Integer servings) {

	public static RecipeSummary of(Recipe recipe) {
		return new RecipeSummary(recipe.getId(), recipe.getOwner().getId(), recipe.getName(),
				recipe.getDescription(), recipe.getImageUrl(), recipe.getPrepMinutes(), recipe.getCookMinutes(),
				recipe.getServings());
	}
}
