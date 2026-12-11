package com.example.recipe_shopper.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import jakarta.servlet.http.Cookie;

/**
 * Real CSRF tokens for tests, got the way the browser gets them: the XSRF-TOKEN
 * cookie from /api/auth/csrf, sent back as the cookie and the X-XSRF-TOKEN header.
 * (The security-test csrf() helper isn't used: it swaps a fake token store into
 * the shared filter, which breaks the cookie for later tests.)
 */
final class RealCsrf {

	private RealCsrf() {
	}

	static MockHttpServletRequestBuilder withCsrf(MockMvc mvc, MockHttpServletRequestBuilder request) throws Exception {
		Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
		return request.cookie(token).header("X-XSRF-TOKEN", token.getValue());
	}

	static MockHttpServletRequestBuilder json(MockMvc mvc, MockHttpServletRequestBuilder request, String body)
			throws Exception {
		return withCsrf(mvc, request).contentType(MediaType.APPLICATION_JSON).content(body);
	}
}
