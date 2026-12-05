package rhflow.backend.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class RateLimitService {

    private static final int MAX_REQUESTS = 5;
    private static final long WINDOW_MILLIS = 10 * 60 * 1000L;

    private final ConcurrentHashMap<String, Window> requestsByIp = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanup = new AtomicLong();

    public String resolveClientIp(HttpServletRequest request) {
        String cloudflareIp = request.getHeader("CF-Connecting-IP");
        if (cloudflareIp != null && !cloudflareIp.isBlank()) {
            return cloudflareIp.trim();
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            String firstIp = forwardedFor.split(",", 2)[0].trim();
            if (!firstIp.isBlank()) {
                return firstIp;
            }
        }

        String remoteAddress = request.getRemoteAddr();
        return remoteAddress == null || remoteAddress.isBlank()
                ? "unknown"
                : remoteAddress.trim();
    }

    public boolean tryAcquire(String ip) {
        long now = System.currentTimeMillis();
        String key = ip == null || ip.isBlank() ? "unknown" : ip.trim();
        AtomicBoolean allowed = new AtomicBoolean(true);

        requestsByIp.compute(key, (ignored, window) -> {
            if (window == null || now - window.startedAt() >= WINDOW_MILLIS) {
                return new Window(now, 1);
            }
            if (window.count() >= MAX_REQUESTS) {
                allowed.set(false);
                return window;
            }
            return new Window(window.startedAt(), window.count() + 1);
        });

        cleanupExpiredWindows(now);
        return allowed.get();
    }

    private void cleanupExpiredWindows(long now) {
        long previousCleanup = lastCleanup.get();
        if (now - previousCleanup >= WINDOW_MILLIS
                && lastCleanup.compareAndSet(previousCleanup, now)) {
            requestsByIp.entrySet().removeIf(
                    entry -> now - entry.getValue().startedAt() >= WINDOW_MILLIS
            );
        }
    }

    private record Window(long startedAt, int count) {}
}
