package com.civicfix;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:civicfix-admin-reports-test;DB_CLOSE_DELAY=-1",
		"civicfix.upload-directory=target/test-admin-report-uploads"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(AdminReportFlowIntegrationTests.SmsTestConfiguration.class)
class AdminReportFlowIntegrationTests {

	private static final AtomicReference<String> deliveredCode = new AtomicReference<>();
	private static final AtomicInteger phoneCounter = new AtomicInteger();
	private static final byte[] PHOTO = {
			(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0x01
	};

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void citizenCannotUseAdminReportApi() throws Exception {
		Cookie citizenSession = createCitizenSession(nextPhoneNumber());

		mockMvc.perform(get("/api/admin/reports").cookie(citizenSession))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.code", is("admin_required")));
	}

	@Test
	void adminCanReviewUpdateAndRetrieveAnyCitizensReport() throws Exception {
		String citizenPhone = nextPhoneNumber();
		Cookie citizenSession = createCitizenSession(citizenPhone);
		MockMultipartFile photo = new MockMultipartFile("photos", "report.jpg", "image/jpeg", PHOTO);
		MvcResult createResult = mockMvc.perform(multipart("/api/reports")
						.file(photo)
						.param("category", "roads")
						.param("description", "A large pothole is blocking the road.")
						.param("location", "MG Road, near the bus stop")
						.param("latitude", "28.6139")
						.param("longitude", "77.2090")
						.param("accuracy", "10")
						.cookie(citizenSession)
						.with(csrf()))
				.andExpect(status().isOk())
				.andReturn();
		String reportId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.reportId");

		String adminPhone = nextPhoneNumber();
		Cookie adminSession = createCitizenSession(adminPhone);
		jdbcTemplate.update(
				"UPDATE citizens SET account_role = 'ADMIN' WHERE phone_number = ?",
				adminPhone);
		String staffPhone = nextPhoneNumber();
		Cookie staffSession = createCitizenSession(staffPhone);
		jdbcTemplate.update(
				"UPDATE citizens SET account_role = 'STAFF' WHERE phone_number = ?",
				staffPhone);

		mockMvc.perform(get("/api/auth/session").cookie(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.role", is("ADMIN")));
		mockMvc.perform(get("/api/auth/session").cookie(staffSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.user.role", is("STAFF")));
		MvcResult staffListResult = mockMvc.perform(get("/api/admin/reports/staff").cookie(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()", is(1)))
				.andReturn();
		String staffId = JsonPath.read(staffListResult.getResponse().getContentAsString(), "$[0].id");

		MvcResult listResult = mockMvc.perform(get("/api/admin/reports").cookie(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reports.length()", is(1)))
				.andExpect(jsonPath("$.reports[0].citizenPhoneNumber", is(citizenPhone)))
				.andReturn();

		MvcResult detailsResult = mockMvc.perform(
						get("/api/admin/reports/{reportId}", reportId).cookie(adminSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description", is("A large pothole is blocking the road.")))
				.andExpect(jsonPath("$.photos.length()", is(1)))
				.andExpect(jsonPath("$.assignedTeam").value(nullValue()))
				.andExpect(jsonPath("$.assignedStaffId").value(nullValue()))
				.andReturn();
		String photoId = JsonPath.read(detailsResult.getResponse().getContentAsString(), "$.photos[0].photoId");

		mockMvc.perform(get("/api/admin/reports/{reportId}/photos/{photoId}", reportId, photoId)
						.cookie(adminSession))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(content().bytes(PHOTO));

		mockMvc.perform(patch("/api/admin/reports/{reportId}", reportId)
						.cookie(adminSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"resolved","assignedTeam":"roads"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code", is("resolution_photo_required")));

		mockMvc.perform(patch("/api/admin/reports/{reportId}", reportId)
						.cookie(adminSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"inProgress","assignedTeam":"roads","assignedStaffId":"%s"}
								""".formatted(staffId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("inProgress")))
				.andExpect(jsonPath("$.assignedTeam", is("roads")))
				.andExpect(jsonPath("$.assignedStaffId", is(staffId)))
				.andExpect(jsonPath("$.timeline.length()", is(4)));

		mockMvc.perform(post("/api/admin/reports/{reportId}/activities", reportId)
						.cookie(adminSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"visibility":"public","message":"The repair crew has started work."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.timeline.length()", is(5)));

		mockMvc.perform(post("/api/admin/reports/{reportId}/activities", reportId)
						.cookie(adminSession)
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"visibility":"internal","message":"Coordinate with the ward office."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.timeline.length()", is(6)))
				.andExpect(jsonPath("$.timeline[5].visibility", is("internal")));

		MockMultipartFile resolutionPhoto = new MockMultipartFile("photo", "fixed.jpg", "image/jpeg", PHOTO);
		mockMvc.perform(multipart("/api/admin/reports/{reportId}/resolve", reportId)
						.param("message", "The pothole was filled and resurfaced.")
						.cookie(adminSession)
						.with(csrf()))
				.andExpect(status().isBadRequest());

		MvcResult resolvedResult = mockMvc.perform(multipart("/api/admin/reports/{reportId}/resolve", reportId)
						.file(resolutionPhoto)
						.param("message", "The pothole was filled and resurfaced.")
						.param("assignedTeam", "roads")
						.param("assignedStaffId", staffId)
						.cookie(adminSession)
						.with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("resolved")))
				.andExpect(jsonPath("$.timeline.length()", is(7)))
				.andExpect(jsonPath("$.timeline[6].key", is("resolved")))
				.andExpect(jsonPath("$.timeline[6].photoUrl").isString())
				.andReturn();
		String resolutionPhotoUrl = JsonPath.read(
				resolvedResult.getResponse().getContentAsString(), "$.timeline[6].photoUrl");

		mockMvc.perform(get("/api/reports/{reportId}", reportId).cookie(citizenSession))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status", is("resolved")))
				.andExpect(jsonPath("$.timeline.length()", is(5)))
				.andExpect(jsonPath("$.timeline[4].photoUrl", is(
						"/api/reports/" + reportId + resolutionPhotoUrl.substring(resolutionPhotoUrl.lastIndexOf("/activities")))));

		String resolutionActivityId = JsonPath.read(
				resolvedResult.getResponse().getContentAsString(), "$.timeline[6].photoUrl");
		String activityPath = resolutionActivityId.substring(resolutionActivityId.indexOf("/activities/"));
		String activityId = activityPath.substring("/activities/".length(), activityPath.indexOf("/photo"));
		mockMvc.perform(get("/api/reports/{reportId}/activities/{activityId}/photo", reportId, activityId)
						.cookie(citizenSession))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(content().bytes(PHOTO));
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
		return "+9198765434%02d".formatted(phoneCounter.incrementAndGet());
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
