package com.example.recipe_shopper.recipe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import com.example.recipe_shopper.list.ListKind;
import com.example.recipe_shopper.list.RecipeListRepository;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MyRecipesTest {

	@Autowired private MockMvc mvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private UserRepository users;
	@Autowired private RecipeRepository recipes;
	@Autowired private RecipeListRepository lists;
	@Autowired private PasswordEncoder passwordEncoder;

	private MockHttpSession session;
	private Long paulId;
	private Long anasSoup;

	private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	/** Paul signs up (which makes his My Recipes); Ana, an older account, made a soup. */
	@BeforeEach
	void setUp() throws Exception {
		TestDatabase.clear(jdbc);
		User ana = users.save(new User("ana", "ana@example.com", "hash"));
		anasSoup = recipes.save(new Recipe(ana, "Lentil Soup")).getId();
		session = (MockHttpSession) mvc.perform(withCsrf(post("/api/auth/signup"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"paul\",\"email\":\"paul@example.com\",\"password\":\"password123\"}"))
				.andExpect(status().isCreated())
				.andReturn().getRequest().getSession(false);
		paulId = users.findByUsername("paul").orElseThrow().getId();
	}

	@Test
	void signUpMakesAnEmptyMyRecipes() throws Exception {
		assertThat(lists.findByOwnerIdAndKind(paulId, ListKind.MY_RECIPES)).isPresent();
		mvc.perform(get("/api/recipes/mine").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items", hasSize(0)))
				.andExpect(jsonPath("$.totalItems").value(0));
	}

	@Test
	void addSomeoneElsesRecipeThenRemoveIt() throws Exception {
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasSoup)).session(session)).andExpect(status().isNoContent());
		// Adding twice changes nothing
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasSoup)).session(session)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes/mine").session(session))
				.andExpect(jsonPath("$.items", hasSize(1)))
				.andExpect(jsonPath("$.items[0].name").value("Lentil Soup"));

		mvc.perform(withCsrf(delete("/api/recipes/mine/" + anasSoup)).session(session)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes/mine").session(session)).andExpect(jsonPath("$.items", hasSize(0)));
		// The recipe itself is still there
		mvc.perform(get("/api/recipes")).andExpect(jsonPath("$.totalItems").value(1));
	}

	@Test
	void olderAccountsGetTheirMyRecipesWhenTheyFirstAddOne() throws Exception {
		// Ana's account was made directly, like accounts from before My Recipes was a list
		User ana = users.findByUsername("ana").orElseThrow();
		ana.setPasswordHash(passwordEncoder.encode("password123"));
		users.save(ana);
		MockHttpSession anaSession = (MockHttpSession) mvc.perform(withCsrf(post("/api/auth/login"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"ana\",\"password\":\"password123\"}"))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
		assertThat(lists.findByOwnerIdAndKind(ana.getId(), ListKind.MY_RECIPES)).isEmpty();

		// No list yet: an empty page, not an error
		mvc.perform(get("/api/recipes/mine").session(anaSession)).andExpect(jsonPath("$.items", hasSize(0)));
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasSoup)).session(anaSession)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes/mine").session(anaSession))
				.andExpect(jsonPath("$.items[0].name").value("Lentil Soup"));
		assertThat(lists.findByOwnerIdAndKind(ana.getId(), ListKind.MY_RECIPES)).isPresent();
	}

	@Test
	void unknownRecipeIs404() throws Exception {
		mvc.perform(withCsrf(put("/api/recipes/mine/999999")).session(session))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.message").value("That recipe doesn't exist..."));
	}

	@Test
	void myRecipesNeedsSignIn() throws Exception {
		mvc.perform(get("/api/recipes/mine")).andExpect(status().isUnauthorized());
		mvc.perform(withCsrf(put("/api/recipes/mine/" + anasSoup))).andExpect(status().isUnauthorized());
	}

	@Test
	void searchAndSortWork() throws Exception {
		User ana = users.findByUsername("ana").orElseThrow();
		for (String name : new String[] {"banana bread", "Apple Pie", "Cherry Soup"}) {
			Long id = recipes.save(new Recipe(ana, name)).getId();
			mvc.perform(withCsrf(put("/api/recipes/mine/" + id)).session(session)).andExpect(status().isNoContent());
		}
		mvc.perform(get("/api/recipes/mine").param("sort", "name").session(session))
				.andExpect(jsonPath("$.items[*].name").value(contains("Apple Pie", "banana bread", "Cherry Soup")));
		mvc.perform(get("/api/recipes/mine").param("sort", "oldest").session(session))
				.andExpect(jsonPath("$.items[0].name").value("banana bread"));
		mvc.perform(get("/api/recipes/mine").param("sort", "newest").session(session))
				.andExpect(jsonPath("$.items[0].name").value("Cherry Soup"));
		mvc.perform(get("/api/recipes/mine").param("search", "SOUP").session(session))
				.andExpect(jsonPath("$.items", hasSize(1)))
				.andExpect(jsonPath("$.items[0].name").value("Cherry Soup"));
		mvc.perform(get("/api/recipes/mine").param("sort", "sideways").session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Sort must be newest, oldest or name."));
	}
}
