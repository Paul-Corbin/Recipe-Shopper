package com.example.recipe_shopper.recipe;

import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import com.example.recipe_shopper.api.PageResponse;
import com.example.recipe_shopper.auth.UserPrincipal;

/** Turns recipes into summaries, each saying whether it's in the viewer's My Recipes (null when signed out). */
@Component
public class RecipeSummaries {

	private final MyRecipes myRecipes;

	public RecipeSummaries(MyRecipes myRecipes) {
		this.myRecipes = myRecipes;
	}

	public List<RecipeSummary> of(List<Recipe> recipes, UserPrincipal viewer) {
		if (viewer == null) {
			return recipes.stream().map(recipe -> RecipeSummary.of(recipe, null)).toList();
		}
		Set<Long> inMine = myRecipes.containing(viewer.id(), recipes.stream().map(Recipe::getId).toList());
		return recipes.stream().map(recipe -> RecipeSummary.of(recipe, inMine.contains(recipe.getId()))).toList();
	}

	public PageResponse<RecipeSummary> page(Page<Recipe> found, UserPrincipal viewer) {
		List<RecipeSummary> items = of(found.getContent(), viewer);
		return new PageResponse<>(items, found.getNumber() + 1, found.getSize(), found.getTotalElements(),
				found.getTotalPages());
	}
}
