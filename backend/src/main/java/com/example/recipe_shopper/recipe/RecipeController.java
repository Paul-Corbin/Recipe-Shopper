package com.example.recipe_shopper.recipe;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.PageResponse;

/** Recipes for everyone, signed in or not (Discover Recipes). */
@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

	static final int DEFAULT_PAGE_SIZE = 18;
	static final int MAX_PAGE_SIZE = 50;

	/** Newest first; id breaks ties between recipes saved at the same moment. */
	private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

	private final RecipeRepository recipes;

	public RecipeController(RecipeRepository recipes) {
		this.recipes = recipes;
	}

	/**
	 * One page of recipes, newest first. page starts at 1; size is capped at 50;
	 * search, when given, keeps recipes whose name contains it (any case).
	 */
	@GetMapping
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> list(@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(required = false) String search) {
		PageRequest request = PageRequest.of(Math.max(page, 1) - 1, Math.clamp(size, 1, MAX_PAGE_SIZE), NEWEST_FIRST);
		Page<Recipe> found = StringUtils.hasText(search)
				? recipes.findByNameContainingIgnoreCase(search.trim(), request)
				: recipes.findAll(request);
		return PageResponse.of(found, RecipeSummary::of);
	}
}
