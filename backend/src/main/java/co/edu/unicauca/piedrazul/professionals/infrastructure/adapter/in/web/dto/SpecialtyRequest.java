package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record SpecialtyRequest(
        @NotBlank
        String name
) {
}
