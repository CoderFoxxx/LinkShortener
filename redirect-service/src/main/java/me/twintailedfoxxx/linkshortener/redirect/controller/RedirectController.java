package me.twintailedfoxxx.linkshortener.redirect.controller;

import jakarta.servlet.http.HttpServletRequest;
import me.twintailedfoxxx.linkshortener.redirect.ClickEventProducer;
import me.twintailedfoxxx.linkshortener.redirect.event.ClickEvent;
import me.twintailedfoxxx.linkshortener.redirect.service.RedirectService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

@RestController
public class RedirectController {
    private final RedirectService redirectService;
    private final ClickEventProducer clickEventProducer;

    public RedirectController(RedirectService redirectService, ClickEventProducer clickEventProducer) {
        this.redirectService = redirectService;
        this.clickEventProducer = clickEventProducer;
    }

    @GetMapping("/{code:[A-Za-z0-9]+}")
    public ResponseEntity<Void> redirect(@PathVariable("code") String code, HttpServletRequest request) {
        Optional<String> resolved = redirectService.resolve(code);
        if (resolved.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        ClickEvent event = new ClickEvent(
                code,
                Instant.now(),
                request.getHeader(HttpHeaders.REFERER),
                request.getHeader(HttpHeaders.USER_AGENT),
                hashIp(extractClientIp(request))
        );
        clickEventProducer.publish(event);

        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(resolved.get()))
                .build();
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String hashIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(ip.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            return "";
        }
    }
}
