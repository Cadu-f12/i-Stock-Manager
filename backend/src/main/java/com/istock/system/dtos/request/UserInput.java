package com.istock.system.dtos.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserInput(
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String name,
        @NotBlank(message = "must not be blank")
        @Size(max = 60, message = "size must be between {min} and {max}") String email,
        @NotNull(message = "must not be null") Boolean active,
        @NotBlank(message = "must not be blank")
        @Pattern(regexp = "Admin|Operator", message = "must match \"{regexp}\"") String role,
        String password
) {}
