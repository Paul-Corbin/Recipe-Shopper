package com.example.recipe_shopper.list;

/** One of your own lists in a recipe's "Add to List" checklist, and whether the recipe is in it. */
public record ListChoice(Long id, String name, boolean isPrivate, boolean isFavorites, boolean containsRecipe) {
}
