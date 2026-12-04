package com.sai.ganesh.controller;

import com.sai.ganesh.model.ShortLink;
import com.sai.ganesh.repository.ShortLinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class UrlShortenerController {

    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ShortLinkRepository repository;
    private final String shortUrlBase;

    public UrlShortenerController(
            ShortLinkRepository repository,
            @Value("${app.short-url.base-url}") String shortUrlBase) {
        this.repository = repository;
        this.shortUrlBase = shortUrlBase;
    }

    @PostMapping("/api/links")
    public ResponseEntity<Map<String, Object>> createLink(@RequestBody Map<String, String> request) {
        String originalUrl = request.get("longUrl");
        String shortCode = generateUniqueCode();

        ShortLink saved = repository.save(new ShortLink(originalUrl, shortCode));
        String shortUrl = UriComponentsBuilder.fromUriString(shortUrlBase)
                .pathSegment(saved.getShortCode())
                .build()
                .toUriString();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        response.put("originalUrl", saved.getOriginalUrl());
        response.put("shortCode", saved.getShortCode());
        response.put("shortUrl", shortUrl);
        response.put("clickCount", saved.getClickCount());
        response.put("deletedAt", saved.getDeletedAt());
        response.put("updatedAt", saved.getUpdatedAt().toString());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping({"/api/links/{shortCode}", "/{shortCode}"})
    public ResponseEntity<Void> redirectToOriginal(@PathVariable String shortCode) {
    return repository.findByShortCode(shortCode)
            .filter(link -> link.getDeletedAt() == null)
            .map(link -> {
                link.setClickCount(link.getClickCount() + 1);
                repository.save(link);
                return ResponseEntity.status(HttpStatus.FOUND)
                        .location(URI.create(link.getOriginalUrl()))
                        .<Void>build();
            })
            .orElseGet(() -> ResponseEntity.notFound().build());
}

    private String generateUniqueCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(BASE62.charAt(RANDOM.nextInt(BASE62.length())));
            }
            code = sb.toString();
        } while (repository.existsByShortCode(code));
        return code;
    }
}