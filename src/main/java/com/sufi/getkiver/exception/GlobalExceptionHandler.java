package com.sufi.getkiver.exception;

import com.sufi.getkiver.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataAccessException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
		List<String> messages = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.toList();
		return build(HttpStatus.BAD_REQUEST, messages);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
		List<String> messages = ex.getConstraintViolations().stream()
				.map(violation -> violation.getMessage())
				.distinct()
				.toList();
		return build(HttpStatus.BAD_REQUEST, messages.isEmpty() ? List.of("Invalid request") : messages);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException ex) {
		String name = ex.getParameterName();
		String message = ("lat".equals(name) || "lon".equals(name))
				? "Latitude and longitude are required"
				: name + " is required";
		return build(HttpStatus.BAD_REQUEST, List.of(message));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		String name = ex.getName();
		String message = "radiusKm".equals(name)
				? "Radius must be between 1 and 100 km"
				: name + " has an invalid value";
		return build(HttpStatus.BAD_REQUEST, List.of(message));
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
		return build(HttpStatus.BAD_REQUEST, List.of(ex.getMessage()));
	}

	@ExceptionHandler(ExternalApiException.class)
	public ResponseEntity<ErrorResponse> handleExternalApi(ExternalApiException ex) {
		log.warn("External API request failed: {}", ex.getMessage());
		return build(HttpStatus.BAD_GATEWAY, List.of(ex.getMessage()));
	}

	@ExceptionHandler(NotFoundException.class)
	public ResponseEntity<ErrorResponse> handleNotFound(NotFoundException ex) {
		return build(HttpStatus.NOT_FOUND, List.of(ex.getMessage()));
	}

	@ExceptionHandler(DataAccessException.class)
	public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex) {
		log.error("Database request failed", ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, List.of("Unable to read data. Please try again."));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
		log.error("Unexpected API error", ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, List.of("Unable to process request. Please try again."));
	}

	private ResponseEntity<ErrorResponse> build(HttpStatus status, List<String> messages) {
		String message = messages == null || messages.isEmpty() ? status.getReasonPhrase() : String.join(" ", messages);
		return ResponseEntity.status(status)
				.body(new ErrorResponse(LocalDateTime.now(), status.value(), status.getReasonPhrase(), message, messages));
	}
}
