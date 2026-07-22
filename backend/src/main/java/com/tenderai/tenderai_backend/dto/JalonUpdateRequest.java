package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record JalonUpdateRequest(
        @NotBlank String libelle,
        @NotNull LocalDate datePrevue
) {}
