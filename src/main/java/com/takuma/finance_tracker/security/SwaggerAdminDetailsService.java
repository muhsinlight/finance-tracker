package com.takuma.finance_tracker.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.entity.User;

public class SwaggerAdminDetailsService implements UserDetailsService {

	private final UserRepository userRepository;
	private final AllowedEmails allowedEmails;

	public SwaggerAdminDetailsService(UserRepository userRepository, AllowedEmails allowedEmails) {
		this.userRepository = userRepository;
		this.allowedEmails = allowedEmails;
	}

	@Override
	public UserDetails loadUserByUsername(String email) {
		User user = userRepository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
		if (!allowedEmails.contains(user.getEmail())) {
			throw new UsernameNotFoundException("User not found");
		}
		return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
				.password(user.getPasswordHash())
				.roles(user.getRole().name())
				.build();
	}

}
