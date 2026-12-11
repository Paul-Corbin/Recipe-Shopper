package com.example.recipe_shopper.list;

/**
 * Lists the app keeps for each user behind the scenes. They never show on My
 * Lists or Discover Lists. Ordinary lists have no kind (null), so the unique
 * (owner, kind) key allows any number of those but only one of each kind here.
 */
public enum ListKind {
	/** The user's My Recipes: recipes they made, plus others' they added. */
	MY_RECIPES
}
