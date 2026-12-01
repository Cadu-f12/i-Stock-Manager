package com.istock.system.dtos.response;

import com.istock.system.entities.User;

public record UserView(Long id, String name, String email, boolean active, String role) {
    public static UserView of(User user) {
        String role = "ADMIN".equalsIgnoreCase(user.getRole()) ? "Admin" : "Operator";
        return new UserView(user.getId(), user.getName(), user.getEmail(),
                Boolean.TRUE.equals(user.getActive()), role);
    }
}
