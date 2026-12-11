package com.example.recipe_shopper.recipe;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies for {@link RecipeController}. */
public final class RecipeRequests {

	private RecipeRequests() {
	}

	/**
	 * New Recipe: everything but the picture, which comes as its own part of the
	 * upload. isPrivate left out means private.
	 */
	public record CreateRecipeRequest(
			@NotBlank(message = "Please enter a recipe title...")
			@Size(max = 255, message = "That title is too long (255 characters at most)...")
			String name,
			@Size(max = 5000, message = "That description is too long (5000 characters at most)...")
			String description,
			@Min(value = 0, message = "Prep time can't be negative...")
			@Max(value = 100000, message = "That prep time is too long...")
			Integer prepMinutes,
			@Min(value = 0, message = "Cook time can't be negative...")
			@Max(value = 100000, message = "That cook time is too long...")
			Integer cookMinutes,
			@Min(value = 1, message = "Servings must be at least 1...")
			@Max(value = 1000, message = "That's too many servings...")
			Integer servings,
			@Size(max = 100, message = "That's too many ingredients (100 at most)...")
			List<@Valid @NotNull IngredientRequest> ingredients,
			@Size(max = 100, message = "That's too many steps (100 at most)...")
			List<@NotBlank(message = "Steps can't be empty...")
				@Size(max = 5000, message = "That step is too long (5000 characters at most)...") String> steps,
			Boolean isPrivate) {
	}

	/** One ingredient line; amount is null when left blank. */
	public record IngredientRequest(
			@DecimalMin(value = "0", message = "Ingredient amounts can't be negative...")
			BigDecimal amount,
			@Size(max = 50, message = "That ingredient size is too long (50 characters at most)...")
			String size,
			@NotBlank(message = "Every ingredient needs a name...")
			@Size(max = 255, message = "That ingredient name is too long...")
			String name,
			@Size(max = 255, message = "That ingredient prep is too long...")
			String prep) {
	}

	/** Public/Private on the owner's own recipe. */
	public record UpdateRecipeRequest(@NotNull(message = "Please say whether the recipe is private...") Boolean isPrivate) {
	}
}
