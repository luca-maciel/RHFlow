package rhflow.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import rhflow.backend.service.RateLimitService;

import static org.junit.jupiter.api.Assertions.*;

class PasswordRecoveryRateLimitFilterTest {

    @Test
    void returns429WithMessageAfterFivePasswordRecoveryRequests() throws Exception {
        PasswordRecoveryRateLimitFilter filter =
                new PasswordRecoveryRateLimitFilter(new RateLimitService());

        for (int attempt = 0; attempt < 6; attempt++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setMethod("POST");
            request.setRequestURI("/auth/forgot-password");
            request.setRemoteAddr("203.0.113.8");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, new MockFilterChain());

            if (attempt < 5) {
                assertEquals(200, response.getStatus());
            } else {
                assertEquals(429, response.getStatus());
                assertTrue(response.getContentAsString().contains("5 solicitações"));
            }
        }
    }
}
