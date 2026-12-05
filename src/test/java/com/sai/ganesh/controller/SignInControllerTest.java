package com.sai.ganesh.controller;

import com.sai.ganesh.model.AppUser;
import com.sai.ganesh.repository.AppUserRepository;
import com.sai.ganesh.security.JwtService;
import com.sai.ganesh.service.LoginResult;
import com.sai.ganesh.service.UserService;
import com.sai.ganesh.service.UsernameAlreadyExistsException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SignInControllerTest {

    private static final String TEST_JWT_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void createsUserAndStoresOnlyEncodedPassword() {
        AppUserRepository repository = mock(AppUserRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        when(repository.existsByUsername("test_user")).thenReturn(false);
        when(repository.save(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        UserService userService = new UserService(repository, passwordEncoder);
        SignInController controller = new SignInController(userService, jwtService());

        var response = controller.signIn(new SignInRequest("test_user", "SecurePass123"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("test_user", response.getBody().username());
        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        AppUser savedUser = captor.getValue();
        assertTrue(passwordEncoder.matches("SecurePass123", savedUser.getPasswordHash()));
        assertFalse(savedUser.getPasswordHash().equals("SecurePass123"));
    }

    @Test
    void rejectsInvalidUsernameAndPassword() {
        SignInRequest request = new SignInRequest("x!", "short");

        assertFalse(validator.validate(request).isEmpty());
        assertTrue(validator.validate(new SignInRequest("valid_user", "SecurePass123")).isEmpty());
        assertFalse(validator.validate(new SignInRequest("valid_user", "😀".repeat(20))).isEmpty());
    }

    @Test
    void rejectsDuplicateUsername() {
        AppUserRepository repository = mock(AppUserRepository.class);
        when(repository.existsByUsername("existing_user")).thenReturn(true);
        UserService userService = new UserService(repository, new BCryptPasswordEncoder());

        assertThrows(UsernameAlreadyExistsException.class,
                () -> userService.createUser(new SignInRequest("existing_user", "SecurePass123")));
    }

    @Test
    void getsUserByUsernameWithoutReturningPasswordHash() {
        AppUserRepository repository = mock(AppUserRepository.class);
        when(repository.findByUsername("test_user"))
                .thenReturn(Optional.of(new AppUser("test_user", "encoded-secret")));
        SignInController controller = new SignInController(
                new UserService(repository, new BCryptPasswordEncoder()), jwtService());

        var response = controller.getUser("test_user");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("test_user", response.getBody().username());
    }

    @Test
    void returnsNotFoundForUnknownUsername() {
        AppUserRepository repository = mock(AppUserRepository.class);
        when(repository.findByUsername("missing_user")).thenReturn(Optional.empty());
        SignInController controller = new SignInController(
                new UserService(repository, new BCryptPasswordEncoder()), jwtService());

        assertEquals(HttpStatus.NOT_FOUND, controller.getUser("missing_user").getStatusCode());
    }

    @Test
    void logsInExistingUserWithCorrectPassword() {
        AppUserRepository repository = mock(AppUserRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        when(repository.findByUsername("test_user"))
                .thenReturn(Optional.of(new AppUser("test_user", passwordEncoder.encode("SecurePass123"))));
        JwtService jwtService = jwtService();
        SignInController controller = new SignInController(
                new UserService(repository, passwordEncoder), jwtService);

        var response = controller.login(new SignInRequest("test_user", "SecurePass123"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Login successful", response.getBody().message());
        assertEquals("test_user", jwtService.parseToken(response.getBody().token()).getSubject());
    }

    @Test
    void asksUnknownUserToSignInFirst() {
        AppUserRepository repository = mock(AppUserRepository.class);
        when(repository.findByUsername("missing_user")).thenReturn(Optional.empty());
        SignInController controller = new SignInController(
                new UserService(repository, new BCryptPasswordEncoder()), jwtService());

        var response = controller.login(new SignInRequest("missing_user", "SecurePass123"));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Please sign in first", response.getBody().message());
    }

    @Test
    void rejectsIncorrectPasswordForExistingUser() {
        AppUserRepository repository = mock(AppUserRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        when(repository.findByUsername("test_user"))
                .thenReturn(Optional.of(new AppUser("test_user", passwordEncoder.encode("SecurePass123"))));
        SignInController controller = new SignInController(
                new UserService(repository, passwordEncoder), jwtService());

        var response = controller.login(new SignInRequest("test_user", "WrongPass123"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid username or password", response.getBody().message());
    }

    private JwtService jwtService() {
        return new JwtService(TEST_JWT_SECRET);
    }
}
