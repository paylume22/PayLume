package com.workharbor.hr.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestMdcFilterTest {
    @Test
    void exposesRequestIdDuringProcessingAndClearsItOnFailure() {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        request.addHeader("X-Request-ID", "local-trace-1");

        assertThrows(ServletException.class, () -> new RequestMdcFilter().doFilter(request, response, (req, res) -> {
            assertEquals("local-trace-1", MDC.get("requestId"));
            throw new ServletException("Example failure");
        }));
        assertEquals("local-trace-1", response.getHeader("X-Request-ID"));
        assertNull(MDC.get("requestId"));
    }
}
