package com.example.recipe_shopper.recipe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.PageResponse;
import com.example.recipe_shopper.auth.UserPrincipal;

/**
 * Recipes: every recipe for everyone (Discover Recipes), and the signed-in
 * user's My Recipes. Both take page (from 1), size (default 18, max 50),
 * search (by name, any case) and sort (newest, oldest or name).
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

	/** One page of all recipes. */
	@GetMapping
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> list(@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "newest") String sort) {
		PageRequest request = pageRequest(page, size, sort);
		Page<Recipe> found = StringUtils.hasText(search)
				? recipes.findByNameContainingIgnoreCase(search.trim(), request)
				: recipes.findAll(request);
		return PageResponse.of(found, RecipeSummary::of);
	}

	/** One page of the signed-in user's My Recipes. */
	@GetMapping("/mine")
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> mine(@AuthenticationPrincipal UserPrincipal principal,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "newest") String sort) {
		return PageResponse.of(myRecipes.page(principal.id(), search.trim(), pageRequest(page, size, sort)),
				RecipeSummary::of);
	}

	/** Adds any recipe to the signed-in user's My Recipes. */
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
