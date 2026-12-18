package com.hr_management;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import com.hr_management.Service.NotificationService;
import com.hr_management.Service.WorkforceInsightsService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:5173,http://127.0.0.1:5173")
class HrManagementApplicationTests {

	@Autowired
	private CorsConfigurationSource corsConfigurationSource;

	@Autowired
	private NotificationService notificationService;

	@Autowired
	private WorkforceInsightsService workforceInsightsService;

	@Test
	void contextLoads() {
	}

	@Test
	void corsAllowsBothLocalFrontendOrigins() {
		CorsConfiguration cors = corsConfigurationSource.getCorsConfiguration(
				new MockHttpServletRequest("OPTIONS", "/api/auth/login"));

		assertNotNull(cors);
		assertNotNull(cors.checkOrigin("http://localhost:5173"));
		assertNotNull(cors.checkOrigin("http://127.0.0.1:5173"));
	}

	@Test
	void notificationsCanBeListed() {
		assertNotNull(notificationService.list("admin@example.com"));
	}

	@Test
	void workforceInsightsCanBeSummarized() {
		assertNotNull(workforceInsightsService.summary());
	}

}
