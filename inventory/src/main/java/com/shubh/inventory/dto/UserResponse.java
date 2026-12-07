package com.shubh.inventory.dto;

import com.shubh.inventory.model.Role;
import com.shubh.inventory.model.User;

public record UserResponse(Integer id, String username, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}