package com.example.recipe_shopper.recipe;

/**
 * A recipe as its card and preview show it: no ingredients or steps.
 * inMyRecipes is null when nobody is signed in.
 */
public record RecipeSummary(Long id, Long ownerId, String name, String description, String imageUrl,
		Integer prepMinutes, Integer cookMinutes, Integer servings, boolean isPrivate, Boolean inMyRecipes) {

	public static RecipeSummary of(Recipe recipe, Boolean inMyRecipes) {
		return new RecipeSummary(recipe.getId(), recipe.getOwner().getId(), recipe.getName(),
				recipe.getDescription(), recipe.getImageUrl(), recipe.getPrepMinutes(), recipe.getCookMinutes(),
				recipe.getServings(), recipe.isPrivate(), inMyRecipes);
	}
}
