package com.istock.system.service;

import com.istock.system.dtos.request.UserInput;
import com.istock.system.dtos.response.UserView;
import com.istock.system.entities.User;
import com.istock.system.exception.UserNotFoundWithEmail;
import com.istock.system.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class UserService {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public List<UserView> list() {
        return users.findAll().stream().map(UserView::of).toList();
    }

    public User find(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
    }

    public User findByEmail(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundWithEmail(email));
    }

    @Transactional
    public UserView save(Long id, UserInput input, long actorId) {
        if (id != null && id == actorId
                && (!Boolean.TRUE.equals(input.active()) || !"Admin".equals(input.role()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You cannot deactivate your own account or remove your own Admin role.");
        }
        return write(id, input);
    }

    private UserView write(Long id, UserInput input) {
        String name = input.name() == null ? "" : input.name().trim();
        String email = input.email() == null ? "" : input.email().trim().toLowerCase(Locale.ROOT);
        boolean validRole = "Admin".equals(input.role()) || "Operator".equals(input.role());
        if (name.isEmpty() || name.length() > 120 || email.length() > 60
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || input.active() == null || !validRole) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a valid name, email address, status, and role.");
        }

        users.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This email address is already in use.");
            }
        });

        User user = id == null ? new User() : find(id);
        String password = input.password();
        if (id == null || (password != null && !password.isEmpty())) {
            if (password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The password must be at least 8 characters and no more than 72 bytes.");
            }
            user.setPassword(encoder.encode(password));
        }

        user.setName(name);
        user.setEmail(email);
        user.setActive(input.active());
        user.setRole("Admin".equals(input.role()) ? "ADMIN" : "OPERATOR");
        return UserView.of(users.saveAndFlush(user));
    }

    @Transactional
    public void delete(long id, long actorId) {
        if (id == actorId) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own account.");
        }
        users.delete(find(id));
    }
}
