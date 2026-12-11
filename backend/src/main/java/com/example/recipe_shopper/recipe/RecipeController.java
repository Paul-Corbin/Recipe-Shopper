package com.example.recipe_shopper.recipe;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.api.PageResponse;
import com.example.recipe_shopper.auth.UserPrincipal;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.recipe.RecipeRequests.CreateRecipeRequest;
import com.example.recipe_shopper.recipe.RecipeRequests.IngredientRequest;
import com.example.recipe_shopper.recipe.RecipeRequests.UpdateRecipeRequest;
import com.example.recipe_shopper.user.UserRepository;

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

	/** Picture types accepted; not SVG, which can carry scripts. */
	static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

	private final RecipeRepository recipes;
	private final RecipeImageRepository images;
	private final UserRepository users;
	private final MyRecipes myRecipes;
	private final RecipeSummaries summaries;
	private final RecipeListRepository recipeLists;

	public RecipeController(RecipeRepository recipes, RecipeImageRepository images, UserRepository users,
			MyRecipes myRecipes, RecipeSummaries summaries, RecipeListRepository recipeLists) {
		this.recipes = recipes;
		this.images = images;
		this.users = users;
		this.myRecipes = myRecipes;
		this.summaries = summaries;
		this.recipeLists = recipeLists;
	}

	/** page starts at 1; size is capped at 50; sort is newest, oldest or name. */
	public static PageRequest pageRequest(int page, int size, String sort) {
		return PageRequest.of(Math.max(page, 1) - 1, Math.clamp(size, 1, MAX_PAGE_SIZE), RecipeSort.parse(sort).sort());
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
		return summaries.page(recipes.findVisible(viewerId, search.trim(), pageRequest(page, size, sort)), viewer);
	}

	/** One whole recipe, with ingredients and steps. */
	@GetMapping("/{recipeId:\\d+}")
	@Transactional(readOnly = true)
	public RecipeDetail get(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId) {
		Recipe recipe = visibleRecipe(recipeId, viewer);
		Boolean inMine = viewer == null ? null : myRecipes.containing(viewer.id(), List.of(recipeId)).contains(recipeId);
		return RecipeDetail.of(recipe, inMine);
	}

	/**
	 * New Recipe: a multipart upload with the recipe as JSON in the "recipe" part
	 * and an optional picture in the "image" part. The signed-in user owns it, it
	 * goes in their My Recipes, and it starts public.
	 */
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public RecipeSummary create(@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestPart("recipe") CreateRecipeRequest body,
			@RequestPart(name = "image", required = false) MultipartFile image) throws IOException {
		if (image != null && !image.isEmpty() && !IMAGE_TYPES.contains(image.getContentType())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Pictures must be JPEG, PNG, WebP or GIF...");
		}

		Recipe recipe = new Recipe(users.getReferenceById(principal.id()), body.name().trim());
		recipe.setDescription(trimToNull(body.description()));
		recipe.setPrepMinutes(body.prepMinutes());
		recipe.setCookMinutes(body.cookMinutes());
		recipe.setServings(body.servings());
		// New recipes are private unless Public is chosen
		recipe.setPrivate(body.isPrivate() == null || body.isPrivate());
		if (body.ingredients() != null) {
			for (IngredientRequest ingredient : body.ingredients()) {
				recipe.getIngredients().add(new Ingredient(ingredient.amount(), trimToNull(ingredient.size()),
						ingredient.name().trim(), trimToNull(ingredient.prep())));
			}
		}
		if (body.steps() != null) {
			body.steps().forEach(step -> recipe.getSteps().add(step.trim()));
		}
		recipes.saveAndFlush(recipe);

		if (image != null && !image.isEmpty()) {
			images.save(new RecipeImage(recipe, image.getContentType(), image.getBytes()));
			recipe.setImageUrl("/api/recipes/" + recipe.getId() + "/image");
		}
		myRecipes.add(principal.id(), recipe.getId());
		return RecipeSummary.of(recipe, true);
	}

	/** A recipe's picture; private recipes' pictures only for their owner. */
	@GetMapping("/{recipeId:\\d+}/image")
	@Transactional(readOnly = true)
	public ResponseEntity<byte[]> image(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId) {
		Recipe recipe = visibleRecipe(recipeId, viewer);
		RecipeImage image = images.findById(recipe.getId())
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That recipe has no picture..."));
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(image.getContentType()))
				// Pictures don't change once uploaded; private so shared caches never keep private recipes' ones
				.cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
				.body(image.getData());
	}

	private static String trimToNull(String text) {
		return text == null || text.isBlank() ? null : text.trim();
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

	/**
	 * Deletes the recipe for good, for its owner only: it leaves every list
	 * (anyone's) and its picture, ingredients and steps go with it.
	 */
	@DeleteMapping("/{recipeId:\\d+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void delete(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId) {
		Recipe recipe = visibleRecipe(recipeId, viewer);
		if (!recipe.getOwner().getId().equals(viewer.id())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Only the recipe's owner can delete it...");
		}
		recipeLists.removeFromAllLists(recipeId);
		images.findById(recipeId).ifPresent(images::delete);
		recipes.delete(recipe);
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
