package me.twintailedfoxxx.linkshortener.identity;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtService {
    @Value("${jwt.secret:xdrMaUv9H9XZxvQ860zZpTiBvMBAic6y5utkEMNm00PpKLw2LN0dfd1F2uQTmkv6}")
    private String jwtSecret;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpiration;

    private SecretKey secretKey;

    @PostConstruct
    public void postInit() {
        if(jwtSecret.getBytes().length < 64) {
            throw new IllegalArgumentException("JWT secret must be at least 64 bytes long");
        }

        secretKey = Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    public String generateToken(UUID userId, String username) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                .setSubject(username)
                .claim("uid", userId != null ? userId.toString() : null)
                .claim("type", TokenType.ACCESS.name())
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }

    public String generateRefreshToken(String username) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + jwtExpiration * 7);

        return Jwts.builder()
                .setSubject(username)
                .claim("type", TokenType.REFRESH.name())
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        try {
            Claims claims = parseToken(token);
            return claims.getSubject();
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }

        return null;
    }

    public boolean isValid(String token, TokenType expectedType) {
        try {
            Claims claims = parseToken(token);
            return claims.getExpiration().after(new Date()) && expectedType.name().equals(claims.get("type", String.class));
        } catch (Exception ex) {
            log.error(ex.getMessage(), ex);
        }

        return false;
    }

    private Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}