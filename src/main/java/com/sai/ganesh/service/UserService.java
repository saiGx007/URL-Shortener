package com.sai.ganesh.service;

import com.sai.ganesh.controller.SignInRequest;
import com.sai.ganesh.model.AppUser;
import com.sai.ganesh.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public AppUser createUser(SignInRequest request) {
        if (repository.existsByUsername(request.username())) {
            throw new UsernameAlreadyExistsException();
        }

        return repository.save(new AppUser(
                request.username(),
                passwordEncoder.encode(request.password())));
    }

    public Optional<AppUser> findByUsername(String username) {
        return repository.findByUsername(username);
    }

    public LoginResult authenticate(String username, String password) {
        Optional<AppUser> user = repository.findByUsername(username);
        if (user.isEmpty()) {
            return LoginResult.USER_NOT_FOUND;
        }

        return passwordEncoder.matches(password, user.get().getPasswordHash())
                ? LoginResult.SUCCESS
                : LoginResult.INVALID_PASSWORD;
    }
}
