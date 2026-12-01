package com.istock.system.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.istock.system.dtos.response.MovementDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UserRequestDTO(
        @NotBlank @Pattern(regexp = "Admin|Operator") String role,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 60) String email,
        @JsonProperty("password")
        String password,
        @JsonProperty("isActive")
        @NotNull Boolean isActive
) {}
