package com.civicfix;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.Test;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:civicfix-dev-otp-test;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"civicfix.jwt.secret=test-only-secret-key-not-for-production-123456789"
})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class DevelopmentSmsSenderTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void devOtpRequestUsesConsoleDeliveryWithoutReturningTheCode() throws Exception {
		mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543210","purpose":"signup","preferredLanguage":"en"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.challengeId").isString())
				.andExpect(jsonPath("$.developmentMode", is(true)))
				.andExpect(jsonPath("$.code").doesNotExist());
	}
}
