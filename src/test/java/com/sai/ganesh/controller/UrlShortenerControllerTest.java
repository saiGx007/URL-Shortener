package com.sai.ganesh.controller;

import com.sai.ganesh.model.ShortLink;
import com.sai.ganesh.repository.ShortLinkRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UrlShortenerControllerTest {

    @Test
    void generatedShortUrlUsesConfiguredLocalBaseUrl() {
        ShortLinkRepository repository = mock(ShortLinkRepository.class);
        when(repository.existsByShortCode(anyString())).thenReturn(false);
        when(repository.save(any(ShortLink.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UrlShortenerController controller = new UrlShortenerController(repository, "http://localhost:8081");

        String destination = "https://example.com/destination";
        var response = controller.createLink(Map.of("longUrl", destination));
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        String shortCode = (String) body.get("shortCode");

        assertEquals("http://localhost:8081/" + shortCode, body.get("shortUrl"));

        ShortLink link = new ShortLink(destination, shortCode);
        when(repository.findByShortCode(shortCode)).thenReturn(Optional.of(link));
        var redirect = controller.redirectToOriginal(shortCode);

        assertEquals(HttpStatus.FOUND, redirect.getStatusCode());
        assertEquals(URI.create(destination), redirect.getHeaders().getLocation());
    }
}
