package com.takuma.finance_tracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI openAPI() {
		final String bearerAuth = "bearerAuth";
		return new OpenAPI()
				.info(new Info().title("finance-tracker").version("0.0.1-SNAPSHOT")
						.description("Once login or register, copy data.accessToken, then Authorize (Bearer is added for you)."))
				.addSecurityItem(new SecurityRequirement().addList(bearerAuth))
				.components(new Components().addSecuritySchemes(bearerAuth, new SecurityScheme()
						.type(SecurityScheme.Type.HTTP)
						.scheme("bearer")
						.bearerFormat("JWT")));
	}

}
