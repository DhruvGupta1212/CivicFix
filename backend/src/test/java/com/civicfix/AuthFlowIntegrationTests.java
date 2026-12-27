package com.civicfix;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicReference;

import com.civicfix.auth.SmsSender;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:civicfix-auth-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AuthFlowIntegrationTests.SmsTestConfiguration.class)
class AuthFlowIntegrationTests {

	private static final AtomicReference<String> deliveredCode = new AtomicReference<>();

	@Autowired
	private MockMvc mockMvc;

	@Test
	void firstTimePhoneNumberMustSignUpBeforeItCanSignIn() throws Exception {
		mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543213","purpose":"login"}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code", is("account_not_found")));
	}

	@Test
	void signupOtpCreatesAccountAndHttpOnlySessionCookie() throws Exception {
		MvcResult requestResult = mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543210","purpose":"signup","preferredLanguage":"hi"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.developmentMode", is(false)))
				.andReturn();

		String challengeId = JsonPath.read(
				requestResult.getResponse().getContentAsString(),
				"$.challengeId");
		String code = deliveredCode.get();

		MvcResult verificationResult = mockMvc.perform(post("/api/auth/otp/verify")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"challengeId":"%s","phoneNumber":"+919876543210","code":"%s","purpose":"signup"}
								""".formatted(challengeId, code)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.phoneNumber", is("+919876543210")))
				.andExpect(jsonPath("$.user.preferredLanguage", is("hi")))
				.andReturn();

		Cookie sessionCookie = verificationResult.getResponse().getCookie("civicfix_session");
		org.junit.jupiter.api.Assertions.assertNotNull(sessionCookie);
		org.junit.jupiter.api.Assertions.assertTrue(
				verificationResult.getResponse().getHeader("Set-Cookie").contains("HttpOnly"));

		mockMvc.perform(get("/api/auth/session").cookie(sessionCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.preferredLanguage", is("hi")));

		mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543210","purpose":"signup","preferredLanguage":"en"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code", is("account_exists")));
	}

	@Test
	void signupWorksWhenBrowserHasAStaleSessionCookie() throws Exception {
		Cookie staleSessionCookie = new Cookie("civicfix_session", "expired-session-token");

		mockMvc.perform(get("/api/auth/csrf").cookie(staleSessionCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isString());

		MvcResult requestResult = mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.cookie(staleSessionCookie)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"+919876543212","purpose":"signup","preferredLanguage":"en"}
								"""))
				.andExpect(status().isAccepted())
				.andReturn();
		String challengeId = JsonPath.read(
				requestResult.getResponse().getContentAsString(),
				"$.challengeId");

		MvcResult verificationResult = mockMvc.perform(post("/api/auth/otp/verify")
						.with(csrf())
						.cookie(staleSessionCookie)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"challengeId":"%s","phoneNumber":"+919876543212","code":"%s","purpose":"signup"}
								""".formatted(challengeId, deliveredCode.get())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.phoneNumber", is("+919876543212")))
				.andReturn();

		org.junit.jupiter.api.Assertions.assertNotNull(
				verificationResult.getResponse().getCookie("civicfix_session"));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class SmsTestConfiguration {

		@Bean
		@Primary
		SmsSender testSmsSender() {
			return (phoneNumber, code) -> deliveredCode.set(code);
		}
	}
}
