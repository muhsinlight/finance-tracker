package com.takuma.finance_tracker.service.support;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.takuma.finance_tracker.exception.UnauthorizedException;
import com.takuma.finance_tracker.security.AuthUser;

@Component
public class CurrentUserProvider {

	public Long userId() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser authUser)) {
			throw new UnauthorizedException();
		}
		return authUser.userId();
	}

}
