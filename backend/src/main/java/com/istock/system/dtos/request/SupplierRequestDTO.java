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
        @Positive(message = "must be greater than 0") Long id,
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String name,
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "size must be between {min} and {max}") String contact,
        Boolean isActive,
        List<PastilleListDTO> pastilles
) {
    @AssertTrue(message = "Pastille IDs must be positive")
    public boolean isPastilleIdsValid() {
        return pastilles == null || pastilles.stream().allMatch(p -> p != null && p.id() != null && p.id() > 0);
    }
}
