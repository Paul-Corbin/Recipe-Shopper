package com.example.recipe_shopper.recipe;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.recipe_shopper.TestDatabase;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

/** Private recipes, the recipe page, Public/Private and the "in My Recipes" flag. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecipeVisibilityTest {

	@Autowired private MockMvc mvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private UserRepository users;
	@Autowired private RecipeRepository recipes;
	@Autowired private MyRecipes myRecipes;
	@Autowired private PasswordEncoder passwordEncoder;

	private MockHttpSession paul;
	private MockHttpSession ana;
	private Long anasPublic;
	private Long anasPrivate;

	private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	private MockHttpSession signIn(String username) throws Exception {
		return (MockHttpSession) mvc.perform(withCsrf(post("/api/auth/login")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username + "\",\"password\":\"password123\"}"))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	/** Ana has a public "Fish Tacos" (with ingredients and steps) and a private "Secret Stew". */
	@BeforeEach
	void setUp() throws Exception {
		TestDatabase.clear(jdbc);
		users.save(new User("paul", "paul@example.com", passwordEncoder.encode("password123")));
		User anaUser = users.save(new User("ana", "ana@example.com", passwordEncoder.encode("password123")));
		myRecipes.create(anaUser);
		Recipe tacos = new Recipe(anaUser, "Fish Tacos");
		tacos.getIngredients().add(new Ingredient(new BigDecimal("1.5"), "lbs", "cod", "cut into strips"));
		tacos.getSteps().add("Fry the fish.");
		anasPublic = recipes.save(tacos).getId();
		Recipe stew = new Recipe(anaUser, "Secret Stew");
		stew.setPrivate(true);
		anasPrivate = recipes.save(stew).getId();
		myRecipes.add(anaUser.getId(), anasPublic);
		myRecipes.add(anaUser.getId(), anasPrivate);
		paul = signIn("paul");
		ana = signIn("ana");
	}

	@Test
	void privateRecipesOnlyShowToTheirOwner() throws Exception {
		mvc.perform(get("/api/recipes"))
				.andExpect(jsonPath("$.items[*].name").value(contains("Fish Tacos")));
		mvc.perform(get("/api/recipes").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Fish Tacos")));
		mvc.perform(get("/api/recipes").param("sort", "name").session(ana))
				.andExpect(jsonPath("$.items[*].name").value(contains("Fish Tacos", "Secret Stew")))
				.andExpect(jsonPath("$.items[1].isPrivate").value(true));

		mvc.perform(get("/api/recipes/" + anasPrivate)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + anasPrivate).session(paul)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + anasPrivate).session(ana)).andExpect(status().isOk());
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasPrivate)).session(paul)).andExpect(status().isNotFound());
	}

	@Test
	void aRecipeMadePrivateLeavesOthersMyRecipes() throws Exception {
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasPublic)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes/mine").session(paul)).andExpect(jsonPath("$.items", hasSize(1)));

		mvc.perform(withCsrf(patch("/api/recipes/" + anasPublic)).session(ana)
						.contentType(MediaType.APPLICATION_JSON).content("{\"isPrivate\":true}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isPrivate").value(true))
				.andExpect(jsonPath("$.inMyRecipes").value(true));
		mvc.perform(get("/api/recipes/mine").session(paul)).andExpect(jsonPath("$.items", hasSize(0)));
		mvc.perform(get("/api/recipes/mine").session(ana)).andExpect(jsonPath("$.items", hasSize(2)));
	}

	@Test
	void onlyTheOwnerCanChangePublicPrivate() throws Exception {
		mvc.perform(withCsrf(patch("/api/recipes/" + anasPublic)).session(paul)
						.contentType(MediaType.APPLICATION_JSON).content("{\"isPrivate\":true}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Only the recipe's owner can change that..."));
		mvc.perform(withCsrf(patch("/api/recipes/" + anasPublic))
						.contentType(MediaType.APPLICATION_JSON).content("{\"isPrivate\":true}"))
				.andExpect(status().isUnauthorized());
		mvc.perform(withCsrf(patch("/api/recipes/" + anasPublic)).session(ana)
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void inMyRecipesSaysWhetherTheViewerHasIt() throws Exception {
		mvc.perform(get("/api/recipes"))
				.andExpect(jsonPath("$.items[0].inMyRecipes").doesNotExist());
		mvc.perform(get("/api/recipes").session(paul))
				.andExpect(jsonPath("$.items[0].inMyRecipes").value(false));
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasPublic)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes").session(paul))
				.andExpect(jsonPath("$.items[0].inMyRecipes").value(true));
	}

	@Test
	void recipePageHasIngredientsAndSteps() throws Exception {
		mvc.perform(get("/api/recipes/" + anasPublic))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.summary.name").value("Fish Tacos"))
				.andExpect(jsonPath("$.summary.inMyRecipes").doesNotExist())
				.andExpect(jsonPath("$.ingredients[0].amount").value(1.5))
				.andExpect(jsonPath("$.ingredients[0].size").value("lbs"))
				.andExpect(jsonPath("$.ingredients[0].name").value("cod"))
				.andExpect(jsonPath("$.ingredients[0].prep").value("cut into strips"))
				.andExpect(jsonPath("$.steps[0]").value("Fry the fish."));
		mvc.perform(get("/api/recipes/999999")).andExpect(status().isNotFound());
	}
}
