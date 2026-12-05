package rhflow.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TurnstileService {

    private static final String SITEVERIFY_URL =
            "https://challenges.cloudflare.com/turnstile/v0/siteverify";

    private final RestClient restClient;
    private final String secretKey;
    private final boolean enabled;

    @Autowired
    public TurnstileService(
            @Value("${app.turnstile.secret-key:}") String secretKey,
            @Value("${app.turnstile.enabled:true}") boolean enabled) {
        this(RestClient.builder(), secretKey, enabled);
    }

    TurnstileService(RestClient.Builder restClientBuilder, String secretKey, boolean enabled) {
        this.restClient = restClientBuilder.build();
        this.secretKey = secretKey;
        this.enabled = enabled;
    }

    public void validar(String token, String clientIp) {
        if (!enabled) {
            return;
        }
        if (!StringUtils.hasText(secretKey)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A validação humana está indisponível. Tente novamente mais tarde."
            );
        }
        if (!StringUtils.hasText(token)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Conclua a validação humana antes de continuar."
            );
        }

        LinkedMultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secretKey);
        form.add("response", token);
        if (StringUtils.hasText(clientIp)) {
            form.add("remoteip", clientIp);
        }

        SiteVerifyResponse result = restClient.post()
                .uri(SITEVERIFY_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(SiteVerifyResponse.class);

        if (result == null || !result.success()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A validação humana falhou. Atualize o desafio e tente novamente."
            );
        }
    }

    private record SiteVerifyResponse(boolean success) {}
}