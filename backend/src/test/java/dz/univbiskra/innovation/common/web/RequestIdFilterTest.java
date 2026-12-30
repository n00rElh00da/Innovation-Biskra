package dz.univbiskra.innovation.common.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestIdFilterTest {

	@Test
	void generatesAResponseIdInsteadOfTrustingClientInput() throws Exception {
		RequestIdFilter filter = new RequestIdFilter();
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader(RequestIdFilter.REQUEST_ID_HEADER, "untrusted-client-value");
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		String requestId = response.getHeader(RequestIdFilter.REQUEST_ID_HEADER);
		assertNotNull(requestId);
		assertNotEquals("untrusted-client-value", requestId);
		assertEquals(requestId, request.getAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE));
	}
}
