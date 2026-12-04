package com.mahadev.srms.auth.dto;

import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;

public record CurrentUserResponse(Long id, String username, String fullName, UserRole role) {

    public static CurrentUserResponse of(AppUser user) {
        return new CurrentUserResponse(user.getId(), user.getUsername(), user.getFullName(), user.getRole());
    }
}
