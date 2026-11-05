package com.takuma.finance_tracker.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.entity.User;

@Component
public class SeedOwnerPasswordCheck implements ApplicationRunner {

	private static final String DEFAULT_SEED_PASSWORD = "password";

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String seedEmail;
	private final String seedPassword;

	public SeedOwnerPasswordCheck(UserRepository userRepository, PasswordEncoder passwordEncoder,
			@Value("${finance.seed-user-email}") String seedEmail,
			@Value("${finance.seed-user-password:}") String seedPassword) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.seedEmail = seedEmail;
		this.seedPassword = seedPassword;
	}

	@Override
	public void run(ApplicationArguments args) {
		User owner = userRepository.findByEmailIgnoreCase(seedEmail).orElse(null);
		if (owner == null || !passwordEncoder.matches(DEFAULT_SEED_PASSWORD, owner.getPasswordHash())) {
			return;
		}
		if (seedPassword == null || seedPassword.length() < 8 || DEFAULT_SEED_PASSWORD.equals(seedPassword)) {
			throw new IllegalStateException(
					"Seed owner still uses the default password. Set SEED_USER_PASSWORD in .env (at least 8 characters).");
		}
		owner.changePassword(passwordEncoder.encode(seedPassword));
		userRepository.save(owner);
	}

}
