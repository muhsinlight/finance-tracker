package com.takuma.finance_tracker.security;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import com.takuma.finance_tracker.exception.SecurityErrorHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class SwaggerAuthEntryPoint implements AuthenticationEntryPoint {

	private final SecurityErrorHandler securityErrorHandler;

	public SwaggerAuthEntryPoint(SecurityErrorHandler securityErrorHandler) {
		this.securityErrorHandler = securityErrorHandler;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"finance-tracker\"");
		securityErrorHandler.commence(request, response, authException);
	}

}
