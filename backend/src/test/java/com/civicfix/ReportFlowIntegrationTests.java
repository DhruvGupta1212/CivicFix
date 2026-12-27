package com.civicfix;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.atomic.AtomicInteger;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:civicfix-reports-test;DB_CLOSE_DELAY=-1",
		"civicfix.upload-directory=target/test-report-uploads"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReportFlowIntegrationTests.SmsTestConfiguration.class)
class ReportFlowIntegrationTests {

	private static final AtomicReference<String> deliveredCode = new AtomicReference<>();
	private static final AtomicInteger phoneCounter = new AtomicInteger();
	private static final byte[] FIRST_PHOTO = {
			(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x01
	};
	private static final byte[] SECOND_PHOTO = {
			(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x02
	};

	@Autowired
	private MockMvc mockMvc;

	@Test
	void citizenCanCreateReadAndRetrieveReportWithMultiplePhotos() throws Exception {
		Cookie sessionCookie = createCitizenSession(nextPhoneNumber());
		MockMultipartFile firstPhoto = new MockMultipartFile(
				"photos", "road-1.jpg", "image/jpeg", FIRST_PHOTO);
		MockMultipartFile secondPhoto = new MockMultipartFile(
				"photos", "road-2.jpg", "image/jpeg", SECOND_PHOTO);

		MvcResult createResult = mockMvc.perform(multipart("/api/reports")
						.file(firstPhoto)
						.file(secondPhoto)
						.param("category", "roads")
						.param("description", "A large pothole is blocking the road.")
						.param("location", "MG Road, near the bus stop")
						.param("latitude", "28.6139")
						.param("longitude", "77.2090")
						.param("accuracy", "10")
						.cookie(sessionCookie)
						.with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reportId").isString())
				.andReturn();
		String reportId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.reportId");

		mockMvc.perform(get("/api/reports").cookie(sessionCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reports.length()", is(1)))
				.andExpect(jsonPath("$.reports[0].category", is("roads")))
				.andExpect(jsonPath("$.reports[0].status", is("received")));

		MvcResult detailsResult = mockMvc.perform(get("/api/reports/{reportId}", reportId)
						.cookie(sessionCookie))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.latitude", is(28.6139)))
				.andExpect(jsonPath("$.longitude", is(77.2090)))
				.andExpect(jsonPath("$.accuracy", is(10.0)))
				.andExpect(jsonPath("$.photos.length()", is(2)))
				.andExpect(jsonPath("$.timeline[0].key", is("submitted")))
				.andReturn();
		String photoId = JsonPath.read(detailsResult.getResponse().getContentAsString(), "$.photos[0].photoId");

		mockMvc.perform(get("/api/reports/{reportId}/photos/{photoId}", reportId, photoId)
						.cookie(sessionCookie))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(content().bytes(FIRST_PHOTO));
	}

	@Test
	void citizenCannotReadAnotherCitizensReport() throws Exception {
		Cookie firstSession = createCitizenSession(nextPhoneNumber());
		MvcResult createResult = mockMvc.perform(multipart("/api/reports")
						.param("category", "roads")
						.param("description", "A large pothole is blocking the road.")
						.param("location", "MG Road, near the bus stop")
						.param("latitude", "28.6139")
						.param("longitude", "77.2090")
						.param("accuracy", "10")
						.cookie(firstSession)
						.with(csrf()))
				.andExpect(status().isOk())
				.andReturn();
		String reportId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.reportId");
		Cookie secondSession = createCitizenSession(nextPhoneNumber());

		mockMvc.perform(get("/api/reports/{reportId}", reportId).cookie(secondSession))
				.andExpect(status().isNotFound());
	}

	@Test
	void publicMapReturnsOnlyCoarsenedReportSummariesWithoutAuthentication() throws Exception {
		Cookie sessionCookie = createCitizenSession(nextPhoneNumber());
		MvcResult createResult = mockMvc.perform(multipart("/api/reports")
						.param("category", "roads")
						.param("description", "A large pothole is blocking the road.")
						.param("location", "Private address details")
						.param("latitude", "28.7012")
						.param("longitude", "77.5012")
						.param("accuracy", "5")
						.cookie(sessionCookie)
						.with(csrf()))
				.andExpect(status().isOk())
				.andReturn();
		String reportId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.reportId");

		mockMvc.perform(get("/api/map/reports")
						.param("south", "28.7")
						.param("west", "77.5")
						.param("north", "28.8")
						.param("east", "77.6"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reports.length()", is(1)))
				.andExpect(jsonPath("$.reports[0].reportId", is(reportId)))
				.andExpect(jsonPath("$.reports[0].category", is("roads")))
				.andExpect(jsonPath("$.reports[0].status", is("received")))
				.andExpect(jsonPath("$.reports[0].latitude", is(28.701)))
				.andExpect(jsonPath("$.reports[0].longitude", is(77.501)))
				.andExpect(jsonPath("$.reports[0].description").doesNotExist())
				.andExpect(jsonPath("$.reports[0].location").doesNotExist())
				.andExpect(jsonPath("$.reports[0].accuracy").doesNotExist())
				.andExpect(jsonPath("$.reports[0].photos").doesNotExist())
				.andExpect(jsonPath("$.reports[0].citizenPhoneNumber").doesNotExist())
				.andExpect(jsonPath("$.truncated", is(false)));

		mockMvc.perform(get("/api/map/reports")
						.param("south", "28.7011")
						.param("west", "77.5011")
						.param("north", "28.7013")
						.param("east", "77.5013"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reports.length()", is(0)));
	}

	private Cookie createCitizenSession(String phoneNumber) throws Exception {
		deliveredCode.set(null);
		MvcResult requestResult = mockMvc.perform(post("/api/auth/otp/request")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"phoneNumber":"%s","purpose":"signup","preferredLanguage":"en"}
								""".formatted(phoneNumber)))
				.andExpect(status().isAccepted())
				.andReturn();
		String challengeId = JsonPath.read(requestResult.getResponse().getContentAsString(), "$.challengeId");
		String code = deliveredCode.get();

		MvcResult verificationResult = mockMvc.perform(post("/api/auth/otp/verify")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"challengeId":"%s","phoneNumber":"%s","code":"%s","purpose":"signup"}
								""".formatted(challengeId, phoneNumber, code)))
				.andExpect(status().isOk())
				.andReturn();
		return verificationResult.getResponse().getCookie("civicfix_session");
	}

	private static String nextPhoneNumber() {
		return "+9198765432%02d".formatted(phoneCounter.incrementAndGet());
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
