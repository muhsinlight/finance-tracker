package com.takuma.finance_tracker.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.takuma.finance_tracker.dataaccess.PasswordChangeCodeRepository;
import com.takuma.finance_tracker.dataaccess.UserRepository;
import com.takuma.finance_tracker.dto.AuthTokenResponse;
import com.takuma.finance_tracker.dto.ChangePasswordRequest;
import com.takuma.finance_tracker.dto.LoginRequest;
import com.takuma.finance_tracker.dto.RegisterRequest;
import com.takuma.finance_tracker.entity.PasswordChangeCode;
import com.takuma.finance_tracker.entity.User;
import com.takuma.finance_tracker.exception.InvalidRequestException;
import com.takuma.finance_tracker.exception.NotFoundException;
import com.takuma.finance_tracker.exception.UnauthorizedException;
import com.takuma.finance_tracker.mail.PasswordChangeMailSender;
import com.takuma.finance_tracker.security.AllowedEmails;
import com.takuma.finance_tracker.security.AuthUser;
import com.takuma.finance_tracker.security.JwtService;
import com.takuma.finance_tracker.service.AuthService;
import com.takuma.finance_tracker.service.support.CurrentUserProvider;
import com.takuma.finance_tracker.service.support.PasswordChangeCodeFactory;

@Service
public class AuthServiceImpl implements AuthService {

	private final UserRepository userRepository;
	private final PasswordChangeCodeRepository passwordChangeCodeRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final Clock clock;
	private final CurrentUserProvider currentUserProvider;
	private final PasswordChangeCodeFactory passwordChangeCodeFactory;
	private final PasswordChangeMailSender passwordChangeMailSender;
	private final int codeTtlMinutes;
	private final TransactionTemplate transactionTemplate;
	private final AllowedEmails allowedEmails;
	private final String dummyPasswordHash;

	public AuthServiceImpl(UserRepository userRepository, PasswordChangeCodeRepository passwordChangeCodeRepository,
			PasswordEncoder passwordEncoder, JwtService jwtService, Clock clock,
			CurrentUserProvider currentUserProvider, PasswordChangeCodeFactory passwordChangeCodeFactory,
			PasswordChangeMailSender passwordChangeMailSender, PlatformTransactionManager transactionManager,
			@Value("${finance.password-code.ttl-minutes:10}") int codeTtlMinutes, AllowedEmails allowedEmails) {
		this.userRepository = userRepository;
		this.passwordChangeCodeRepository = passwordChangeCodeRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.clock = clock;
		this.currentUserProvider = currentUserProvider;
		this.passwordChangeCodeFactory = passwordChangeCodeFactory;
		this.passwordChangeMailSender = passwordChangeMailSender;
		this.codeTtlMinutes = codeTtlMinutes;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
		this.allowedEmails = allowedEmails;
		this.dummyPasswordHash = passwordEncoder.encode("not-a-real-password");
	}

	@Override
	@Transactional
	public AuthTokenResponse register(RegisterRequest request) {
		ensureEmailAllowed(request.email());
		User saved = userRepository.save(User.registerNew(request.email(),
				passwordEncoder.encode(request.password()), clock.instant()));
		return tokenFor(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public AuthTokenResponse login(LoginRequest request) {
		User user = null;
		if (allowedEmails.contains(request.email())) {
			user = userRepository.findByEmailIgnoreCase(request.email()).orElse(null);
		}
		if (user == null) {
			// Same BCrypt cost as a real check, so response time does not reveal which emails exist.
			passwordEncoder.matches(request.password(), dummyPasswordHash);
			throw new UnauthorizedException();
		}
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new UnauthorizedException();
		}
		return tokenFor(user);
	}

	@Override
	public void sendPasswordCode() {
		passwordChangeMailSender.ensureEnabled();
		IssuedCode issued = transactionTemplate.execute(status -> storePasswordCode());
		if (issued == null) {
			throw new IllegalStateException("Password code was not stored");
		}
		passwordChangeMailSender.send(issued.email(), issued.code());
	}

	private IssuedCode storePasswordCode() {
		Long userId = currentUserProvider.userId();
		User user = userRepository.findById(userId).orElseThrow(NotFoundException::new);
		String code = passwordChangeCodeFactory.nextCode();
		Instant now = clock.instant();
		Instant expiresAt = now.plus(Duration.ofMinutes(codeTtlMinutes));
		String codeHash = passwordEncoder.encode(code);
		PasswordChangeCode pending = passwordChangeCodeRepository.findByUserId(userId).orElse(null);
		if (pending == null) {
			passwordChangeCodeRepository.save(PasswordChangeCode.issue(userId, codeHash, now, expiresAt));
		}
		else {
			pending.replace(codeHash, now, expiresAt);
		}
		return new IssuedCode(user.getEmail(), code);
	}

	@Override
	@Transactional(noRollbackFor = InvalidRequestException.class)
	public AuthTokenResponse changePassword(ChangePasswordRequest request) {
		Long userId = currentUserProvider.userId();
		PasswordChangeCode pending = passwordChangeCodeRepository.findLockedByUserId(userId)
				.orElseThrow(InvalidRequestException::new);
		if (pending.isExpired(clock.instant()) || pending.tooManyAttempts()) {
			passwordChangeCodeRepository.delete(pending);
			throw new InvalidRequestException();
		}
		if (!passwordEncoder.matches(request.code(), pending.getCodeHash())) {
			pending.recordFailedAttempt();
			if (pending.tooManyAttempts()) {
				passwordChangeCodeRepository.delete(pending);
			}
			throw new InvalidRequestException();
		}
		User user = userRepository.findById(userId).orElseThrow(NotFoundException::new);
		user.changePassword(passwordEncoder.encode(request.newPassword()));
		passwordChangeCodeRepository.delete(pending);
		return tokenFor(user);
	}

	private void ensureEmailAllowed(String email) {
		if (!allowedEmails.contains(email)) {
			throw new UnauthorizedException();
		}
	}

	private record IssuedCode(String email, String code) {
	}

	private AuthTokenResponse tokenFor(User user) {
		String token = jwtService.createToken(new AuthUser(user.getId(), user.getEmail(), user.getTokenVersion()));
		return new AuthTokenResponse(token, jwtService.expirationSeconds());
	}

}
