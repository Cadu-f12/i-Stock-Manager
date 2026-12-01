package com.istock.system.dtos.request;

import com.istock.system.dtos.response.PastilleDTO;
import com.istock.system.dtos.response.PastilleListDTO;
import com.istock.system.entities.Pastille;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SupplierRequestDTO (
        @Positive Long id,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 120) String contact,
        Boolean isActive,
        List<PastilleListDTO> pastilles
) {
    @AssertTrue(message = "Pastille IDs must be positive")
    public boolean isPastilleIdsValid() {
        return pastilles == null || pastilles.stream().allMatch(p -> p != null && p.id() != null && p.id() > 0);
    }
}
