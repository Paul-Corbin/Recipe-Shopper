package com.example.recipe_shopper.list;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.api.PageResponse;
import com.example.recipe_shopper.auth.UserPrincipal;
import com.example.recipe_shopper.list.ListRequests.CreateListRequest;
import com.example.recipe_shopper.list.ListRequests.UpdateListRequest;
import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeController;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.recipe.RecipeSort;
import com.example.recipe_shopper.recipe.RecipeSummaries;
import com.example.recipe_shopper.recipe.RecipeSummary;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.validation.Valid;

/**
 * Recipe lists: Discover Lists (every public list), My Lists (your own plus
 * public ones you saved), a list's own page, New List, Public/Private and
 * Save/Remove. Pages of lists take page (from 1), size (default 10, max 50) and
 * search (by name, any case).
 *
 * Private lists are only for their owner, and hidden lists (like My Recipes)
 * for nobody: to anyone else they don't exist. A list's recipes are only those
 * the viewer may see.
 */
@RestController
@RequestMapping("/api/lists")
public class ListController {

	static final int DEFAULT_PAGE_SIZE = 10;
	static final int MAX_PAGE_SIZE = 50;
	/** Recipes sent with each list for its row of cards; the row shows as many as fit. */
	static final int ROW_SIZE = 12;

	/** Favorites first, then A to Z. */
	private static final Sort MY_LISTS_ORDER = Sort.by(Sort.Order.desc("favorites"),
			Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("id"));
	/** Newest first. */
	private static final Sort DISCOVER_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

	private final RecipeListRepository lists;
	private final RecipeRepository recipes;
	private final UserRepository users;
	private final RecipeSummaries summaries;

	public ListController(RecipeListRepository lists, RecipeRepository recipes, UserRepository users,
			RecipeSummaries summaries) {
		this.lists = lists;
		this.recipes = recipes;
		this.users = users;
		this.summaries = summaries;
	}

	private static long viewerId(UserPrincipal viewer) {
		return viewer == null ? RecipeRepository.NOBODY : viewer.id();
	}

	/** An ordinary list the viewer may see, or 404. */
	private RecipeList visibleList(Long listId, UserPrincipal viewer) {
		return lists.findById(listId)
				.filter(list -> list.getKind() == null)
				.filter(list -> !list.isPrivate() || list.getOwner().getId().equals(viewerId(viewer)))
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That list doesn't exist..."));
	}

	/** A list the viewer owns, or 403 (404 if they can't see it at all). */
	private RecipeList ownList(Long listId, UserPrincipal viewer) {
		RecipeList list = visibleList(listId, viewer);
		if (!list.getOwner().getId().equals(viewer.id())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Only the list's owner can change that...");
		}
		return list;
	}

	/** The list with its first few recipes the viewer may see, newest first. */
	private ListSummary summary(RecipeList list, UserPrincipal viewer, boolean isSavedByViewer) {
		Page<Recipe> row = recipes.findInList(list.getId(), viewerId(viewer), "",
				PageRequest.of(0, ROW_SIZE, RecipeSort.NEWEST.sort()));
		return new ListSummary(list.getId(), list.getOwner().getId(), list.getOwner().getUsername(), list.getName(),
				list.isPrivate(), list.isFavorites(), viewer == null ? null : isSavedByViewer,
				row.getTotalElements(), summaries.of(row.getContent(), viewer));
	}

	private PageResponse<ListSummary> page(Page<RecipeList> found, UserPrincipal viewer) {
		User user = viewer == null ? null : users.findById(viewer.id()).orElse(null);
		return PageResponse.of(found, list -> summary(list, viewer,
				user != null && user.getSavedLists().contains(list)));
	}

	private static PageRequest pageRequest(int page, int size, Sort sort) {
		return PageRequest.of(Math.max(page, 1) - 1, Math.clamp(size, 1, MAX_PAGE_SIZE), sort);
	}

	/** Discover Lists: every public list, newest first. */
	@GetMapping
	@Transactional(readOnly = true)
	public PageResponse<ListSummary> discover(@AuthenticationPrincipal UserPrincipal viewer,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(defaultValue = "") String search) {
		return page(lists.findPublic(search.trim(), pageRequest(page, size, DISCOVER_ORDER)), viewer);
	}

	/** My Lists: your own lists (favorites first, then A to Z) and the public ones you saved. */
	@GetMapping("/mine")
	@Transactional(readOnly = true)
	public PageResponse<ListSummary> mine(@AuthenticationPrincipal UserPrincipal viewer,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
			@RequestParam(defaultValue = "") String search) {
		return page(lists.findMine(viewer.id(), search.trim(), pageRequest(page, size, MY_LISTS_ORDER)), viewer);
	}

	/** One list's details (its own page's title and button). */
	@GetMapping("/{listId:\\d+}")
	@Transactional(readOnly = true)
	public ListSummary get(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId) {
		RecipeList list = visibleList(listId, viewer);
		boolean saved = viewer != null && users.findById(viewer.id())
				.map(user -> user.getSavedLists().contains(list)).orElse(false);
		return summary(list, viewer, saved);
	}

	/** One page of a list's recipes (its own page), with the same search and sort as the recipe pages. */
	@GetMapping("/{listId:\\d+}/recipes")
	@Transactional(readOnly = true)
	public PageResponse<RecipeSummary> recipes(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "18") int size,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "newest") String sort) {
		RecipeList list = visibleList(listId, viewer);
		return summaries.page(recipes.findInList(list.getId(), viewerId(viewer), search.trim(),
				RecipeController.pageRequest(page, size, sort)), viewer);
	}

	/** New List: an empty list owned by the signed-in user. */
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@Transactional
	public ListSummary create(@AuthenticationPrincipal UserPrincipal viewer, @Valid @RequestBody CreateListRequest body) {
		RecipeList list = new RecipeList(users.getReferenceById(viewer.id()), body.name().trim());
		list.setPrivate(body.isPrivate() == null || body.isPrivate());
		lists.saveAndFlush(list);
		return summary(list, viewer, false);
	}

	/** Public/Private, for the list's owner only. Making it private takes it off others' My Lists. */
	@PatchMapping("/{listId:\\d+}")
	@Transactional
	public ListSummary update(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId,
			@Valid @RequestBody UpdateListRequest body) {
		RecipeList list = ownList(listId, viewer);
		list.setPrivate(body.isPrivate());
		return summary(list, viewer, false);
	}

	/**
	 * Deletes one of your lists for good: it also leaves everyone's My Lists
	 * who saved it. The recipes in it stay.
	 */
	@DeleteMapping("/{listId:\\d+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void delete(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId) {
		RecipeList list = ownList(listId, viewer);
		lists.unsaveForEveryone(listId);
		lists.delete(list);
	}

	/**
	 * A recipe's "Add to List" checklist: all your own lists (favorites first,
	 * then A to Z), each saying whether the recipe is in it. 404 if you can't
	 * see the recipe.
	 */
	@GetMapping("/mine/for-recipe/{recipeId:\\d+}")
	@Transactional(readOnly = true)
	public List<ListChoice> choices(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long recipeId) {
		visibleRecipe(recipeId, viewer);
		Set<Long> containing = lists.findOwnListIdsContaining(viewer.id(), recipeId);
		return lists.findByOwnerIdAndKindIsNullOrderByFavoritesDescNameAsc(viewer.id()).stream()
				.map(list -> new ListChoice(list.getId(), list.getName(), list.isPrivate(), list.isFavorites(),
						containing.contains(list.getId())))
				.toList();
	}

	/** A recipe the viewer may see, or 404. */
	private Recipe visibleRecipe(Long recipeId, UserPrincipal viewer) {
		return recipes.findById(recipeId)
				.filter(recipe -> recipe.isVisibleTo(viewer.id()))
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That recipe doesn't exist..."));
	}

	/** Put a recipe you can see into one of your lists; adding it twice changes nothing. */
	@PutMapping("/{listId:\\d+}/recipes/{recipeId:\\d+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void addRecipe(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId,
			@PathVariable Long recipeId) {
		RecipeList list = ownList(listId, viewer);
		list.getRecipes().add(visibleRecipe(recipeId, viewer));
	}

	/** Take a recipe out of one of your lists (the recipe itself stays); taking out one that isn't there is fine. */
	@DeleteMapping("/{listId:\\d+}/recipes/{recipeId:\\d+}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void removeRecipe(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId,
			@PathVariable Long recipeId) {
		ownList(listId, viewer).getRecipes().removeIf(recipe -> recipe.getId().equals(recipeId));
	}

	/** Save someone else's public list to My Lists; saving one twice changes nothing. */
	@PutMapping("/{listId:\\d+}/saved")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void save(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId) {
		RecipeList list = visibleList(listId, viewer);
		if (list.getOwner().getId().equals(viewer.id())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "That's your own list; it's already on My Lists.");
		}
		users.findById(viewer.id()).orElseThrow().getSavedLists().add(list);
	}

	/** Take a saved list off My Lists (the list itself stays). */
	@DeleteMapping("/{listId:\\d+}/saved")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void unsave(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long listId) {
		users.findById(viewer.id()).orElseThrow().getSavedLists().removeIf(list -> list.getId().equals(listId));
	}
}
