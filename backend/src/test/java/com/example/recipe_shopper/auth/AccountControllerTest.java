package com.example.recipe_shopper.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.recipe_shopper.TestDatabase;
import com.example.recipe_shopper.user.User;
import com.example.recipe_shopper.user.UserRepository;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountControllerTest {

	private static final String PAUL = "{\"username\":\"paul\",\"password\":\"password123\"}";

	@Autowired private MockMvc mvc;
	@Autowired private UserRepository users;
	@Autowired private JdbcTemplate jdbc;
	@Autowired private PasswordEncoder passwordEncoder;

	@BeforeEach
	void resetUsers() {
		TestDatabase.clear(jdbc);
		users.save(new User("paul", "paul@example.com", passwordEncoder.encode("password123")));
		users.save(new User("ana", "ana@example.com", passwordEncoder.encode("password123")));
	}

	private MvcResult signIn(String body) throws Exception {
		return mvc.perform(RealCsrf.json(mvc, post("/api/auth/login"), body))
				.andExpect(status().isOk())
				.andReturn();
	}

	private MockHttpSession signInPaul() throws Exception {
		return (MockHttpSession) signIn(PAUL).getRequest().getSession(false);
	}

	@Test
	void changeUsernameThenSignInWithIt() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"paulc\"}").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paulc"))
				.andExpect(jsonPath("$.email").value("paul@example.com"));

		// Still signed in, under the new name
		mvc.perform(get("/api/auth/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paulc"));

		// The new name signs in; the old one doesn't
		signIn("{\"username\":\"paulc\",\"password\":\"password123\"}");
		mvc.perform(RealCsrf.json(mvc, post("/api/auth/login"), PAUL)).andExpect(status().isUnauthorized());
	}

	@Test
	void changeEmail() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"email\":\"new@example.com\"}").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paul"))
				.andExpect(jsonPath("$.email").value("new@example.com"));
		mvc.perform(get("/api/auth/me").session(session))
				.andExpect(jsonPath("$.email").value("new@example.com"));
	}

	@Test
	void themeIsSavedWithTheAccount() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.theme").doesNotExist());
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"theme\":\"light\"}").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.theme").value("light"))
				.andExpect(jsonPath("$.username").value("paul"));
		// A new sign-in (e.g. another browser) gets it back
		mvc.perform(get("/api/auth/me").session(signInPaul())).andExpect(jsonPath("$.theme").value("light"));
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"theme\":\"purple\"}").session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The theme must be light or dark..."));
	}

	@Test
	void changingOnlyTheCapitalsOfYourOwnUsernameIsAllowed() throws Exception {
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"Paul\"}").session(signInPaul()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("Paul"));
	}

	@Test
	void takenUsernameOrEmailIs409() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"ANA\"}").session(session))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("That username is taken..."));
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"email\":\"Ana@Example.com\"}").session(session))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("That email already has an account..."));
	}

	@Test
	void badValuesAre400() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"email\":\"not-an-email\"}").session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Please enter a valid email..."));
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"email\":\"  \"}").session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Please enter a valid email..."));
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"a b\"}").session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Usernames can only use letters, numbers, dots, dashes and underscores..."));
	}

	@Test
	void notSignedInIs401() throws Exception {
		mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"paulc\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void keepSignedInCookieIsReissuedForTheNewUsername() throws Exception {
		MvcResult signedIn = signIn("{\"username\":\"paul\",\"password\":\"password123\",\"keepSignedIn\":true}");
		MockHttpSession session = (MockHttpSession) signedIn.getRequest().getSession(false);
		Cookie oldCookie = signedIn.getResponse().getCookie("remember-me");

		Cookie newCookie = mvc.perform(RealCsrf.json(mvc, patch("/api/account"), "{\"username\":\"paulc\"}")
						.session(session).cookie(oldCookie))
				.andExpect(status().isOk())
				.andExpect(cookie().exists("remember-me"))
				.andReturn().getResponse().getCookie("remember-me");

		// A later visit with only the new cookie is still signed in, as the new name
		mvc.perform(get("/api/auth/me").cookie(newCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("paulc"));
	}

	private static String changePassword(String current, String next) {
		return "{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}";
	}

	@Test
	void changePasswordThenSignInWithTheNewOne() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, post("/api/account/password"), changePassword("password123", "brandnew456"))
						.session(session))
				.andExpect(status().isNoContent());

		// Still signed in here
		mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
		// The new password signs in; the old one doesn't
		signIn("{\"username\":\"paul\",\"password\":\"brandnew456\"}");
		mvc.perform(RealCsrf.json(mvc, post("/api/auth/login"), PAUL)).andExpect(status().isUnauthorized());
	}

	@Test
	void wrongCurrentPasswordIs400() throws Exception {
		mvc.perform(RealCsrf.json(mvc, post("/api/account/password"), changePassword("wrong", "brandnew456"))
						.session(signInPaul()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Your current password is incorrect..."));
		// Unchanged
		signIn(PAUL);
	}

	@Test
	void newPasswordIsChecked() throws Exception {
		MockHttpSession session = signInPaul();
		mvc.perform(RealCsrf.json(mvc, post("/api/account/password"), changePassword("password123", "short"))
						.session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Passwords must be 8 to 72 characters..."));
		mvc.perform(RealCsrf.json(mvc, post("/api/account/password"), changePassword("password123", "password123"))
						.session(session))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Your new password must be different..."));
	}

	@Test
	void changePasswordNotSignedInIs401() throws Exception {
		mvc.perform(RealCsrf.json(mvc, post("/api/account/password"), changePassword("password123", "brandnew456")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void oldKeepSignedInCookiesStopWorkingButThisBrowsersIsReissued() throws Exception {
		Cookie otherBrowser = signIn("{\"username\":\"paul\",\"password\":\"password123\",\"keepSignedIn\":true}")
				.getResponse().getCookie("remember-me");
		MvcResult signedIn = signIn("{\"username\":\"paul\",\"password\":\"password123\",\"keepSignedIn\":true}");
		MockHttpSession session = (MockHttpSession) signedIn.getRequest().getSession(false);

		Cookie reissued = mvc.perform(RealCsrf.json(mvc, post("/api/account/password"),
								changePassword("password123", "brandnew456"))
						.session(session).cookie(signedIn.getResponse().getCookie("remember-me")))
				.andExpect(status().isNoContent())
				.andExpect(cookie().exists("remember-me"))
				.andReturn().getResponse().getCookie("remember-me");

		mvc.perform(get("/api/auth/me").cookie(reissued)).andExpect(status().isOk());
		mvc.perform(get("/api/auth/me").cookie(otherBrowser)).andExpect(status().isUnauthorized());
	}
}
