package rhflow.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        String email,

        String turnstileToken
) {
    public ForgotPasswordRequest {
        if (email != null) {
            email = email.trim();
        }
    }
}