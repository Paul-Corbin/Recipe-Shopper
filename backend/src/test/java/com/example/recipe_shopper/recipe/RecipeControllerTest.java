package com.example.recipe_shopper.recipe;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.example.recipe_shopper.TestDatabase;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecipeControllerTest {

	@Autowired private MockMvc mvc;
	@Autowired private RecipeRepository recipes;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private UserRepository users;

	/** 40 recipes, "Recipe 1" (oldest) to "Recipe 40" (newest); every 4th is a soup. */
	@BeforeEach
	void addRecipes() {
		TestDatabase.clear(jdbc);
		User ana = users.save(new User("ana", "ana@example.com", "hash"));
		for (int i = 1; i <= 40; i++) {
			Recipe recipe = new Recipe(ana, "Recipe " + i + (i % 4 == 0 ? " Soup" : ""));
			recipe.setDescription("Number " + i);
			recipe.setPrepMinutes(10);
			recipes.save(recipe);
		}
	}

	@Test
	void firstPageIsTheNewest18AndNeedsNoSignIn() throws Exception {
		mvc.perform(get("/api/recipes"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(18)))
				.andExpect(jsonPath("$.items[0].name").value("Recipe 40 Soup"))
				.andExpect(jsonPath("$.items[0].description").value("Number 40"))
				.andExpect(jsonPath("$.items[0].prepMinutes").value(10))
				.andExpect(jsonPath("$.items[0].ownerId").isNumber())
				.andExpect(jsonPath("$.items[17].name").value("Recipe 23"))
				.andExpect(jsonPath("$.page").value(1))
				.andExpect(jsonPath("$.size").value(18))
				.andExpect(jsonPath("$.totalItems").value(40))
				.andExpect(jsonPath("$.totalPages").value(3));
	}

	@Test
	void lastPageHasTheRest() throws Exception {
		mvc.perform(get("/api/recipes").param("page", "3"))
				.andExpect(jsonPath("$.items", hasSize(4)))
				.andExpect(jsonPath("$.items[3].name").value("Recipe 1"))
				.andExpect(jsonPath("$.page").value(3));
	}

	@Test
	void searchIsByNameIgnoringCase() throws Exception {
		mvc.perform(get("/api/recipes").param("search", " SOUP "))
				.andExpect(jsonPath("$.items", hasSize(10)))
				.andExpect(jsonPath("$.items[0].name").value("Recipe 40 Soup"))
				.andExpect(jsonPath("$.totalItems").value(10))
				.andExpect(jsonPath("$.totalPages").value(1));
		mvc.perform(get("/api/recipes").param("search", "nothing like this"))
				.andExpect(jsonPath("$.items", hasSize(0)))
				.andExpect(jsonPath("$.totalPages").value(0));
	}

	@Test
	void sizeIsCappedAndBadPagesAreSafe() throws Exception {
		mvc.perform(get("/api/recipes").param("size", "1000"))
				.andExpect(jsonPath("$.size").value(50))
				.andExpect(jsonPath("$.items", hasSize(40)));
		mvc.perform(get("/api/recipes").param("page", "0"))
				.andExpect(jsonPath("$.page").value(1));
		mvc.perform(get("/api/recipes").param("page", "99"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(0)));
	}

	@Test
	void sortByOldestOrName() throws Exception {
		mvc.perform(get("/api/recipes").param("sort", "oldest"))
				.andExpect(jsonPath("$.items[0].name").value("Recipe 1"));
		// A to Z as text: "Recipe 1", "Recipe 10", "Recipe 11", ...
		mvc.perform(get("/api/recipes").param("sort", "name"))
				.andExpect(jsonPath("$.items[0].name").value("Recipe 1"))
				.andExpect(jsonPath("$.items[1].name").value("Recipe 10"));
		mvc.perform(get("/api/recipes").param("sort", "NEWEST"))
				.andExpect(jsonPath("$.items[0].name").value("Recipe 40 Soup"));
		mvc.perform(get("/api/recipes").param("sort", "sideways"))
				.andExpect(status().isBadRequest());
	}
}
