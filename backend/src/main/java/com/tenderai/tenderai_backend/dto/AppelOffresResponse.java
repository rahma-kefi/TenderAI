package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.enums.StatutTraitement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// contenuDocument  exclu : trop volumineux pour une reponse JSON.
// Voir GET /api/appels-offres/{id}/document pour le telechargement direct des octets.
public record AppelOffresResponse(
        Long idAppelOffres,
        String reference,
        String titre,
        String organismeClient,
        LocalDate dateLimiteReponse,
        LocalDateTime dateTeleversement,
        BigDecimal budgetEstime,
        StatutTraitement statut,
        String nomFichierOriginal,
        String contentType,
        String creePar,
        String traitePar
) {}
