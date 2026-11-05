package com.takuma.finance_tracker.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.exception.SecurityErrorHandler;
import com.takuma.finance_tracker.security.AllowedEmails;
import com.takuma.finance_tracker.security.AuthRateLimitFilter;
import com.takuma.finance_tracker.security.JwtAuthenticationFilter;
import com.takuma.finance_tracker.security.SwaggerAdminDetailsService;
import com.takuma.finance_tracker.security.SwaggerAuthEntryPoint;

@Configuration
public class SecurityConfig {

	private final AuthRateLimitFilter authRateLimitFilter;
	private final JwtAuthenticationFilter jwtAuthenticationFilter;
	private final SecurityErrorHandler securityErrorHandler;
	private final List<String> allowedOrigins;

	public SecurityConfig(AuthRateLimitFilter authRateLimitFilter, JwtAuthenticationFilter jwtAuthenticationFilter,
			SecurityErrorHandler securityErrorHandler,
			@Value("${finance.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}") String allowedOrigins) {
		this.authRateLimitFilter = authRateLimitFilter;
		this.jwtAuthenticationFilter = jwtAuthenticationFilter;
		this.securityErrorHandler = securityErrorHandler;
		List<String> origins = new ArrayList<>();
		for (String part : allowedOrigins.split(",")) {
			if (part == null || part.isBlank()) {
				continue;
			}
			origins.add(part.trim());
		}
		this.allowedOrigins = List.copyOf(origins);
	}

	@Bean
	FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration() {
		FilterRegistrationBean<AuthRateLimitFilter> registration = new FilterRegistrationBean<>(authRateLimitFilter);
		registration.setEnabled(false);
		return registration;
	}

	@Bean
	FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration() {
		FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(
				jwtAuthenticationFilter);
		registration.setEnabled(false);
		return registration;
	}

	@Bean
	AuthenticationProvider swaggerAuthenticationProvider(PasswordEncoder passwordEncoder, UserRepository userRepository,
			AllowedEmails allowedEmails) {
		DaoAuthenticationProvider provider = new DaoAuthenticationProvider(
				new SwaggerAdminDetailsService(userRepository, allowedEmails));
		provider.setPasswordEncoder(passwordEncoder);
		return provider;
	}

	@Bean
	@Order(1)
	SecurityFilterChain swaggerSecurityFilterChain(HttpSecurity http, AuthenticationProvider swaggerAuthenticationProvider)
			throws Exception {
		http.securityMatcher("/swagger-ui/**", "/swagger-ui.html", "/webjars/**", "/v3/api-docs", "/v3/api-docs/**")
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(handler -> handler
						.authenticationEntryPoint(new SwaggerAuthEntryPoint(securityErrorHandler))
						.accessDeniedHandler(securityErrorHandler))
				.authorizeHttpRequests(auth -> auth.anyRequest().hasRole("ADMIN"))
				.httpBasic(Customizer.withDefaults())
				.authenticationProvider(swaggerAuthenticationProvider);
		return http.build();
	}

	@Bean
	@Order(2)
	SecurityFilterChain securityFilterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource)
			throws Exception {
		http.csrf(csrf -> csrf.disable())
				.cors(cors -> cors.configurationSource(corsConfigurationSource))
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(handler -> handler
						.authenticationEntryPoint(securityErrorHandler)
						.accessDeniedHandler(securityErrorHandler))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login",
								"/api/auth/logout")
						.permitAll()
						.anyRequest()
						.authenticated())
				.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(allowedOrigins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		configuration.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
