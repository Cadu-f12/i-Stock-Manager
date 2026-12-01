package com.istock.system.controller;

import com.istock.system.admin.AdminUserService;
import com.istock.system.admin.AdminUserService.UserInput;
import com.istock.system.admin.AdminUserService.UserView;
import com.istock.system.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Users", description = "User account administration; requires the Admin role")
public class UserController {

    private final AdminUserService userAdministration;
    private final UserService userService;

    public UserController(AdminUserService userAdministration, UserService userService) {
        this.userAdministration = userAdministration;
        this.userService = userService;
    }

    @Operation(summary = "List users")
    @ApiResponse(responseCode = "200", description = "Users returned")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Admin role required")
    @GetMapping({"/users", "/user"})
    public List<UserView> listUsers() {
        return userAdministration.list();
    }

    @Operation(summary = "Get user by ID")
    @ApiResponse(responseCode = "200", description = "User returned")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Admin role required")
    @ApiResponse(responseCode = "404", description = "User not found")
    @GetMapping({"/users/{id}", "/user/{id}"})
    public UserView getUser(@PathVariable long id) {
        return UserView.of(userAdministration.find(id));
    }

    @Operation(summary = "Create user", description = "Provide name, email, active status, role (Admin or Operator) and password.")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Invalid user details")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Admin role required")
    @ApiResponse(responseCode = "409", description = "Email already in use")
    @PostMapping({"/users", "/user/createUser"})
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createUser(@Valid @RequestBody UserInput input, Authentication authentication) {
        return userAdministration.save(null, input, authenticatedUserId(authentication));
    }

    @Operation(summary = "Find user by email")
    @PostMapping("/user/fetchUser")
    public UserView findUserByEmail(@RequestBody UserInput input) {
        return UserView.of(userService.findByEmail(input.email()));
    }

    @Operation(summary = "Update user", description = "An omitted or empty password keeps the existing password. An administrator cannot deactivate or remove their own Admin role.")
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Invalid user details")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Admin role required")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "Email already in use or prohibited self-modification")
    @PutMapping({"/users/{id}", "/user/updateUser/{id}"})
    public UserView updateUser(@PathVariable long id, @Valid @RequestBody UserInput input,
                               Authentication authentication) {
        return userAdministration.save(id, input, authenticatedUserId(authentication));
    }

    @Operation(summary = "Delete user", description = "An administrator cannot delete their own account.")
    @ApiResponse(responseCode = "200", description = "User deleted")
    @ApiResponse(responseCode = "401", description = "Authentication required")
    @ApiResponse(responseCode = "403", description = "Admin role required")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "Self-deletion or user linked to other records")
    @DeleteMapping({"/users/{id}", "/user/deleteUser/{id}"})
    public void deleteUser(@PathVariable long id, Authentication authentication) {
        userAdministration.delete(id, authenticatedUserId(authentication));
    }

    private long authenticatedUserId(Authentication authentication) {
        return userService.findByEmail(authentication.getName()).getId();
    }
}
