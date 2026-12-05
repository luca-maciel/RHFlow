package rhflow.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import rhflow.backend.service.RateLimitService;

import java.io.IOException;
import java.util.Set;

@Component
public class PasswordRecoveryRateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/auth/forgot-password",
            "/auth/reset-password"
    );
    private static final String TOO_MANY_REQUESTS_MESSAGE =
            "Limite excedido: no máximo 5 solicitações a cada 10 minutos por IP. Tente novamente mais tarde.";

    private final RateLimitService rateLimitService;

    public PasswordRecoveryRateLimitFilter(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equalsIgnoreCase(request.getMethod())
                || !RATE_LIMITED_PATHS.contains(getPathWithinApplication(request));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String clientIp = rateLimitService.resolveClientIp(request);
        if (!rateLimitService.tryAcquire(clientIp)) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                    "{\"message\":\"" + TOO_MANY_REQUESTS_MESSAGE + "\"}"
            );
            return;
        }
        filterChain.doFilter(request, response);
    }

    private String getPathWithinApplication(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return requestUri.substring(contextPath.length());
    }
}
