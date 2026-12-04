package com.sai.ganesh.controller;

import com.sai.ganesh.model.AppUser;
import com.sai.ganesh.service.LoginResult;
import com.sai.ganesh.service.UserService;
import com.sai.ganesh.service.UsernameAlreadyExistsException;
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
public class SignInController {

    private final UserService userService;

    public SignInController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/signin")
    public ResponseEntity<SignInResponse> signIn(@Valid @RequestBody SignInRequest request) {
        AppUser user = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SignInResponse(user.getId(), user.getUsername()));
    }

    @GetMapping("/users/{username}")
    public ResponseEntity<SignInResponse> getUser(@PathVariable String username) {
        return userService.findByUsername(username)
                .map(user -> ResponseEntity.ok(new SignInResponse(user.getId(), user.getUsername())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody SignInRequest request) {
        LoginResult result = userService.authenticate(request.username(), request.password());
        return switch (result) {
            case SUCCESS -> ResponseEntity.ok(new LoginResponse("Login successful"));
            case USER_NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new LoginResponse("Please sign in first"));
            case INVALID_PASSWORD -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new LoginResponse("Invalid username or password"));
        };
    }

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Void> handleUsernameAlreadyExists() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
}
