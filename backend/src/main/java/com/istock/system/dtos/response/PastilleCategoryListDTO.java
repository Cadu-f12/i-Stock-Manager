package com.istock.system.dtos.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record PastilleCategoryListDTO(
        @Schema(description = "Category ID", example = "1") Long id,
        @Schema(description = "Category name", example = "Milling") String name,
        @Schema(description = "Number of linked pastilles", example = "0") long pastilleCount
) {}
