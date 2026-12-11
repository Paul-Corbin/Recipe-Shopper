package com.example.recipe_shopper.recipe;

import java.util.List;

/** A whole recipe, for its own page: the summary plus ingredients and steps. */
public record RecipeDetail(RecipeSummary summary, List<Ingredient> ingredients, List<String> steps) {

	public static RecipeDetail of(Recipe recipe, Boolean inMyRecipes) {
		return new RecipeDetail(RecipeSummary.of(recipe, inMyRecipes),
				List.copyOf(recipe.getIngredients()), List.copyOf(recipe.getSteps()));
	}
}
