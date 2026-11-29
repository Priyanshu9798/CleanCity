package com.cleancity.common.api;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolationException;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.cleancity.address.api.AddressNotFoundException;
import com.cleancity.address.api.InvalidAddressRequestException;
import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.common.api.ApiForbiddenException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.identity.api.InvalidRegistrationException;
import com.cleancity.identity.api.InvalidVerificationTokenException;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.identity.email.CollectionCodeDeliveryException;
import com.cleancity.pickup.api.EvidenceStorageException;
import com.cleancity.municipality.api.MunicipalityNotFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(
			MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						error -> error.getField(),
						error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
						(first, duplicate) -> first));

		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request validation failed.",
				fieldErrors,
				traceId(request)));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadableRequest(
			HttpMessageNotReadableException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request body is invalid.",
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleArgumentTypeMismatch(
			MethodArgumentTypeMismatchException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request parameter is invalid.",
				Map.of(exception.getName(), "Provide a value in the required format."),
				traceId(request)));
	}

	@ExceptionHandler(ApiFieldValidationException.class)
	public ResponseEntity<ApiError> handleApiFieldValidation(
			ApiFieldValidationException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request validation failed.",
				Map.of(exception.getField(), exception.getMessage()),
				traceId(request)));
	}

	@ExceptionHandler(ApiForbiddenException.class)
	public ResponseEntity<ApiError> handleApiForbidden(
			ApiForbiddenException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(
				"FORBIDDEN",
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(ApiNotFoundException.class)
	public ResponseEntity<ApiError> handleApiNotFound(
			ApiNotFoundException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
				exception.getCode(),
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(ApiConflictException.class)
	public ResponseEntity<ApiError> handleApiConflict(
			ApiConflictException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
				exception.getCode(),
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ApiError> handleDataConflict(
			DataIntegrityViolationException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(
				"RESOURCE_CONFLICT",
				"Request conflicts with existing data or capacity.",
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(InvalidRegistrationException.class)
	public ResponseEntity<ApiError> handleInvalidRegistration(
			InvalidRegistrationException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request validation failed.",
				Map.of(exception.getField(), exception.getMessage()),
				traceId(request)));
	}

	@ExceptionHandler(InvalidAddressRequestException.class)
	public ResponseEntity<ApiError> handleInvalidAddressRequest(
			InvalidAddressRequestException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request validation failed.",
				Map.of(exception.getField(), exception.getMessage()),
				traceId(request)));
	}

	@ExceptionHandler(AddressNotFoundException.class)
	public ResponseEntity<ApiError> handleAddressNotFound(
			AddressNotFoundException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
				"ADDRESS_NOT_FOUND",
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(MunicipalityNotFoundException.class)
	public ResponseEntity<ApiError> handleMunicipalityNotFound(
			MunicipalityNotFoundException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
				"MUNICIPALITY_NOT_FOUND",
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(InvalidVerificationTokenException.class)
	public ResponseEntity<ApiError> handleInvalidVerificationToken(
			InvalidVerificationTokenException exception,
			HttpServletRequest request) {
		return ResponseEntity.badRequest().body(new ApiError(
				"INVALID_VERIFICATION_TOKEN",
				exception.getMessage(),
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(EmailDeliveryException.class)
	public ResponseEntity<ApiError> handleEmailDelivery(
			EmailDeliveryException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
				"EMAIL_DELIVERY_UNAVAILABLE",
				"Email delivery is temporarily unavailable. Please try again later.",
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(CollectionCodeDeliveryException.class)
	public ResponseEntity<ApiError> handleCollectionCodeDelivery(
			CollectionCodeDeliveryException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
				"COLLECTION_CODE_DELIVERY_UNAVAILABLE",
				"Collection code delivery is temporarily unavailable. Please try again later.",
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(EvidenceStorageException.class)
	public ResponseEntity<ApiError> handleEvidenceStorage(
			EvidenceStorageException exception,
			HttpServletRequest request) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError(
				"EVIDENCE_STORAGE_UNAVAILABLE",
				"Collection evidence storage is temporarily unavailable. Please try again later.",
				Map.of(),
				traceId(request)));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiError> handleConstraintViolation(
			ConstraintViolationException exception,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = exception.getConstraintViolations().stream()
				.collect(Collectors.toMap(
						violation -> violation.getPropertyPath().toString(),
						violation -> violation.getMessage(),
						(first, duplicate) -> first));
		return ResponseEntity.badRequest().body(new ApiError(
				"VALIDATION_ERROR",
				"Request validation failed.",
				fieldErrors,
				traceId(request)));
	}

	private String traceId(HttpServletRequest request) {
		Object traceId = request.getAttribute("traceId");
		return traceId == null ? UUID.randomUUID().toString() : traceId.toString();
	}
}
