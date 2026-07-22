package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.entities.Niveau;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Correspond a modifier() : uniquement le contenu editorial, jamais le statut de validation.
public record ExigenceUpdateRequest(
        @NotBlank String libelle,
        String description,
        @NotNull Long idNiveau
        ) {}
