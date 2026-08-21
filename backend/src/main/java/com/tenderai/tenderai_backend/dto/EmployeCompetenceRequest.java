package com.tenderai.tenderai_backend.dto;

public record EmployeCompetenceRequest(
        Long idEmploye,
        Long idCompetence,
        Integer niveauMaitrise
) {}
