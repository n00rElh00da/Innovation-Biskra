package dz.univbiskra.innovation.common.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.List;

import org.springframework.core.MethodParameter;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MethodArgumentNotValidException;

import dz.univbiskra.innovation.common.web.RequestIdFilter;

class ApiExceptionHandlerTest {

	@Test
	void validationProblemContainsSafeFieldErrorsAndRequestId() throws Exception {
		Method method = ApiExceptionHandlerTest.class.getDeclaredMethod("sampleEndpoint", String.class);
		MethodParameter parameter = new MethodParameter(method, 0);
		BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
		bindingResult.addError(new FieldError(
				"request",
				"password",
				"sensitive-password-value",
				false,
				null,
				null,
				"Invalid value"));
		MethodArgumentNotValidException exception = new MethodArgumentNotValidException(parameter, bindingResult);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE, "request-123");

		ProblemDetail problem = new ApiExceptionHandler().handleValidation(exception, request).getBody();

		assertEquals(400, problem.getStatus());
		assertEquals("VALIDATION_ERROR", problem.getProperties().get("code"));
		assertEquals("request-123", problem.getProperties().get("requestId"));
		List<?> fieldErrors = (List<?>) problem.getProperties().get("fieldErrors");
		assertEquals(1, fieldErrors.size());
		assertTrue(fieldErrors.get(0).toString().contains("password"));
		assertTrue(fieldErrors.get(0).toString().contains("INVALID_VALUE"));
		assertFalse(problem.getProperties().toString().contains("sensitive-password-value"));
	}

	private static void sampleEndpoint(String password) {
	}
}
