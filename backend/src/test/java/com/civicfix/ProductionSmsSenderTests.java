package com.civicfix;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:civicfix-prod-otp-test;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"civicfix.jwt.secret=test-only-secret-key-not-for-production-123456789",
		"civicfix.auth.cookie-secure=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProductionSmsSenderTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void productionOtpRequestFailsUntilSmsProviderIsConfigured() throws Exception {
		mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543210","purpose":"signup","preferredLanguage":"en"}
								"""))
				.andExpect(status().isServiceUnavailable());
	}
}
