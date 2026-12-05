package rhflow.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {

    @Test
    void allowsFiveRequestsThenRejectsTheSixthForIp() {
        RateLimitService service = new RateLimitService();

        for (int attempt = 0; attempt < 5; attempt++) {
            assertTrue(service.tryAcquire("203.0.113.10"));
        }

        assertFalse(service.tryAcquire("203.0.113.10"));
        assertTrue(service.tryAcquire("203.0.113.11"));
    }

    @Test
    void resolvesClientIpUsingCloudflareThenForwardedForThenRemoteAddress() {
        RateLimitService service = new RateLimitService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");
        request.addHeader("X-Forwarded-For", "198.51.100.1, 198.51.100.2");

        assertEquals("198.51.100.1", service.resolveClientIp(request));

        request.addHeader("CF-Connecting-IP", "203.0.113.5");
        assertEquals("203.0.113.5", service.resolveClientIp(request));
    }
}
