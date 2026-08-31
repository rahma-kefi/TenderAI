package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;

import java.time.LocalDate;

public record JalonResponse(
        Long idJalon,
        String libelle,
        String datePrevue,
        Integer pageSource,
        OrigineDonnee origine,
        StatutValidation statutValidation,
        Long idAppelOffres
) {}
