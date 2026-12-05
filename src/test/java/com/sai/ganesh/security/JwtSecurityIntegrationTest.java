package com.sai.ganesh.security;

import com.sai.ganesh.model.AppUser;
import com.sai.ganesh.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JwtSecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createTestUser() {
        userRepository.deleteAll();
        userRepository.save(new AppUser("jwt_user", passwordEncoder.encode("SecurePass123")));
    }

    @Test
    void requiresAndAcceptsValidJwtForProtectedRoute() throws Exception {
        HttpResponse<String> unauthenticatedResponse = send(HttpRequest.newBuilder(uri("/api/protected"))
                .GET()
                .build());
        assertEquals(401, unauthenticatedResponse.statusCode());

        HttpResponse<String> loginResponse = send(HttpRequest.newBuilder(uri("/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"username\":\"jwt_user\",\"password\":\"SecurePass123\"}"))
                .build());
        assertEquals(200, loginResponse.statusCode());
        String token = loginResponse.body().split("\"token\":\"")[1].split("\"")[0];

        HttpResponse<String> protectedResponse = send(HttpRequest.newBuilder(uri("/api/protected"))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build());
        assertEquals(200, protectedResponse.statusCode());
        assertTrue(protectedResponse.body().contains("\"username\":\"jwt_user\""));

        HttpResponse<String> invalidTokenResponse = send(HttpRequest.newBuilder(uri("/api/protected"))
                .header("Authorization", "Bearer " + token + "invalid")
                .GET()
                .build());
        assertEquals(401, invalidTokenResponse.statusCode());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
