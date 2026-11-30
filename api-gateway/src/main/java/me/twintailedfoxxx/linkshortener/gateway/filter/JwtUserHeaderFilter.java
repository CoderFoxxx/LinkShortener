package me.twintailedfoxxx.linkshortener.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class JwtUserHeaderFilter extends OncePerRequestFilter {
    private static final String USER_ID_HEADER = "X-User-Id";

    @Value("${jwt.secret:xdrMaUv9H9XZxvQ860zZpTiBvMBAic6y5utkEMNm00PpKLw2LN0dfd1F2uQTmkv6}")
    private String jwtSecret;

    private SecretKey secretKey;

    @PostConstruct
    void init() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 64) {
            throw new IllegalArgumentException("JWT secret must be at least 64 bytes long");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String userId = extractVerifiedUserId(request.getHeader(HttpHeaders.AUTHORIZATION));
        String path = request.getRequestURI();

        if (requiresAuth(path) && userId == null) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Authentication required\"}");
            return;
        }

        HttpServletRequest sanitized = new UserHeaderRequestWrapper(request, userId);
        filterChain.doFilter(sanitized, response);
    }

    private boolean requiresAuth(String path) {
        return path.equals("/api/links")
                || path.startsWith("/api/links/")
                || path.startsWith("/api/analytics/");
    }

    private String extractVerifiedUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            return null;
        }
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            if (claims.getExpiration() == null || !claims.getExpiration().after(new Date())) {
                return null;
            }
            if (!"ACCESS".equals(claims.get("type", String.class))) {
                return null;
            }
            String uid = claims.get("uid", String.class);
            if (uid == null || uid.isBlank()) {
                return null;
            }
            UUID.fromString(uid);
            return uid;
        } catch (Exception ex) {
            return null;
        }
    }

    private static class UserHeaderRequestWrapper extends HttpServletRequestWrapper {
        private final String userId;

        UserHeaderRequestWrapper(HttpServletRequest request, String userId) {
            super(request);
            this.userId = userId;
        }

        @Override
        public String getHeader(String name) {
            if (USER_ID_HEADER.equalsIgnoreCase(name)) {
                return userId;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (USER_ID_HEADER.equalsIgnoreCase(name)) {
                return userId != null
                        ? Collections.enumeration(List.of(userId))
                        : Collections.emptyEnumeration();
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>();
            Enumeration<String> upstream = super.getHeaderNames();
            while (upstream.hasMoreElements()) {
                String name = upstream.nextElement();
                if (!USER_ID_HEADER.equalsIgnoreCase(name)) {
                    names.add(name);
                }
            }
            if (userId != null) {
                names.add(USER_ID_HEADER);
            }
            return Collections.enumeration(names);
        }
    }
}
