package com.example.recipe_shopper.recipe;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.api.PageResponse;
import com.example.recipe_shopper.auth.UserPrincipal;
import com.example.recipe_shopper.recipe.RecipeRequests.UpdateRecipeRequest;

import jakarta.validation.Valid;

/**
 * Recipes: every recipe for everyone (Discover Recipes), one recipe's page, and
 * the signed-in user's My Recipes. Lists take page (from 1), size (default 18,
 * max 50), search (by name, any case) and sort (newest, oldest or name).
 *
 * Private recipes are only for their owner: to anyone else they don't exist.
 * For a signed-in user, each recipe says whether it's in their My Recipes.
 */
@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

	static final int DEFAULT_PAGE_SIZE = 18;
	static final int MAX_PAGE_SIZE = 50;

	private final RecipeRepository recipes;
	private final MyRecipes myRecipes;

	public RecipeController(RecipeRepository recipes, MyRecipes myRecipes) {
		this.recipes = recipes;
		this.myRecipes = myRecipes;
	}

	private static PageRequest pageRequest(int page, int size, String sort) {
		return PageRequest.of(Math.max(page, 1) - 1, Math.clamp(size, 1, MAX_PAGE_SIZE), RecipeSort.parse(sort).sort());
	}

	/** The page as summaries, each saying whether it's in the viewer's My Recipes (null when signed out). */
	private PageResponse<RecipeSummary> summaries(Page<Recipe> found, UserPrincipal viewer) {
		if (viewer == null) {
			return PageResponse.of(found, recipe -> RecipeSummary.of(recipe, null));
		}
		List<Long> ids = found.getContent().stream().map(Recipe::getId).toList();
		Set<Long> inMine = myRecipes.containing(viewer.id(), ids);
		return PageResponse.of(found, recipe -> RecipeSummary.of(recipe, inMine.contains(recipe.getId())));
	}

	/** A recipe the viewer may see, or 404. */
	private Recipe visibleRecipe(Long recipeId, UserPrincipal viewer) {
		Long viewerId = viewer == null ? null : viewer.id();
		return recipes.findById(recipeId)
				.filter(recipe -> recipe.isVisibleTo(viewerId))
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That recipe doesn't exist..."));
	}

	/** One page of all recipes the viewer may see. */
	@GetMapping
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> list(@AuthenticationPrincipal UserPrincipal viewer,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "newest") String sort) {
		long viewerId = viewer == null ? RecipeRepository.NOBODY : viewer.id();
		return summaries(recipes.findVisible(viewerId, search.trim(), pageRequest(page, size, sort)), viewer);
	}

	/** One whole recipe, with ingredients and steps. */
	@GetMapping("/{recipeId:\\d+}")
	@Transactional(readOnly = true)
	public RecipeDetail get(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId) {
		Recipe recipe = visibleRecipe(recipeId, viewer);
		Boolean inMine = viewer == null ? null : myRecipes.containing(viewer.id(), List.of(recipeId)).contains(recipeId);
		return RecipeDetail.of(recipe, inMine);
	}

	/** Public/Private, for the recipe's owner only. */
	@PatchMapping("/{recipeId:\\d+}")
	@Transactional
	public RecipeSummary update(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId,
			@Valid @RequestBody UpdateRecipeRequest body) {
		Recipe recipe = visibleRecipe(recipeId, viewer);
		if (!recipe.getOwner().getId().equals(viewer.id())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Only the recipe's owner can change that...");
		}
		recipe.setPrivate(body.isPrivate());
		boolean inMine = myRecipes.containing(viewer.id(), List.of(recipeId)).contains(recipeId);
		return RecipeSummary.of(recipe, inMine);
	}

	/** One page of the signed-in user's My Recipes. */
	@GetMapping("/mine")
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> mine(@AuthenticationPrincipal UserPrincipal principal,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "newest") String sort) {
		Page<Recipe> found = myRecipes.page(principal.id(), search.trim(), pageRequest(page, size, sort));
		return PageResponse.of(found, recipe -> RecipeSummary.of(recipe, true));
	}

	/** Adds any recipe the user may see to their My Recipes. */
	@PutMapping("/mine/{recipeId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void addToMine(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long recipeId) {
		myRecipes.add(principal.id(), recipeId);
	}

	/** Takes a recipe out of the signed-in user's My Recipes. */
	@DeleteMapping("/mine/{recipeId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeFromMine(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long recipeId) {
		myRecipes.remove(principal.id(), recipeId);
	}
}
