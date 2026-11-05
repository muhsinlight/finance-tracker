package com.takuma.finance_tracker.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class ErrorResponseFactory {

	public ResponseEntity<ProblemDetail> apiError(HttpStatus status, String detail) {
		return build(status, detail, ErrorOrigin.API);
	}

	public ResponseEntity<ProblemDetail> databaseError(DataAccessException exception) {
		if (exception.getCause() instanceof ConstraintViolationException violation
				&& isEmailTaken(violation.getConstraintName())) {
			return build(HttpStatus.CONFLICT, "Email already taken", ErrorOrigin.DATA_ACCESS);
		}
		if (exception instanceof DataIntegrityViolationException
				|| exception instanceof OptimisticLockingFailureException
				|| exception instanceof PessimisticLockingFailureException) {
			return build(HttpStatus.CONFLICT, "Data conflict", ErrorOrigin.DATA_ACCESS);
		}
		if (exception instanceof DataAccessResourceFailureException
				|| exception instanceof TransientDataAccessResourceException
				|| exception instanceof QueryTimeoutException) {
			return build(HttpStatus.SERVICE_UNAVAILABLE, "Database unavailable", ErrorOrigin.DATA_ACCESS);
		}
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", ErrorOrigin.DATA_ACCESS);
	}

	public ResponseEntity<ProblemDetail> unexpectedError() {
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", ErrorOrigin.UNEXPECTED);
	}

	private boolean isEmailTaken(String constraintName) {
		return "users_email_unique".equals(constraintName) || "users_email_lower_unique".equals(constraintName);
	}

	private ResponseEntity<ProblemDetail> build(HttpStatus status, String detail, ErrorOrigin origin) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(status.getReasonPhrase());
		problem.setProperty("origin", origin.name());
		return ResponseEntity.status(status).body(problem);
	}

}
