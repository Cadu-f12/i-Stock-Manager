package com.istock.system.security;

import com.istock.system.dtos.request.LoginRequest;
import com.istock.system.dtos.response.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@RequestMapping("/api")
@Tag(name = "Authentication", description = "Obtain a JWT access token")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final com.istock.system.service.UserService users;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService, com.istock.system.service.UserService users
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.users = users;
    }

    @org.springframework.web.bind.annotation.GetMapping("/auth/me")
    public com.istock.system.admin.AdminUserService.UserView me(Authentication auth) {
        return com.istock.system.admin.AdminUserService.UserView.of(users.findByEmail(auth.getName()));
    }

    @PostMapping("/public/auth/login")
    @SecurityRequirements
    @Operation(summary = "Log in", description = "Authenticate with email and password. Use the returned token as a Bearer token for protected endpoints.")
    @ApiResponse(responseCode = "200", description = "Authentication succeeded")
    @ApiResponse(responseCode = "401", description = "Invalid credentials")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.email(),
                                request.password()
                        )
                );

        String token = jwtService.generateToken(authentication);

        return ResponseEntity.ok(
                new LoginResponse(token, "Bearer")
        );
    }
}
