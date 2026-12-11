package com.example.recipe_shopper.recipe;

import jakarta.validation.constraints.NotNull;

/** Request bodies for {@link RecipeController}. */
public final class RecipeRequests {

	private RecipeRequests() {
	}

	/** Public/Private on the owner's own recipe. */
	public record UpdateRecipeRequest(@NotNull(message = "Please say whether the recipe is private...") Boolean isPrivate) {
	}
}
