package com.istock.system.dtos.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PastilleCategoryRequest(
        @Schema(description = "Category name; unique after normalization", example = "Milling")
        @NotBlank(message = "Category name must not be blank.")
        @Size(max = 60, message = "Category name must not exceed 60 characters.")
        String name
) {}
