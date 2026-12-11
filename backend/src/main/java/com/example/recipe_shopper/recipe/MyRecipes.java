package com.example.recipe_shopper.recipe;

import java.util.Collection;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.recipe_shopper.api.ApiException;
import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeList;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

/**
 * Each user's My Recipes: a hidden list (kind MY_RECIPES), found from the user id,
 * holding the recipes they made plus any others they added.
 */
@Service
public class MyRecipes {

	private final RecipeListRepository lists;
	private final RecipeRepository recipes;
	private final UserRepository users;

	public MyRecipes(RecipeListRepository lists, RecipeRepository recipes, UserRepository users) {
		this.lists = lists;
		this.recipes = recipes;
		this.users = users;
	}

	/** Makes a new user's empty My Recipes (at sign-up). */
	@Transactional
	public RecipeList create(User user) {
		return lists.save(RecipeList.hidden(user, ListKind.MY_RECIPES));
	}

	/** A page of the user's My Recipes whose name contains search ("" for all). Empty if they have none yet. */
	@Transactional(readOnly = true)
	public Page<Recipe> page(Long userId, String search, Pageable pageable) {
		return recipes.findInHiddenList(userId, ListKind.MY_RECIPES, search, pageable);
	}

	/** Which of these recipes are in the user's My Recipes. */
	@Transactional(readOnly = true)
	public Set<Long> containing(Long userId, Collection<Long> recipeIds) {
		return recipeIds.isEmpty() ? Set.of() : recipes.findIdsInHiddenList(userId, ListKind.MY_RECIPES, recipeIds);
	}

	/**
	 * Adds a recipe (theirs or anyone's public one); adding one that's already there
	 * changes nothing. Someone else's private recipe answers 404, as if it didn't exist.
	 */
	@Transactional
	public void add(Long userId, Long recipeId) {
		Recipe recipe = recipes.findById(recipeId)
				.filter(found -> found.isVisibleTo(userId))
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That recipe doesn't exist..."));
		listFor(userId).getRecipes().add(recipe);
	}

	/** Takes a recipe out of My Recipes (the recipe itself stays); removing one that isn't there changes nothing. */
	@Transactional
	public void remove(Long userId, Long recipeId) {
		lists.findByOwnerIdAndKind(userId, ListKind.MY_RECIPES)
				.ifPresent(list -> list.getRecipes().removeIf(recipe -> recipe.getId().equals(recipeId)));
	}

	/** The user's My Recipes; made now for accounts from before My Recipes was a list. */
	private RecipeList listFor(Long userId) {
		return lists.findByOwnerIdAndKind(userId, ListKind.MY_RECIPES)
				.orElseGet(() -> create(users.getReferenceById(userId)));
	}
}
