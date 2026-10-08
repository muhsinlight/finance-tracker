package com.takuma.finance_tracker.security;

import java.io.IOException;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.takuma.finance_tracker.exception.ErrorOrigin;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

	private final AuthRateLimiter authRateLimiter;
	private final JsonMapper jsonMapper;

	public AuthRateLimitFilter(AuthRateLimiter authRateLimiter, JsonMapper jsonMapper) {
		this.authRateLimiter = authRateLimiter;
		this.jsonMapper = jsonMapper;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (!isAuthPost(request)) {
			filterChain.doFilter(request, response);
			return;
		}
		String clientKey = clientKey(request);
		if (!authRateLimiter.tryConsume(clientKey)) {
			writeTooManyRequests(response);
			return;
		}
		filterChain.doFilter(request, response);
	}

	private boolean isAuthPost(HttpServletRequest request) {
		if (!HttpMethod.POST.matches(request.getMethod())) {
			return false;
		}
		String path = request.getRequestURI();
		return "/api/auth/login".equals(path) || "/api/auth/register".equals(path)
				|| "/api/auth/password".equals(path) || "/api/auth/password/code".equals(path);
	}

	private String clientKey(HttpServletRequest request) {
		String remote = request.getRemoteAddr();
		if (remote == null || remote.isBlank()) {
			return "unknown";
		}
		return remote;
	}

	private void writeTooManyRequests(HttpServletResponse response) throws IOException {
		ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
				"Too many auth attempts. Try again later.");
		body.setTitle(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase());
		body.setProperty("origin", ErrorOrigin.API.name());
		response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		jsonMapper.writeValue(response.getOutputStream(), body);
	}

}
