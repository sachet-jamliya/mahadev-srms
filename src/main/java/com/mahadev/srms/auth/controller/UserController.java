package com.mahadev.srms.auth.controller;

import com.mahadev.srms.auth.dto.ResetPasswordRequest;
import com.mahadev.srms.auth.dto.UserCreateRequest;
import com.mahadev.srms.auth.dto.UserResponse;
import com.mahadev.srms.auth.dto.UserUpdateRequest;
import com.mahadev.srms.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Logins and their roles. Owner only (see SecurityConfig). */
@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> list() {
        log.debug("GET users");
        return userService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserCreateRequest request) {
        log.debug("POST user with role {}", request.role());
        return userService.create(request);
    }

    @PutMapping("/{userId}")
    public UserResponse update(@PathVariable Long userId, @Valid @RequestBody UserUpdateRequest request,
                               Authentication authentication) {
        log.debug("PUT user {}", userId);
        return userService.update(userId, request, authentication.getName());
    }

    @PostMapping("/{userId}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long userId, @Valid @RequestBody ResetPasswordRequest request,
                              Authentication authentication) {
        log.debug("POST reset password of user {}", userId);
        userService.resetPassword(userId, request.newPassword(), authentication.getName());
    }
}
