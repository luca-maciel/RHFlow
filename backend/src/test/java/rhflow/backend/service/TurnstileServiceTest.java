package rhflow.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TurnstileServiceTest {

    @Test
    void rejectsWhenSecretIsMissing() {
        TurnstileService service = new TurnstileService(
                RestClient.builder(),
                "",
                true
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validar("token", "203.0.113.1")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void sendsSecretTokenAndClientIpAndRejectsAnInvalidResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        TurnstileService service = new TurnstileService(builder, "secret-value", true);

        server.expect(requestTo("https://challenges.cloudflare.com/turnstile/v0/siteverify"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().string(
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.containsString("secret=secret-value"),
                                org.hamcrest.Matchers.containsString("response=challenge-token"),
                                org.hamcrest.Matchers.containsString("remoteip=203.0.113.1")
                        )
                ))
                .andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validar("challenge-token", "203.0.113.1")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        server.verify();
    }
}
