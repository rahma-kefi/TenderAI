package com.tenderai.tenderai_backend.dto;

public record EmployeCompetenceResponse(
        Long idEmploye,
        Long idCompetence,
        Integer niveauMaitrise
) {}
