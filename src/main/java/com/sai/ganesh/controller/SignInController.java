package com.sai.ganesh.controller;

import com.sai.ganesh.model.AppUser;
import com.sai.ganesh.security.JwtService;
import com.sai.ganesh.service.LoginResult;
import com.sai.ganesh.service.UserService;
import com.sai.ganesh.service.UsernameAlreadyExistsException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Authentication", description = "Account registration and authentication")
public class SignInController {

    private final UserService userService;
    private final JwtService jwtService;

    public SignInController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/signin")
    @Operation(summary = "Register a user")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "409", description = "Username already exists")
    })
    public ResponseEntity<SignInResponse> signIn(@Valid @RequestBody SignInRequest request) {
        AppUser user = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SignInResponse(user.getId(), user.getUsername()));
    }

    @GetMapping("/users/{username}")
    @Operation(summary = "Get a user by username",
            description = "Returns the public user profile without password data.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found"),
            @ApiResponse(responseCode = "404", description = "User does not exist")
    })
    public ResponseEntity<SignInResponse> getUser(@PathVariable String username) {
        return userService.findByUsername(username)
                .map(user -> ResponseEntity.ok(new SignInResponse(user.getId(), user.getUsername())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/login")
    @Operation(summary = "Log in",
            description = "Authenticates the credentials and returns a JWT bearer token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication successful"),
            @ApiResponse(responseCode = "400", description = "Request validation failed"),
            @ApiResponse(responseCode = "401", description = "Password is incorrect"),
            @ApiResponse(responseCode = "404", description = "User does not exist")
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody SignInRequest request) {
        LoginResult result = userService.authenticate(request.username(), request.password());
        return switch (result) {
            case SUCCESS -> ResponseEntity.ok(new LoginResponse(
                    "Login successful",
                    jwtService.generateToken(request.username())));
            case USER_NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new LoginResponse("Please sign in first", null));
            case INVALID_PASSWORD -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse("Invalid username or password", null));
        };
    }

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Void> handleUsernameAlreadyExists() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
