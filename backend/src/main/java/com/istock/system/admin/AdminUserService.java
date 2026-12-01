package com.istock.system.admin;

import com.istock.system.entities.User;
import com.istock.system.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AdminUserService {
    public record UserView(Long id, String name, String email, boolean active, String role) {
        public static UserView of(User user) {
            String role = "ADMIN".equalsIgnoreCase(user.getRole()) ? "Admin" : "Operator";
            return new UserView(user.getId(), user.getName(), user.getEmail(),
                    Boolean.TRUE.equals(user.getActive()), role);
        }
    }

    public record UserInput(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 60) String email,
            @NotNull Boolean active,
            @NotBlank @Pattern(regexp = "Admin|Operator") String role,
            String password
    ) {}

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TransactionTemplate transactions;

    public AdminUserService(UserRepository users, PasswordEncoder encoder, TransactionTemplate transactions) {
        this.users = users;
        this.encoder = encoder;
        this.transactions = transactions;
    }

    public List<UserView> list() {
        return users.findAll().stream().map(UserView::of).toList();
    }

    public User find(long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    public synchronized UserView save(Long id, UserInput input, long actorId) {
        return transactions.execute(status -> {
            if (id != null && id == actorId
                    && (!Boolean.TRUE.equals(input.active()) || !"Admin".equals(input.role()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Você não pode desativar sua própria conta ou remover seu papel de Admin.");
            }
            return write(id, input);
        });
    }

    private UserView write(Long id, UserInput input) {
        String name = input.name() == null ? "" : input.name().trim();
        String email = input.email() == null ? "" : input.email().trim().toLowerCase(Locale.ROOT);
        boolean validRole = "Admin".equals(input.role()) || "Operator".equals(input.role());
        if (name.isEmpty() || name.length() > 120 || email.length() > 60
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || input.active() == null || !validRole) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe nome, e-mail, status e papel válidos.");
        }

        users.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
            }
        });

        User user = id == null ? new User() : find(id);
        String password = input.password();
        if (id == null || (password != null && !password.isEmpty())) {
            if (password == null || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "A senha deve ter ao menos 8 caracteres e no máximo 72 bytes.");
            }
            user.setPassword(encoder.encode(password));
        }

        user.setName(name);
        user.setEmail(email);
        user.setActive(input.active());
        user.setRole("Admin".equals(input.role()) ? "ADMIN" : "OPERATOR");
        return UserView.of(users.saveAndFlush(user));
    }

    public synchronized void delete(long id, long actorId) {
        if (id == actorId) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Você não pode excluir sua própria conta.");
        }
        transactions.executeWithoutResult(status -> users.delete(find(id)));
    }
}
