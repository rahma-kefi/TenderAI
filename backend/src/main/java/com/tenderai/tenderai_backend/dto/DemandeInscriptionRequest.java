package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DemandeInscriptionRequest(
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank String email,
        @NotBlank String username,
        @NotNull Role role
) {
}
