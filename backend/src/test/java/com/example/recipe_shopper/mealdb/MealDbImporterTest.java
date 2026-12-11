package com.example.recipe_shopper.mealdb;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeImageRepository;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Runs the import against a small local stand-in for TheMealDB (no internet):
 * letter "a" has three meals, one of whose photos is missing; count is 2.
 */
@SpringBootTest(properties = {"app.mealdb.import=true", "app.mealdb.count=2",
		"spring.datasource.url=jdbc:h2:mem:mealdb_import;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE"})
@ActiveProfiles("test")
class MealDbImporterTest {

	private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
	private static final HttpServer server = start();

	private static HttpServer start() {
		try {
			HttpServer stub = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
			stub.createContext("/api/search.php", exchange -> {
				boolean letterA = "f=a".equals(exchange.getRequestURI().getQuery());
				send(exchange, 200, "application/json", (letterA ? mealsForA() : "{\"meals\":null}")
						.getBytes(StandardCharsets.UTF_8));
			});
			stub.createContext("/photos/ok.jpg", exchange -> send(exchange, 200, "image/jpeg", PHOTO));
			stub.createContext("/photos/missing.jpg", exchange -> send(exchange, 404, "text/plain", new byte[0]));
			stub.start();
			return stub;
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String base() {
		return "http://localhost:" + server.getAddress().getPort();
	}

	private static String mealsForA() {
		return """
				{"meals":[
				 {"idMeal":"1","strMeal":"Apple Crumble","strCategory":"Dessert","strArea":"British",
				  "strInstructions":"Bake it.","strMealThumb":"%1$s/photos/ok.jpg",
				  "strIngredient1":"Apples","strMeasure1":"4 large"},
				 {"idMeal":"2","strMeal":"Arrabiata","strCategory":"Pasta","strArea":"Italian",
				  "strInstructions":"Boil.\\r\\nSauce.","strMealThumb":"%1$s/photos/missing.jpg",
				  "strIngredient1":"Penne","strMeasure1":"500g"},
				 {"idMeal":"3","strMeal":"Ayam Percik","strCategory":"Chicken","strArea":"Malaysian",
				  "strInstructions":"Grill.","strMealThumb":"%1$s/photos/ok.jpg"}
				]}""".formatted(base());
	}

	private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
		exchange.getResponseHeaders().set("Content-Type", type);
		exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
		try (OutputStream out = exchange.getResponseBody()) {
			out.write(body);
		}
	}

	@DynamicPropertySource
	static void stubUrl(DynamicPropertyRegistry registry) {
		registry.add("app.mealdb.base-url", () -> base() + "/api");
	}

	@AfterAll
	static void stop() {
		server.stop(0);
	}

	@Autowired private MealDbImporter importer;
	@Autowired private UserRepository users;
	@Autowired private RecipeRepository recipes;
	@Autowired private RecipeImageRepository images;
	@Autowired private RecipeListRepository lists;

	@Test
	@Transactional
	void importsCountMealsWithTheirPhotosOnce() throws Exception {
		User chef = users.findByUsername(MealDbImporter.CHEF).orElseThrow();
		List<Recipe> imported = recipes.findByOwnerId(chef.getId(), Pageable.unpaged()).getContent();
		assertThat(imported).extracting(Recipe::getName).containsExactlyInAnyOrder("Apple Crumble", "Arrabiata");

		Recipe crumble = imported.stream().filter(r -> r.getName().equals("Apple Crumble")).findFirst().orElseThrow();
		assertThat(crumble.isPrivate()).isFalse();
		assertThat(crumble.getDescription()).isEqualTo("British · Dessert. Imported from TheMealDB for testing.");
		assertThat(crumble.getIngredients()).singleElement().satisfies(ingredient -> {
			assertThat(ingredient.getName()).isEqualTo("Apples");
			assertThat(ingredient.getSize()).isEqualTo("large");
		});
		assertThat(crumble.getImageUrl()).isEqualTo("/api/recipes/" + crumble.getId() + "/image");
		assertThat(images.findById(crumble.getId())).hasValueSatisfying(image -> {
			assertThat(image.getContentType()).isEqualTo("image/jpeg");
			assertThat(image.getData()).isEqualTo(PHOTO);
		});

		Recipe arrabiata = imported.stream().filter(r -> r.getName().equals("Arrabiata")).findFirst().orElseThrow();
		assertThat(arrabiata.getImageUrl()).isNull();
		assertThat(arrabiata.getSteps()).containsExactly("Boil.", "Sauce.");

		assertThat(lists.findByOwnerIdAndKind(chef.getId(), ListKind.MY_RECIPES).orElseThrow().getRecipes())
				.hasSize(2);

		// A second run (e.g. a restart with the import still on) changes nothing
		importer.run(new DefaultApplicationArguments());
		assertThat(recipes.findByOwnerId(chef.getId(), Pageable.unpaged()).getContent()).hasSize(2);
	}
}
