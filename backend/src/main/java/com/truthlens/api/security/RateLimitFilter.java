package com.truthlens.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.truthlens.api.dto.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Small per-process guard for public auth and prediction routes; ingress should also enforce shared limits. */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_NANOS = java.time.Duration.ofMinutes(1).toNanos();
    private static final int MAX_CLIENT_KEYS = 20_000;
    private final ConcurrentHashMap<String, Counter> counters = new ConcurrentHashMap<>();
    private final ObjectMapper mapper;

    public RateLimitFilter(ObjectMapper mapper) { this.mapper = mapper; }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        return !path.equals("/api/v1/auth/login") && !path.equals("/api/v1/auth/register")
            && !path.equals("/api/v1/auth/refresh") && !path.equals("/api/v1/predictions");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long now = System.nanoTime();
        String key = request.getRemoteAddr() + "|" + request.getRequestURI();
        if (!counters.containsKey(key) && counters.size() >= MAX_CLIENT_KEYS) {
            synchronized (counters) {
                if (!counters.containsKey(key) && counters.size() >= MAX_CLIENT_KEYS) {
                    counters.entrySet().removeIf(entry -> now - entry.getValue().startedAt >= WINDOW_NANOS);
                    if (!counters.containsKey(key) && counters.size() >= MAX_CLIENT_KEYS) {
                        writeLimited(response);
                        return;
                    }
                }
            }
        }
        Counter counter = counters.compute(key, (ignored, current) -> {
            if (current == null || now - current.startedAt >= WINDOW_NANOS) {
                return new Counter(now, new AtomicInteger(1));
            }
            current.requests.incrementAndGet();
            return current;
        });
        int limit = request.getRequestURI().equals("/api/v1/predictions") ? 20 : 10;
        if (counter.requests.get() > limit) {
            writeLimited(response);
            return;
        }
        chain.doFilter(request, response);
    }

    private void writeLimited(HttpServletResponse response) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", "60");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), ApiError.of("RATE_LIMITED", "Too many requests. Try again shortly."));
    }

    private record Counter(long startedAt, AtomicInteger requests) {}
}
