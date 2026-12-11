package com.example.recipe_shopper.list;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

/**
 * Development only: when app.sample-data is true and nobody has an ordinary list
 * yet, gives the "sample_chef" user (from SampleRecipes) a few public lists of
 * their sample recipes, so Discover Lists has something to show. Runs after
 * SampleRecipes.
 */
@Component
@Order(2)
@ConditionalOnBooleanProperty("app.sample-data")
public class SampleLists implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SampleLists.class);

	private static final String[] NAMES = {"Weeknight Dinners", "Meal Prep", "Comfort Food", "Spicy Stuff",
			"Quick Lunches", "Family Classics", "Budget Meals", "Date Night"};

	private final RecipeListRepository lists;
	private final RecipeRepository recipes;
	private final UserRepository users;

	public SampleLists(RecipeListRepository lists, RecipeRepository recipes, UserRepository users) {
		this.lists = lists;
		this.recipes = recipes;
		this.users = users;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		User chef = users.findByUsernameIgnoreCase("sample_chef").orElse(null);
		if (chef == null || lists.findAll().stream().anyMatch(list -> list.getKind() == null)) {
			return;
		}
		List<Recipe> chefsRecipes = new ArrayList<>(recipes.findAll().stream()
				.filter(recipe -> recipe.getOwner().getId().equals(chef.getId()))
				.toList());
		if (chefsRecipes.isEmpty()) {
			return;
		}
		// The same lists every time
		Random random = new Random(42);
		for (String name : NAMES) {
			RecipeList list = new RecipeList(chef, name);
			list.setPrivate(false);
			Collections.shuffle(chefsRecipes, random);
			list.getRecipes().addAll(chefsRecipes.subList(0, Math.min(chefsRecipes.size(), 6 + random.nextInt(15))));
			lists.save(list);
		}
		log.info("Added {} sample lists (app.sample-data=true)", NAMES.length);
	}
}
