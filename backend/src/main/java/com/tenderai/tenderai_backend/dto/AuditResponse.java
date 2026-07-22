package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AuditResponse(
        @NotBlank String nom_entite,
        @NotBlank String action,
        @NotBlank String champ_modifie,
        @NotBlank String ancienne_valeur,
        @NotBlank String nouvelle_valeur,
        @NotBlank String utilisateur,
        @NotNull LocalDate date_action

) {
}
