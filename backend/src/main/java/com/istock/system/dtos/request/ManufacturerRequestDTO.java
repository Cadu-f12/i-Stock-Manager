package com.istock.system.dtos.request;

import com.istock.system.entities.Pastille;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ManufacturerRequestDTO(
        @Positive Long id,
        List<Pastille> pastilles,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 120) String contact,
        Boolean isActive
) {
    @AssertTrue(message = "Pastille IDs must be positive")
    public boolean isPastilleIdsValid() {
        return pastilles == null || pastilles.stream().allMatch(p -> p != null && p.getId() != null && p.getId() > 0);
    }
}
