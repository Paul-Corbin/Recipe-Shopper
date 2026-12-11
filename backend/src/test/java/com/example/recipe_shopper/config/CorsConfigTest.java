package com.example.recipe_shopper.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest
@Import({ CorsConfig.class, CorsConfigTest.PingController.class })
class CorsConfigTest {

	@RestController
	static class PingController {
		@GetMapping("/api/ping")
		String ping() {
			return "pong";
		}
	}

	@Autowired
	private MockMvc mvc;

	@Test
	void preflightFromViteDevServerIsAllowed() throws Exception {
		mvc.perform(options("/api/ping")
						.header("Origin", "http://localhost:5173")
						.header("Access-Control-Request-Method", "DELETE"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
	}

	@Test
	void requestFromViteDevServerGetsAllowOriginHeader() throws Exception {
		mvc.perform(get("/api/ping").header("Origin", "http://localhost:5173"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
	}

	@Test
	void otherOriginIsRejected() throws Exception {
		mvc.perform(options("/api/ping")
						.header("Origin", "https://evil.example")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}
}
