package com.example.recipe_shopper.recipe;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.example.recipe_shopper.TestDatabase;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

/** New Recipe: POST /api/recipes with the recipe as JSON and an optional picture. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CreateRecipeTest {

	private static final String TACOS = """
			{"name": "  Fish Tacos ", "description": "Crispy and quick.", "prepMinutes": 15, "cookMinutes": 10,
			 "servings": 4,
			 "ingredients": [{"amount": 1.5, "size": "lbs", "name": "cod", "prep": "cut into strips"},
			                 {"amount": null, "size": "", "name": "salt", "prep": ""}],
			 "steps": ["Fry the fish.", "Fill the tortillas."]}""";
	private static final byte[] PICTURE = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

	@Autowired private MockMvc mvc;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private UserRepository users;
	@Autowired private PasswordEncoder passwordEncoder;

	private MockHttpSession paul;
	private MockHttpSession ana;

	private <B extends AbstractMockHttpServletRequestBuilder<B>> B withCsrf(B request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	private MockHttpSession signIn(String username) throws Exception {
		users.save(new User(username, username + "@example.com", passwordEncoder.encode("password123")));
		return (MockHttpSession) mvc.perform(withCsrf(post("/api/auth/login")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username + "\",\"password\":\"password123\"}"))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	private ResultActions create(MockHttpSession session, String json, MockMultipartFile image) throws Exception {
		MockMultipartHttpServletRequestBuilder request = multipart("/api/recipes")
				.file(new MockMultipartFile("recipe", "", MediaType.APPLICATION_JSON_VALUE, json.getBytes()));
		if (image != null) {
			request.file(image);
		}
		withCsrf(request);
		return mvc.perform(session == null ? request : request.session(session));
	}

	private static MockMultipartFile png() {
		return new MockMultipartFile("image", "tacos.png", "image/png", PICTURE);
	}

	@BeforeEach
	void setUp() throws Exception {
		TestDatabase.clear(jdbc);
		paul = signIn("paul");
		ana = signIn("ana");
	}

	@Test
	void savesTheWholeRecipeAndPutsItInMyRecipes() throws Exception {
		String id = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(create(paul, TACOS, png())
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Fish Tacos"))
				.andExpect(jsonPath("$.isPrivate").value(true))
				.andExpect(jsonPath("$.inMyRecipes").value(true))
				.andReturn().getResponse().getContentAsString(), "$.id"));

		mvc.perform(get("/api/recipes/" + id).session(paul))
				.andExpect(jsonPath("$.summary.description").value("Crispy and quick."))
				.andExpect(jsonPath("$.summary.prepMinutes").value(15))
				.andExpect(jsonPath("$.summary.servings").value(4))
				.andExpect(jsonPath("$.summary.imageUrl").value("/api/recipes/" + id + "/image"))
				.andExpect(jsonPath("$.ingredients", hasSize(2)))
				.andExpect(jsonPath("$.ingredients[0].amount").value(1.5))
				.andExpect(jsonPath("$.ingredients[1].amount").doesNotExist())
				.andExpect(jsonPath("$.ingredients[1].name").value("salt"))
				.andExpect(jsonPath("$.steps[1]").value("Fill the tortillas."));
		mvc.perform(get("/api/recipes/mine").session(paul))
				.andExpect(jsonPath("$.items[0].name").value("Fish Tacos"));
		mvc.perform(get("/api/recipes").session(paul)).andExpect(jsonPath("$.items[0].name").value("Fish Tacos"));

		mvc.perform(get("/api/recipes/" + id + "/image").session(paul))
				.andExpect(status().isOk())
				.andExpect(content().contentType("image/png"))
				.andExpect(content().bytes(PICTURE))
				.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("max-age=86400")));
	}

	@Test
	void aRecipeWithOnlyATitleIsFine() throws Exception {
		create(paul, "{\"name\": \"Toast\"}", null)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.imageUrl").doesNotExist());
	}

	@Test
	void newRecipesArePrivateUnlessPublicIsChosen() throws Exception {
		String privateId = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(create(paul, "{\"name\": \"Toast\"}", null)
				.andReturn().getResponse().getContentAsString(), "$.id"));
		mvc.perform(get("/api/recipes/" + privateId)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + privateId).session(ana)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes").session(ana)).andExpect(jsonPath("$.items", hasSize(0)));

		create(paul, "{\"name\": \"Pancakes\", \"isPrivate\": false}", null)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.isPrivate").value(false));
		mvc.perform(get("/api/recipes").session(ana)).andExpect(jsonPath("$.items[*].name").value(contains("Pancakes")));
	}

	@Test
	void theOwnerCanDeleteARecipeAndItLeavesEveryList() throws Exception {
		String id = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(
				create(paul, "{\"name\": \"Pancakes\", \"isPrivate\": false, \"steps\": [\"Flip.\"]}", png())
						.andReturn().getResponse().getContentAsString(), "$.id"));
		// Ana keeps it in her My Recipes and one of her lists
		mvc.perform(withCsrf(put("/api/recipes/mine/" + id)).session(ana)).andExpect(status().isNoContent());
		String listId = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(mvc.perform(withCsrf(post("/api/lists"))
						.session(ana).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Brunch\"}"))
				.andReturn().getResponse().getContentAsString(), "$.id"));
		mvc.perform(withCsrf(put("/api/lists/" + listId + "/recipes/" + id)).session(ana))
				.andExpect(status().isNoContent());

		mvc.perform(withCsrf(delete("/api/recipes/" + id)).session(ana))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value("Only the recipe's owner can delete it..."));
		mvc.perform(withCsrf(delete("/api/recipes/" + id))).andExpect(status().isUnauthorized());

		mvc.perform(withCsrf(delete("/api/recipes/" + id)).session(paul)).andExpect(status().isNoContent());
		mvc.perform(get("/api/recipes/" + id).session(paul)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + id + "/image").session(paul)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/mine").session(paul)).andExpect(jsonPath("$.items", hasSize(0)));
		mvc.perform(get("/api/recipes/mine").session(ana)).andExpect(jsonPath("$.items", hasSize(0)));
		// Ana's list stays, empty
		mvc.perform(get("/api/lists/" + listId).session(ana))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.recipeCount").value(0));
		mvc.perform(withCsrf(delete("/api/recipes/" + id)).session(paul)).andExpect(status().isNotFound());
	}

	@Test
	void privateRecipesPicturesAreOnlyForTheirOwner() throws Exception {
		String id = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(create(paul, TACOS, png())
				.andReturn().getResponse().getContentAsString(), "$.id"));
		mvc.perform(get("/api/recipes/" + id + "/image")).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + id + "/image").session(ana)).andExpect(status().isNotFound());
		mvc.perform(get("/api/recipes/" + id + "/image").session(paul)).andExpect(status().isOk());
	}

	@Test
	void checksTheFields() throws Exception {
		create(paul, "{\"name\": \"  \"}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Please enter a recipe title..."));
		create(paul, "{\"name\": \"Toast\", \"servings\": 0}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Servings must be at least 1..."));
		create(paul, "{\"name\": \"Toast\", \"ingredients\": [{\"name\": \"\"}]}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Every ingredient needs a name..."));
		create(paul, "{\"name\": \"Toast\", \"ingredients\": [{\"name\": \"bread\", \"amount\": -1}]}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Ingredient amounts can't be negative..."));
		create(paul, "{\"name\": \"Toast\", \"steps\": [\" \"]}", null)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Steps can't be empty..."));
	}

	@Test
	void onlyPictureTypesAreAccepted() throws Exception {
		create(paul, TACOS, new MockMultipartFile("image", "evil.svg", "image/svg+xml", "<svg/>".getBytes()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Pictures must be JPEG, PNG, WebP or GIF..."));
	}

	@Test
	void needsSignIn() throws Exception {
		create(null, TACOS, null).andExpect(status().isUnauthorized());
	}
}
