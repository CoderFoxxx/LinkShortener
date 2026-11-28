package me.twintailedfoxxx.linkshortener.links.controller;

import me.twintailedfoxxx.linkshortener.links.entity.Link;
import me.twintailedfoxxx.linkshortener.links.service.LinkShorteningService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@RestController
public class LinkShorteningController {
    private final LinkShorteningService linkShorteningService;

    public LinkShorteningController(LinkShorteningService linkShorteningService) {
        this.linkShorteningService = linkShorteningService;
    }

    @PostMapping("/shorten")
    public ResponseEntity<String> shorten(@RequestParam("longUrl") String longUrl) {
        if (longUrl == null || longUrl.isBlank()) {
            return ResponseEntity.badRequest().body("URL cannot be empty.");
        }

        URI uri;
        try {
            uri = URI.create(longUrl.trim());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("URL syntax is invalid.");
        }

        String scheme = uri.getScheme();
        if (scheme == null) {
            return ResponseEntity.badRequest().body("URL must start with http:// or https://.");
        }
        if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
            return ResponseEntity.badRequest().body("Only http:// and https:// URLs are supported.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            return ResponseEntity.badRequest().body("URL is missing a domain name.");
        }

        Link link = linkShorteningService.shorten(longUrl.trim());
        return ResponseEntity.status(HttpStatus.CREATED).body(link.getCode());
    }

    @GetMapping("/api/links")
    public PagedLinksResponse listLinks(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {
        Page<Link> result = linkShorteningService.findAllLinks(page, size);
        List<LinkSummary> items = result.getContent().stream()
                .map(link -> new LinkSummary(link.getCode(), link.getLongUrl(), link.getCreatedAt()))
                .toList();
        return new PagedLinksResponse(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @GetMapping("/internal/links/{code}")
    public ResponseEntity<String> getLink(@PathVariable("code") String code) {
        return linkShorteningService.findLongUrlByCode(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record LinkSummary(String code, String longUrl, Instant createdAt) {}
    public record PagedLinksResponse(List<LinkSummary> content, int page, int size, long totalElements, int totalPages) {}
}
