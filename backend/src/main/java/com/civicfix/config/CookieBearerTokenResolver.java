package com.civicfix.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.stereotype.Component;

@Component
public class CookieBearerTokenResolver implements BearerTokenResolver {

	public static final String COOKIE_NAME = "civicfix_session";

	private final DefaultBearerTokenResolver headerTokenResolver = new DefaultBearerTokenResolver();

	@Override
	public String resolve(HttpServletRequest request) {
		if (isPublicRequest(request)) {
			return null;
		}

		String headerToken = headerTokenResolver.resolve(request);
		if (headerToken != null) {
			return headerToken;
		}

		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}

		for (Cookie cookie : cookies) {
			if (COOKIE_NAME.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}

		return null;
	}

	private static boolean isPublicRequest(HttpServletRequest request) {
		if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return true;
		}

		String path = request.getRequestURI();
		String contextPath = request.getContextPath();
		if (!contextPath.isEmpty() && path.startsWith(contextPath)) {
			path = path.substring(contextPath.length());
		}
		return "/api/health".equals(path)
				|| "/api/auth/csrf".equals(path)
				|| "/api/auth/otp".equals(path)
				|| path.startsWith("/api/auth/otp/");
	}
}
