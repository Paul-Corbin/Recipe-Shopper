package com.example.recipe_shopper.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

	@Autowired private MockMvc mvc;
	@Autowired private UserRepository users;
	@Autowired private PasswordEncoder passwordEncoder;

	@BeforeEach
	void resetUsers() {
		users.deleteAll();
		users.save(new User("paul", "paul@example.com", passwordEncoder.encode("password123")));
	}

	/**
	 * Gets a real CSRF token the way the browser does: the XSRF-TOKEN cookie from
	 * /api/auth/csrf, sent back as the cookie and the X-XSRF-TOKEN header. (The
	 * security-test csrf() helper isn't used: it swaps a fake token store into the
	 * shared filter, which breaks the cookie for later tests.)
	 */
	private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) throws Exception {
		return withCsrf(request).contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private MockHttpSession signIn(String body) throws Exception {
		return (MockHttpSession) mvc.perform(json(post("/api/auth/login"), body))
				.andExpect(status().isOk())
				.andReturn().getRequest().getSession(false);
	}

	@Test
	void meWithoutSignInIs401() throws Exception {
		mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void csrfEndpointSetsTheCookie() throws Exception {
		mvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(cookie().exists("XSRF-TOKEN"))
				.andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"));
	}

	@Test
	void signInThenMeThenSignOut() throws Exception {
		MockHttpSession session = signIn("{\"username\":\"Paul\",\"password\":\"password123\",\"keepSignedIn\":false}");

		mvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paul"))
				.andExpect(jsonPath("$.email").value("paul@example.com"))
				.andExpect(jsonPath("$.passwordHash").doesNotExist());

		mvc.perform(withCsrf(post("/api/auth/logout")).session(session))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
	}

	@Test
	void wrongPasswordIs401WithMessage() throws Exception {
		mvc.perform(json(post("/api/auth/login"), "{\"username\":\"paul\",\"password\":\"nope\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Incorrect username or password..."));
		mvc.perform(json(post("/api/auth/login"), "{\"username\":\"nobody\",\"password\":\"nope\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Incorrect username or password..."));
	}

	@Test
	void postWithoutCsrfTokenIs403() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"paul\",\"password\":\"password123\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void keepSignedInSetsRememberMeCookieThatSignsInLater() throws Exception {
		Cookie rememberMe = mvc.perform(json(post("/api/auth/login"),
						"{\"username\":\"paul\",\"password\":\"password123\",\"keepSignedIn\":true}"))
				.andExpect(status().isOk())
				.andExpect(cookie().exists("remember-me"))
				.andReturn().getResponse().getCookie("remember-me");

		// A new visit with no session, only the cookie
		mvc.perform(get("/api/auth/me").cookie(rememberMe))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paul"));
	}

	@Test
	void withoutKeepSignedInThereIsNoRememberMeCookie() throws Exception {
		mvc.perform(json(post("/api/auth/login"), "{\"username\":\"paul\",\"password\":\"password123\"}"))
				.andExpect(status().isOk())
				.andExpect(cookie().doesNotExist("remember-me"));
	}

	@Test
	void signUpMakesTheAccountAndSignsIn() throws Exception {
		MockHttpSession session = (MockHttpSession) mvc.perform(json(post("/api/auth/signup"),
						"{\"username\":\"ana\",\"email\":\"ana@example.com\",\"password\":\"longenough\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("ana"))
				.andReturn().getRequest().getSession(false);

		mvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ana@example.com"));
		assertThat(users.findByUsername("ana").orElseThrow().getPasswordHash())
				.startsWith("{bcrypt}").doesNotContain("longenough");
	}

	@Test
	void signUpWithTakenUsernameOrEmailIs409() throws Exception {
		mvc.perform(json(post("/api/auth/signup"),
						"{\"username\":\"PAUL\",\"email\":\"new@example.com\",\"password\":\"longenough\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("That username is taken..."));
		mvc.perform(json(post("/api/auth/signup"),
						"{\"username\":\"new\",\"email\":\"Paul@Example.com\",\"password\":\"longenough\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("That email already has an account..."));
	}

	@Test
	void signUpChecksTheFields() throws Exception {
		mvc.perform(json(post("/api/auth/signup"),
						"{\"username\":\"ana\",\"email\":\"not-an-email\",\"password\":\"longenough\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Please enter a valid email..."));
		mvc.perform(json(post("/api/auth/signup"),
						"{\"username\":\"ana\",\"email\":\"ana@example.com\",\"password\":\"short\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Passwords must be 8 to 72 characters..."));
	}
}
