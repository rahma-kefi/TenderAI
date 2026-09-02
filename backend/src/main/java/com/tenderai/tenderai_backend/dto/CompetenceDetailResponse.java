package com.tenderai.tenderai_backend.dto;

import java.util.List;

// Contient la compétence ET la liste des employés qui la maîtrisent
// évite au frontend de faire des jointures en mémoire.
public record CompetenceDetailResponse(
        Long idCompetence,
        String nom,
        CategorieCompetenceResponse categorie,
        List<EmployeMaitriseDto> employes
) {}
