package com.tenderai.tenderai_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AppelOffresCreationRequest(
        @NotBlank String reference,
        @NotBlank String titre,
        @NotBlank String organismeClient,
        @NotNull LocalDate dateLimiteReponse,
        BigDecimal budgetEstime,
        String chefProjetSub  // rempli uniquement quand un commercial cree l'AO
) {}
