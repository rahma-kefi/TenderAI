package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;

import java.time.LocalDate;

public record JalonResponse(
        Long idJalon,
        String libelle,
        LocalDate datePrevue,
        Integer pageSource,
        OrigineDonnee origine,
        StatutValidation statutValidation,
        String traitePar,
        Long idAppelOffres
) {}
