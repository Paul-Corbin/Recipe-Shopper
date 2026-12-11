package com.example.recipe_shopper.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeList;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

/**
 * Development only: when app.sample-data is true and there are no recipes yet,
 * adds the same 103 pretend recipes the frontend used to have built in, in the owner's My Recipes
 * (frontend/src/data/sampleRecipes.ts), owned by a "sample_chef" user nobody can sign in as.
 */
@Component
@Order(1)
@ConditionalOnBooleanProperty("app.sample-data")
public class SampleRecipes implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SampleRecipes.class);

	private static final String[] STYLES = {"Garlic", "Lemon", "Spicy", "Honey", "Smoky", "Herb", "Creamy", "Teriyaki", "Cajun", "Pesto"};
	private static final String[] PROTEINS = {"Chicken", "Beef", "Shrimp", "Tofu", "Salmon", "Pork", "Turkey", "Chickpea", "Mushroom", "Lentil"};
	private static final String[] DISHES = {"Pasta", "Tacos", "Stir Fry", "Bowl", "Soup", "Salad", "Skillet", "Curry", "Wraps", "Casserole"};

	private final RecipeRepository recipes;
	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final RecipeListRepository lists;

	public SampleRecipes(RecipeRepository recipes, UserRepository users, PasswordEncoder passwordEncoder,
			RecipeListRepository lists) {
		this.recipes = recipes;
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.lists = lists;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (recipes.count() > 0) {
			return;
		}
		User chef = users.findByUsernameIgnoreCase("sample_chef").orElseGet(() -> users.save(
				// A random password nobody knows
				new User("sample_chef", "sample_chef@example.com", passwordEncoder.encode(UUID.randomUUID().toString()))));

		List<Recipe> samples = new ArrayList<>();
		for (int i = 0; i < 100; i++) {
			String style = STYLES[i % 10];
			String protein = PROTEINS[i / 10];
			String dish = DISHES[(i * 3) % 10];
			samples.add(recipe(chef, style + " " + protein + " " + dish,
					"A quick " + style.toLowerCase() + " " + dish.toLowerCase() + " made with " + protein.toLowerCase() + ".",
					10 + (i % 4) * 5, 15 + (i % 6) * 5));
		}
		// Saved last so they're newest and show first on Home, for checking that long names get cut off
		samples.add(recipe(chef, "Extra Spicy Sriracha Honey Glazed Salmon Rice Bowls with Pickled Cucumbers, Avocado, and Sesame",
				"A long-named test recipe: glazed salmon rice bowls with pickles and avocado.", 15, 20));
		samples.add(recipe(chef, "Grandma's Famous Triple-Layer Chocolate Fudge Brownie Cheesecake with Salted Caramel Drizzle",
				"A long-named test recipe: brownie cheesecake with salted caramel.", 30, 75));
		samples.add(recipe(chef, "Slow-Roasted Garlic and Rosemary Chicken Thighs with Crispy Smashed Potatoes and Lemon Herb Gravy",
				"A long-named test recipe: roasted chicken thighs with smashed potatoes and gravy.", 20, 60));
		recipes.saveAll(samples);
		// Like any user's own recipes, they go in the chef's My Recipes
		RecipeList chefsRecipes = lists.findByOwnerIdAndKind(chef.getId(), ListKind.MY_RECIPES)
				.orElseGet(() -> RecipeList.hidden(chef, ListKind.MY_RECIPES));
		chefsRecipes.getRecipes().addAll(samples);
		lists.save(chefsRecipes);
		log.info("Added {} sample recipes (app.sample-data=true)", samples.size());
	}

	private static Recipe recipe(User owner, String name, String description, int prepMinutes, int cookMinutes) {
		Recipe recipe = new Recipe(owner, name);
		recipe.setDescription(description);
		recipe.setPrepMinutes(prepMinutes);
		recipe.setCookMinutes(cookMinutes);
		return recipe;
	}
}
