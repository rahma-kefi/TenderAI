package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record JalonCreationRequest(
        @NotBlank String libelle,
        @NotNull LocalDate datePrevue
) {}
