package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.entities.TypeExigence;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Utilise quand un utilisateur ecrit une exigence a la main (pas d'IA impliquee).
// Pas de champ statutValidation ici : il est fixe automatiquement a VAL par le service.
public record ExigenceCreationRequest(
        @NotNull Long idTypeExigence,
        @NotBlank String libelle,
        String description,
        @NotNull Long idNiveau,
        Long idLot
) {}
