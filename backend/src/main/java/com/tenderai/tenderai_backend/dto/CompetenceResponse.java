package com.tenderai.tenderai_backend.dto;

public record CompetenceResponse(
        Long idCompetence,
        String nom,
        CategorieCompetenceResponse categorie
) {}

