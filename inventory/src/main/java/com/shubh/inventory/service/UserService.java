package com.shubh.inventory.service;

import com.shubh.inventory.dto.CreateUserRequest;
import com.shubh.inventory.dto.UserResponse;
import com.shubh.inventory.exception.DuplicateUsernameException;
import com.shubh.inventory.exception.InvalidUserException;
import com.shubh.inventory.model.User;
import com.shubh.inventory.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class UserService {

    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        // BCrypt reads at most 72 bytes; accented letters use more than one byte each
        if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new InvalidUserException("Password is too long");
        }

        String username = request.username().toLowerCase(Locale.ROOT);   // "Admin" and "admin" are the same user
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateUsernameException(username);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));    // store the HASH
        user.setRole(request.role());
        return UserResponse.from(userRepository.save(user));
    }
}