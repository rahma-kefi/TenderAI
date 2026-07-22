package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;

public record LotCreationRequest(
        @NotBlank String numero,
        @NotBlank String intitule
) {}
