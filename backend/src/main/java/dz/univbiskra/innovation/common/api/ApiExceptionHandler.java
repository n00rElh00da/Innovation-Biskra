package dz.univbiskra.innovation.common.api;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import dz.univbiskra.innovation.common.web.RequestIdFilter;
import jakarta.validation.ConstraintViolationException;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ProblemDetail> handleValidation(
			MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		List<FieldErrorDetail> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
				.map(this::toFieldError)
				.distinct()
				.toList();
		ProblemDetail problem = problem(
				HttpStatus.BAD_REQUEST,
				"Validation failed",
				"One or more fields are invalid.",
				"VALIDATION_ERROR",
				request);
		problem.setProperty("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	ResponseEntity<ProblemDetail> handleConstraintViolation(
			ConstraintViolationException exception,
			HttpServletRequest request) {
		List<FieldErrorDetail> fieldErrors = exception.getConstraintViolations().stream()
				.map(violation -> new FieldErrorDetail(violation.getPropertyPath().toString(), "INVALID_VALUE"))
				.distinct()
				.toList();
		ProblemDetail problem = problem(
				HttpStatus.BAD_REQUEST,
				"Validation failed",
				"One or more values are invalid.",
				"VALIDATION_ERROR",
				request);
		problem.setProperty("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MissingServletRequestParameterException.class,
			MethodArgumentTypeMismatchException.class
	})
	ResponseEntity<ProblemDetail> handleInvalidRequest(HttpServletRequest request) {
		return response(problem(
				HttpStatus.BAD_REQUEST,
				"Invalid request",
				"The request is malformed or contains an invalid value.",
				"INVALID_REQUEST",
				request));
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ResponseEntity<ProblemDetail> handleUnsupportedMediaType(HttpServletRequest request) {
		return response(problem(
				HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"Unsupported media type",
				"The request content type is not supported.",
				"UNSUPPORTED_MEDIA_TYPE",
				request));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ProblemDetail> handleMethodNotAllowed(HttpServletRequest request) {
		return response(problem(
				HttpStatus.METHOD_NOT_ALLOWED,
				"Method not allowed",
				"The HTTP method is not supported for this resource.",
				"METHOD_NOT_ALLOWED",
				request));
	}

	@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
	ResponseEntity<ProblemDetail> handleNotFound(HttpServletRequest request) {
		return response(problem(
				HttpStatus.NOT_FOUND,
				"Resource not found",
				"The requested resource was not found.",
				"NOT_FOUND",
				request));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> handleConflict(HttpServletRequest request) {
		return response(problem(
				HttpStatus.CONFLICT,
				"Request conflicts with existing data",
				"The requested change conflicts with existing data.",
				"CONFLICT",
				request));
	}

	@ExceptionHandler(ResponseStatusException.class)
	ResponseEntity<ProblemDetail> handleResponseStatus(
			ResponseStatusException exception,
			HttpServletRequest request) {
		HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
		return response(problem(
				status,
				status.getReasonPhrase(),
				status.is4xxClientError() ? "The request could not be completed." : "The server could not complete the request.",
				status.is4xxClientError() ? "REQUEST_REJECTED" : "INTERNAL_ERROR",
				request));
	}

	private FieldErrorDetail toFieldError(FieldError error) {
		return new FieldErrorDetail(error.getField(), "INVALID_VALUE");
	}

	private ProblemDetail problem(
			HttpStatus status,
			String title,
			String detail,
			String code,
			HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		problem.setProperty("code", code);
		Object requestId = request.getAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE);
		if (requestId instanceof String requestIdValue) {
			problem.setProperty("requestId", requestIdValue);
		}
		return problem;
	}

	private ResponseEntity<ProblemDetail> response(ProblemDetail problem) {
		return ResponseEntity.status(problem.getStatus()).body(problem);
	}

	private record FieldErrorDetail(String field, String code) {
	}
}
