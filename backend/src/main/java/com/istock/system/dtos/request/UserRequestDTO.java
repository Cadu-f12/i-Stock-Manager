package com.istock.system.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.istock.system.dtos.response.MovementDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UserRequestDTO(
        @NotBlank(message = "must not be blank")
        @Pattern(regexp = "Admin|Operator", message = "must match \"{regexp}\"") String role,
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String name,
        @NotBlank(message = "must not be blank")
        @Size(max = 60, message = "size must be between {min} and {max}") String email,
        @JsonProperty("password")
        String password,
        @JsonProperty("isActive")
        @NotNull(message = "must not be null") Boolean isActive
) {}
