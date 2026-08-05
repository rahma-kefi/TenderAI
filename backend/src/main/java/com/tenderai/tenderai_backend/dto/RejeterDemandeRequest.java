package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record RejeterDemandeRequest(
        @NotBlank String raisonRejet
) {}
