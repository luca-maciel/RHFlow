package rhflow.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.web.server.ResponseStatusException;
import rhflow.backend.dto.ForgotPasswordRequest;
import rhflow.backend.dto.ResetPasswordRequest;
import rhflow.backend.entity.postgresql.Usuario;
import rhflow.backend.exception.BusinessException;
import rhflow.backend.repository.postgresql.UsuarioRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceRecoveryTest {

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private AuditoriaService auditoriaService;
    private EmailService emailService;
    private TurnstileService turnstileService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        JwtEncoder jwtEncoder = mock(JwtEncoder.class);
        auditoriaService = mock(AuditoriaService.class);
        emailService = mock(EmailService.class);
        turnstileService = mock(TurnstileService.class);
        authService = new AuthService(
                usuarioRepository,
                passwordEncoder,
                jwtEncoder,
                auditoriaService,
                emailService,
                turnstileService,
                60
        );
    }

    @Test
    void validatesHumanChallengeBeforeLookingUpTheEmail() {
        doThrow(new ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST,
                "invalid challenge"
        )).when(turnstileService).validar("invalid-token", "203.0.113.4");

        assertThrows(
                ResponseStatusException.class,
                () -> authService.solicitarRecuperacaoSenha(
                        new ForgotPasswordRequest("person@example.com", "invalid-token"),
                        "203.0.113.4"
                )
        );

        verifyNoInteractions(usuarioRepository, emailService);
    }

    @Test
    void looksUpOnlyActiveUsersAndDoesNotSendForUnknownEmails() {
        when(usuarioRepository.findByEmailIgnoreCaseAndAtivoTrue("unknown@example.com"))
                .thenReturn(Optional.empty());

        authService.solicitarRecuperacaoSenha(
                new ForgotPasswordRequest(" Unknown@Example.com ", "valid-token"),
                "203.0.113.4"
        );

        verify(usuarioRepository).findByEmailIgnoreCaseAndAtivoTrue("unknown@example.com");
        verifyNoInteractions(emailService);
    }

    @Test
    void doesNotSendAnotherCodeDuringEmailCooldown() {
        Usuario usuario = new Usuario();
        usuario.setResetTokenGeradoEm(LocalDateTime.now().minusSeconds(30));
        when(usuarioRepository.findByEmailIgnoreCaseAndAtivoTrue("person@example.com"))
                .thenReturn(Optional.of(usuario));

        authService.solicitarRecuperacaoSenha(
                new ForgotPasswordRequest("person@example.com", "valid-token"),
                "203.0.113.4"
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(emailService);
    }

    @Test
    void invalidatesRecoveryCodeAfterFifthInvalidAttempt() {
        Usuario usuario = new Usuario();
        usuario.setResetTokenHash("hashed-code");
        usuario.setResetTokenExpiraEm(LocalDateTime.now().plusMinutes(5));
        usuario.setResetTokenTentativas(4);
        when(usuarioRepository.findByEmailIgnoreCaseAndAtivoTrue("person@example.com"))
                .thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("111111", "hashed-code")).thenReturn(false);

        assertThrows(
                BusinessException.class,
                () -> authService.redefinirSenha(
                        new ResetPasswordRequest(" Person@Example.com ", "111111", "new-password")
                )
        );

        assertNull(usuario.getResetTokenHash());
        assertNull(usuario.getResetTokenExpiraEm());
        assertEquals(0, usuario.getResetTokenTentativas());
        verify(usuarioRepository).save(usuario);
    }
}
