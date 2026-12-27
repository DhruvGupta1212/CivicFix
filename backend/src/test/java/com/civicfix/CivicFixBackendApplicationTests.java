package com.civicfix;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CivicFixBackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void healthEndpointIsPublic() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("ok")));
	}

	@Test
	void csrfEndpointReturnsTheTokenForBrowserRequests() throws Exception {
		mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isString());
	}

	@Test
	void otpRequestDoesNotPretendDeliveryIsConfigured() throws Exception {
		mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543210","purpose":"signup","preferredLanguage":"en"}
								"""))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code", is("sms_provider_not_configured")));
	}

	@Test
	void reportSubmissionRequiresAuthentication() throws Exception {
		mockMvc.perform(post("/api/reports").with(csrf()))
				.andExpect(status().isUnauthorized());
	}
}
