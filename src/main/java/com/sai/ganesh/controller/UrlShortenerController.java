package com.sai.ganesh.controller;

import com.sai.ganesh.model.ShortLink;
import com.sai.ganesh.repository.ShortLinkRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Links", description = "Create and use shortened links")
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
    @Operation(summary = "Create a short link", description = "Creates a short link for the supplied HTTPS URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Short link created"),
            @ApiResponse(responseCode = "400", description = "Request body is invalid")
    })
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
    @Operation(summary = "Redirect to the original URL",
            description = "Increments the link's click count and redirects to its original URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "302", description = "Redirect to the original URL"),
            @ApiResponse(responseCode = "404", description = "Short code does not exist or is deleted")
    })
    public ResponseEntity<Void> redirectToOriginal(
            @Parameter(description = "The short code to resolve", example = "aB12xY")
            @PathVariable String shortCode) {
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