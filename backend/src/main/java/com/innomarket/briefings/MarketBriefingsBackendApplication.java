package com.innomarket.briefings;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;

@SpringBootApplication
public class MarketBriefingsBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(MarketBriefingsBackendApplication.class, args);
	}

	@Bean
	public AuthenticationManager authenticationManager() {
		return authentication -> {
			throw new UnsupportedOperationException(
					"Username/password authentication is not supported. Use Cognito JWT authentication."
			);
		};
	}

}