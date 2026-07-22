package com.tenderai.tenderai_backend.dto;

import com.tenderai.tenderai_backend.entities.Niveau;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import com.tenderai.tenderai_backend.enums.OrigineDonnee;
import com.tenderai.tenderai_backend.enums.StatutValidation;

import java.sql.Date;

public record ExigenceResponse(
        Long idExigence,
        TypeExigenceResponse type,
        String libelle,
        String description,
        NiveauResponse niveau,
        OrigineDonnee origine,
        Integer pageSource,
        StatutValidation statutValidation,
        String traitePar,
        Date dateCreation,
        Long idAppelOffres,
        Long idLot
) {}
