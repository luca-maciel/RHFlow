package rhflow.backend.service;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final RestClient restClient;
    private final String from;
    private final String apiKey;

    public EmailService(
            @Value("${app.mail.from}") String from,
            @Value("${app.mail.resend-api-key:}") String apiKey) {
        this.restClient = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .build();
        this.from = "RHFlow <" + from.trim() + ">";
        this.apiKey = apiKey.trim();
    }

    @Async
    public void enviarCodigoRecuperacao(String destinatario, String nomeUsuario, String codigo) {
        log.info("Iniciando disparo HTTP (Resend) para {} usando remetente {}", destinatario, from);
        try {
            String texto = """
                    Olá, %s!

                    Recebemos uma solicitação para redefinir a senha da sua conta no RHFlow.

                    Seu código de verificação é: %s

                    Este código expira em 15 minutos e pode ser utilizado apenas uma vez.
                    Se você não solicitou esta alteração, ignore este e-mail.

                    Atenciosamente,
                    Equipe RHFlow
                    """.formatted(nomeUsuario, codigo);

            Map<String, Object> payload = Map.of(
                    "from", from,
                    "to", List.of(destinatario),
                    "subject", "RHFlow - Código de recuperação de senha",
                    "text", texto
            );

            restClient.post()
                    .uri("/emails")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("E-mail de recuperacao enviado com sucesso via Resend para {}", destinatario);
        } catch (Exception e) {
            log.error("ERRO AO ENVIAR E-MAIL via Resend para {}: {}", destinatario, e.getMessage(), e);
        }
    }
}