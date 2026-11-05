package com.takuma.finance_tracker.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private final ErrorResponseFactory errorResponseFactory;

	public GlobalExceptionHandler(ErrorResponseFactory errorResponseFactory) {
		this.errorResponseFactory = errorResponseFactory;
	}

	@ExceptionHandler({ NotFoundException.class, NoResourceFoundException.class })
	ResponseEntity<ProblemDetail> notFound() {
		return errorResponseFactory.apiError(HttpStatus.NOT_FOUND, "Not found");
	}

	@ExceptionHandler(UnauthorizedException.class)
	ResponseEntity<ProblemDetail> unauthorized() {
		return errorResponseFactory.apiError(HttpStatus.UNAUTHORIZED, "Invalid email or password");
	}

	@ExceptionHandler(ExchangeRateUnavailableException.class)
	ResponseEntity<ProblemDetail> exchangeRateUnavailable() {
		return errorResponseFactory.apiError(HttpStatus.SERVICE_UNAVAILABLE, "Exchange rate unavailable");
	}

	@ExceptionHandler(MailUnavailableException.class)
	ResponseEntity<ProblemDetail> mailUnavailable() {
		return errorResponseFactory.apiError(HttpStatus.SERVICE_UNAVAILABLE, "Mail unavailable");
	}

	@ExceptionHandler(ReceiptReaderUnavailableException.class)
	ResponseEntity<ProblemDetail> receiptReaderUnavailable() {
		return errorResponseFactory.apiError(HttpStatus.SERVICE_UNAVAILABLE, "Receipt reader unavailable");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> invalidBody(MethodArgumentNotValidException exception) {
		StringBuilder fields = new StringBuilder();
		for (FieldError error : exception.getBindingResult().getFieldErrors()) {
			if (!fields.isEmpty()) {
				fields.append(", ");
			}
			fields.append(error.getField());
		}
		String detail = fields.isEmpty() ? "Invalid request" : "Invalid request: " + fields;
		return errorResponseFactory.apiError(HttpStatus.BAD_REQUEST, detail);
	}

	@ExceptionHandler({ InvalidRequestException.class, HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class })
	ResponseEntity<ProblemDetail> invalidRequest() {
		return errorResponseFactory.apiError(HttpStatus.BAD_REQUEST, "Invalid request");
	}

	@ExceptionHandler(DataAccessException.class)
	ResponseEntity<ProblemDetail> databaseError(DataAccessException exception) {
		ResponseEntity<ProblemDetail> response = errorResponseFactory.databaseError(exception);
		if (response.getStatusCode().is5xxServerError()) {
			log.error("Database error", exception);
		}
		return response;
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> unexpected(Exception exception) {
		if (exception instanceof ErrorResponse springError) {
			ProblemDetail body = springError.getBody();
			if (body == null) {
				HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
				return errorResponseFactory.apiError(status, status.getReasonPhrase());
			}
			var properties = body.getProperties();
			if (properties == null || !properties.containsKey("origin")) {
				body.setProperty("origin", ErrorOrigin.API.name());
			}
			return ResponseEntity.status(springError.getStatusCode()).body(body);
		}
		log.error("Unexpected error", exception);
		return errorResponseFactory.unexpectedError();
	}

}
