package com.example.recipe_shopper.mealdb;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeList;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.recipe.MyRecipes;
import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeImage;
import com.example.recipe_shopper.recipe.RecipeImageRepository;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Development only: when app.mealdb.import is true, fetches app.mealdb.count
 * meals (100 by default) from TheMealDB's free API, with their photos, and
 * saves them as public recipes owned by a "mealdb_chef" user nobody can sign
 * in as. Runs once: when mealdb_chef already has recipes it does nothing, so
 * turn it off again afterwards. Nothing is written to files; a failed download
 * is logged and the app starts anyway.
 *
 * To import again from scratch, delete mealdb_chef's recipes (and the user).
 */
@Component
@Order(3)
@ConditionalOnBooleanProperty("app.mealdb.import")
public class MealDbImporter implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(MealDbImporter.class);

	static final String CHEF = "mealdb_chef";
	/** Photos the app serves, like uploads (RecipeController.IMAGE_TYPES), and the same size limit */
	private static final List<String> IMAGE_TYPES = List.of("image/jpeg", "image/png", "image/webp", "image/gif");

	private final RecipeRepository recipes;
	private final RecipeImageRepository images;
	private final RecipeListRepository lists;
	private final UserRepository users;
	private final MyRecipes myRecipes;
	private final PasswordEncoder passwordEncoder;
	private final TransactionTemplate transaction;
	private final JsonMapper json;
	private final String baseUrl;
	private final int count;
	private final HttpClient http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	public MealDbImporter(RecipeRepository recipes, RecipeImageRepository images, RecipeListRepository lists,
			UserRepository users, MyRecipes myRecipes, PasswordEncoder passwordEncoder,
			TransactionTemplate transaction, JsonMapper json,
			@Value("${app.mealdb.base-url}") String baseUrl,
			@Value("${app.mealdb.count:100}") int count) {
		this.recipes = recipes;
		this.images = images;
		this.lists = lists;
		this.users = users;
		this.myRecipes = myRecipes;
		this.passwordEncoder = passwordEncoder;
		this.transaction = transaction;
		this.json = json;
		this.baseUrl = baseUrl.replaceAll("/$", "");
		this.count = Math.clamp(count, 1, 500);
	}

	/** A downloaded photo, or null when there isn't a usable one. */
	private record Photo(String contentType, byte[] data) {
	}

	@Override
	public void run(ApplicationArguments args) {
		boolean alreadyImported = users.findByUsernameIgnoreCase(CHEF)
				.map(chef -> recipes.existsByOwnerId(chef.getId()))
				.orElse(false);
		if (alreadyImported) {
			log.info("TheMealDB recipes are already imported; set app.mealdb.import=false to skip this check");
			return;
		}
		try {
			log.info("Importing {} recipes from TheMealDB...", count);
			List<MealDbMeal> meals = fetchMeals();
			Map<String, Photo> photos = new LinkedHashMap<>();
			for (MealDbMeal meal : meals) {
				photos.put(meal.id(), fetchPhoto(meal.imageUrl()));
			}
			int saved = transaction.execute(status -> save(meals, photos));
			long withPhotos = photos.values().stream().filter(photo -> photo != null).count();
			log.info("Imported {} recipes from TheMealDB ({} with photos)", saved, withPhotos);
		} catch (IOException | RuntimeException e) {
			log.warn("Couldn't import from TheMealDB, so nothing was imported: {}", e.toString());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/** Meals by first letter (a, b, c...) until there are enough; each letter is one request. */
	private List<MealDbMeal> fetchMeals() throws IOException, InterruptedException {
		Map<String, MealDbMeal> found = new LinkedHashMap<>();
		for (char letter = 'a'; letter <= 'z' && found.size() < count; letter++) {
			String body = get(baseUrl + "/search.php?f=" + letter, "application/json");
			Map<String, List<Map<String, Object>>> page = json.readValue(body, new TypeReference<>() {
			});
			List<Map<String, Object>> meals = page.get("meals");
			if (meals == null) {
				continue;
			}
			for (Map<String, Object> raw : meals) {
				MealDbMeal meal = MealDbMeal.from(raw);
				if (meal != null && found.size() < count) {
					found.putIfAbsent(meal.id(), meal);
				}
			}
		}
		return new ArrayList<>(found.values());
	}

	private String get(String url, String accept) throws IOException, InterruptedException {
		HttpResponse<String> response = http.send(request(url, accept), HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) {
			throw new IOException("GET " + url + " answered " + response.statusCode());
		}
		return response.body();
	}

	private static HttpRequest request(String url, String accept) {
		return HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(20))
				.header("Accept", accept)
				.header("User-Agent", "recipe-shopper-dev-import")
				.build();
	}

	/** The meal's photo if it's a JPEG, PNG, WebP or GIF of at most 5 MB; otherwise the recipe has none. */
	private Photo fetchPhoto(String url) throws InterruptedException {
		if (url == null || !url.startsWith("http")) {
			return null;
		}
		try {
			HttpResponse<byte[]> response = http.send(request(url, "image/*"), HttpResponse.BodyHandlers.ofByteArray());
			String type = response.headers().firstValue("Content-Type").orElse("").split(";")[0].trim().toLowerCase();
			if (response.statusCode() != 200 || !IMAGE_TYPES.contains(type) || response.body().length == 0
					|| response.body().length > RecipeImage.MAX_BYTES) {
				log.debug("Skipping photo {} ({}, {})", url, response.statusCode(), type);
				return null;
			}
			return new Photo(type, response.body());
		} catch (IOException e) {
			log.debug("Skipping photo {}: {}", url, e.toString());
			return null;
		}
	}

	/** Saves the meals as mealdb_chef's public recipes, in their My Recipes; returns how many. */
	private int save(List<MealDbMeal> meals, Map<String, Photo> photos) {
		User chef = users.findByUsernameIgnoreCase(CHEF).orElseGet(() -> users.save(
				// A random password nobody knows
				new User(CHEF, CHEF + "@example.com", passwordEncoder.encode(UUID.randomUUID().toString()))));
		RecipeList chefsRecipes = lists.findByOwnerIdAndKind(chef.getId(), ListKind.MY_RECIPES)
				.orElseGet(() -> myRecipes.create(chef));
		for (MealDbMeal meal : meals) {
			Recipe recipe = new Recipe(chef, meal.name());
			recipe.setDescription(meal.description());
			recipe.getIngredients().addAll(meal.ingredients());
			recipe.getSteps().addAll(meal.steps());
			recipes.save(recipe);
			Photo photo = photos.get(meal.id());
			if (photo != null) {
				images.save(new RecipeImage(recipe, photo.contentType(), photo.data()));
				recipe.setImageUrl("/api/recipes/" + recipe.getId() + "/image");
			}
			chefsRecipes.getRecipes().add(recipe);
		}
		return meals.size();
	}
}
