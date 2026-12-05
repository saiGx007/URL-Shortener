package com.sai.ganesh.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Tag(name = "Protected", description = "JWT-protected resources")
public class ProtectedController {

    @GetMapping("/api/protected")
    @Operation(summary = "Access the protected route",
            description = "Returns the authenticated user's username.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Protected resource accessed"),
            @ApiResponse(responseCode = "401", description = "Authentication is missing or invalid")
    })
    public Map<String, String> protectedRoute(Authentication authentication) {
        return Map.of(
                "message", "Protected route accessed",
                "username", authentication.getName());
    }
}
