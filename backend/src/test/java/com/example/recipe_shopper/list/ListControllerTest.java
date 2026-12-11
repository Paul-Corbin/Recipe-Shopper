package com.example.recipe_shopper.list;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.example.recipe_shopper.recipe.MyRecipes;
import com.example.recipe_shopper.recipe.Recipe;
import com.example.recipe_shopper.recipe.RecipeRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

/**
 * Ana has a public "Soups" list (a public soup and her private stew), a private
 * "Secret List" and her hidden My Recipes. Paul has "Paul's Favorites" and "Weeknight".
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ListControllerTest {

	@Autowired private MockMvc mvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private UserRepository users;
	@Autowired private RecipeRepository recipes;
	@Autowired private RecipeListRepository lists;
	@Autowired private MyRecipes myRecipes;
	@Autowired private PasswordEncoder passwordEncoder;

	private MockHttpSession paul;
	private MockHttpSession ana;
	private Long soups;
	private Long secret;
	private Long paulsWeeknight;
	private Long soupId;
	private Long stewId;

	private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) throws Exception {
		return withCsrf(request).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private MockHttpSession signIn(String username) throws Exception {
		return (MockHttpSession) mvc.perform(json(post("/api/auth/login"),
						"{\"username\":\"" + username + "\",\"password\":\"password123\"}"))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	@BeforeEach
	void setUp() throws Exception {
		TestDatabase.clear(jdbc);
		User paulUser = users.save(new User("paul", "paul@example.com", passwordEncoder.encode("password123")));
		User anaUser = users.save(new User("ana", "ana@example.com", passwordEncoder.encode("password123")));
		Recipe soup = recipes.save(new Recipe(anaUser, "Lentil Soup"));
		Recipe stew = new Recipe(anaUser, "Secret Stew");
		stew.setPrivate(true);
		recipes.save(stew);
		soupId = soup.getId();
		stewId = stew.getId();

		RecipeList soupsList = new RecipeList(anaUser, "Soups");
		soupsList.setPrivate(false);
		soupsList.getRecipes().add(soup);
		soupsList.getRecipes().add(stew);
		soups = lists.save(soupsList).getId();
		secret = lists.save(new RecipeList(anaUser, "Secret List")).getId();
		myRecipes.create(anaUser);
		myRecipes.add(anaUser.getId(), soup.getId());

		RecipeList favorites = new RecipeList(paulUser, "Paul's Favorites");
		favorites.setFavorites(true);
		lists.save(favorites);
		paulsWeeknight = lists.save(new RecipeList(paulUser, "Weeknight")).getId();

		paul = signIn("paul");
		ana = signIn("ana");
	}

	@Test
	void discoverShowsOnlyPublicListsAndTheirVisibleRecipes() throws Exception {
		mvc.perform(get("/api/lists"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items[*].name").value(contains("Soups")))
				.andExpect(jsonPath("$.items[0].ownerUsername").value("ana"))
				.andExpect(jsonPath("$.items[0].isSaved").doesNotExist())
				// Ana's private stew is in the list, but only she sees it
				.andExpect(jsonPath("$.items[0].recipeCount").value(1))
				.andExpect(jsonPath("$.items[0].recipes[*].name").value(contains("Lentil Soup")))
				.andExpect(jsonPath("$.size").value(10));
		mvc.perform(get("/api/lists").session(ana))
				.andExpect(jsonPath("$.items[0].recipeCount").value(2));
		mvc.perform(get("/api/lists").param("search", "nothing")).andExpect(jsonPath("$.items", hasSize(0)));
	}

	@Test
	void myListsAreYourOwnFavoritesFirstPlusSavedPublicOnes() throws Exception {
		mvc.perform(get("/api/lists/mine").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Paul's Favorites", "Weeknight")));
		mvc.perform(withCsrf(put("/api/lists/" + soups + "/saved")).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/lists/mine").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Paul's Favorites", "Soups", "Weeknight")))
				.andExpect(jsonPath("$.items[1].isSaved").value(true));
		mvc.perform(get("/api/lists").session(paul)).andExpect(jsonPath("$.items[0].isSaved").value(true));

		// Ana makes it private: it leaves Paul's My Lists
		mvc.perform(json(patch("/api/lists/" + soups), "{\"isPrivate\":true}").session(ana))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isPrivate").value(true));
		mvc.perform(get("/api/lists/mine").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Paul's Favorites", "Weeknight")));

		mvc.perform(get("/api/lists/mine")).andExpect(status().isUnauthorized());
	}

	@Test
	void hiddenAndPrivateListsDontExistForOthers() throws Exception {
		Long anasMyRecipes = lists.findByOwnerIdAndKind(
				users.findByUsername("ana").orElseThrow().getId(), ListKind.MY_RECIPES).orElseThrow().getId();
		mvc.perform(get("/api/lists/" + anasMyRecipes).session(ana)).andExpect(status().isNotFound());
		mvc.perform(get("/api/lists/" + secret)).andExpect(status().isNotFound());
		mvc.perform(get("/api/lists/" + secret).session(paul)).andExpect(status().isNotFound());
		mvc.perform(get("/api/lists/" + secret + "/recipes").session(paul)).andExpect(status().isNotFound());
		mvc.perform(withCsrf(put("/api/lists/" + secret + "/saved")).session(paul)).andExpect(status().isNotFound());
		mvc.perform(get("/api/lists/" + secret).session(ana))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Secret List"));
		mvc.perform(get("/api/lists/mine").session(ana))
				.andExpect(jsonPath("$.items[*].name").value(containsInAnyOrder("Secret List", "Soups")));
	}

	@Test
	void aListsOwnPageHasItsRecipesWithSearchAndSort() throws Exception {
		mvc.perform(get("/api/lists/" + soups))
				.andExpect(jsonPath("$.name").value("Soups"))
				.andExpect(jsonPath("$.isPrivate").value(false));
		mvc.perform(get("/api/lists/" + soups + "/recipes"))
				.andExpect(jsonPath("$.items[*].name").value(contains("Lentil Soup")))
				.andExpect(jsonPath("$.size").value(18));
		mvc.perform(get("/api/lists/" + soups + "/recipes").param("sort", "name").session(ana))
				.andExpect(jsonPath("$.items[*].name").value(contains("Lentil Soup", "Secret Stew")))
				.andExpect(jsonPath("$.items[0].inMyRecipes").value(true));
		mvc.perform(get("/api/lists/" + soups + "/recipes").param("search", "stew").session(ana))
				.andExpect(jsonPath("$.items[*].name").value(contains("Secret Stew")));
	}

	@Test
	void newListStartsEmptyAndPrivateUnlessPublicIsChosen() throws Exception {
		mvc.perform(json(post("/api/lists"), "{\"name\":\"  Brunch \"}").session(paul))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Brunch"))
				.andExpect(jsonPath("$.isPrivate").value(true))
				.andExpect(jsonPath("$.recipeCount").value(0));
		mvc.perform(json(post("/api/lists"), "{\"name\":\"Picnic\",\"isPrivate\":false}").session(paul))
				.andExpect(jsonPath("$.isPrivate").value(false));
		mvc.perform(get("/api/lists")).andExpect(jsonPath("$.items[0].name").value("Picnic"));
		mvc.perform(json(post("/api/lists"), "{\"name\":\" \"}").session(paul))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Please enter a list name..."));
		mvc.perform(json(post("/api/lists"), "{\"name\":\"Nope\"}")).andExpect(status().isUnauthorized());
	}

	@Test
	void onlyTheOwnerCanChangePublicPrivate() throws Exception {
		mvc.perform(json(patch("/api/lists/" + soups), "{\"isPrivate\":true}").session(paul))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Only the list's owner can change that..."));
		mvc.perform(json(patch("/api/lists/" + paulsWeeknight), "{\"isPrivate\":false}").session(paul))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isPrivate").value(false));
	}

	@Test
	void addAndRemoveRecipesInYourOwnLists() throws Exception {
		String weeknightRecipe = "/api/lists/" + paulsWeeknight + "/recipes/" + soupId;
		mvc.perform(get("/api/lists/mine/for-recipe/" + soupId).session(paul))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].name").value(contains("Paul's Favorites", "Weeknight")))
				.andExpect(jsonPath("$[*].containsRecipe").value(contains(false, false)));

		mvc.perform(withCsrf(put(weeknightRecipe)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(withCsrf(put(weeknightRecipe)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/lists/mine/for-recipe/" + soupId).session(paul))
				.andExpect(jsonPath("$[*].containsRecipe").value(contains(false, true)));
		mvc.perform(get("/api/lists/" + paulsWeeknight + "/recipes").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Lentil Soup")));

		mvc.perform(withCsrf(delete(weeknightRecipe)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(withCsrf(delete(weeknightRecipe)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/lists/" + paulsWeeknight + "/recipes").session(paul))
				.andExpect(jsonPath("$.items", hasSize(0)));
		assertThat(recipes.findById(soupId)).isPresent();
	}

	@Test
	void onlyYourOwnListsAndRecipesYouCanSee() throws Exception {
		// Someone else's list
		mvc.perform(withCsrf(put("/api/lists/" + soups + "/recipes/" + soupId)).session(paul))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Only the list's owner can change that..."));
		mvc.perform(withCsrf(delete("/api/lists/" + soups + "/recipes/" + soupId)).session(paul))
				.andExpect(status().isForbidden());
		// Ana's private stew can't go in Paul's list, and has no checklist for him
		mvc.perform(withCsrf(put("/api/lists/" + paulsWeeknight + "/recipes/" + stewId)).session(paul))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("That recipe doesn't exist..."));
		mvc.perform(get("/api/lists/mine/for-recipe/" + stewId).session(paul)).andExpect(status().isNotFound());
		// Hidden lists (My Recipes) have their own buttons
		Long anasMyRecipes = lists.findByOwnerIdAndKind(
				users.findByUsername("ana").orElseThrow().getId(), ListKind.MY_RECIPES).orElseThrow().getId();
		mvc.perform(withCsrf(put("/api/lists/" + anasMyRecipes + "/recipes/" + stewId)).session(ana))
				.andExpect(status().isNotFound());
		// Signed out
		mvc.perform(get("/api/lists/mine/for-recipe/" + soupId)).andExpect(status().isUnauthorized());
		mvc.perform(withCsrf(put("/api/lists/" + paulsWeeknight + "/recipes/" + soupId)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void theOwnerCanDeleteAListAndItLeavesEveryonesMyLists() throws Exception {
		mvc.perform(withCsrf(put("/api/lists/" + soups + "/saved")).session(paul)).andExpect(status().isNoContent());

		mvc.perform(withCsrf(delete("/api/lists/" + soups)).session(paul))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Only the list's owner can change that..."));
		mvc.perform(withCsrf(delete("/api/lists/" + soups))).andExpect(status().isUnauthorized());
		Long anasMyRecipes = lists.findByOwnerIdAndKind(
				users.findByUsername("ana").orElseThrow().getId(), ListKind.MY_RECIPES).orElseThrow().getId();
		mvc.perform(withCsrf(delete("/api/lists/" + anasMyRecipes)).session(ana)).andExpect(status().isNotFound());

		mvc.perform(withCsrf(delete("/api/lists/" + soups)).session(ana)).andExpect(status().isNoContent());
		mvc.perform(get("/api/lists/" + soups).session(ana)).andExpect(status().isNotFound());
		mvc.perform(get("/api/lists/mine").session(paul))
				.andExpect(jsonPath("$.items[*].name").value(contains("Paul's Favorites", "Weeknight")));
		// Its recipes stay
		assertThat(recipes.findById(soupId)).isPresent();
		assertThat(recipes.findById(stewId)).isPresent();
		mvc.perform(get("/api/recipes/mine").session(ana)).andExpect(jsonPath("$.items", hasSize(1)));
		mvc.perform(withCsrf(delete("/api/lists/" + soups)).session(ana)).andExpect(status().isNotFound());
	}

	@Test
	void saveAndRemove() throws Exception {
		// Your own list (private or public) is already on My Lists
		mvc.perform(withCsrf(put("/api/lists/" + paulsWeeknight + "/saved")).session(paul))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("That's your own list; it's already on My Lists."));

		mvc.perform(withCsrf(put("/api/lists/" + soups + "/saved")).session(paul)).andExpect(status().isNoContent());
		mvc.perform(withCsrf(put("/api/lists/" + soups + "/saved")).session(paul)).andExpect(status().isNoContent());
		mvc.perform(withCsrf(delete("/api/lists/" + soups + "/saved")).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/lists/" + soups).session(paul)).andExpect(jsonPath("$.isSaved").value(false));
		assertThat(lists.findById(soups)).isPresent();
	}
}
