package com.clinic.Gateway_Service.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimiterFilterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-23T12:00:00Z"), ZoneOffset.UTC);
    private final RateLimiterFilter filter = new RateLimiterFilter(objectMapper, clock);

    @Test
    void preflightDoesNotConsumeTheRequestBudget() throws Exception {
        assertEquals(200, request("OPTIONS", "192.0.2.10", null).getStatus());
        for (int i = 0; i < 20; i++) {
            assertEquals(200, request("GET", "192.0.2.10", null).getStatus());
        }

        MockHttpServletResponse blocked = request("GET", "192.0.2.10", null);
        assertEquals(429, blocked.getStatus());
        assertEquals("0", blocked.getHeader("X-RateLimit-Remaining"));
        assertEquals("1", blocked.getHeader("Retry-After"));
        JsonNode body = objectMapper.readTree(blocked.getContentAsByteArray());
        assertEquals(429, body.path("status").asInt());
        assertEquals("192.0.2.10", body.path("ip").asText());
        assertEquals(1, body.path("retryAfterSeconds").asInt());
    }

    @Test
    void emptyForwardedAddressUsesTheConnectionAddress() throws Exception {
        MockHttpServletResponse first = request("GET", "192.0.2.20", ", ");
        MockHttpServletResponse second = request("GET", "192.0.2.20", null);

        assertEquals(200, first.getStatus());
        assertEquals("19", first.getHeader("X-RateLimit-Remaining"));
        assertEquals("18", second.getHeader("X-RateLimit-Remaining"));
    }

    private MockHttpServletResponse request(String method, String remoteAddress, String forwardedFor) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api/pacientes");
        request.setRemoteAddr(remoteAddress);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
