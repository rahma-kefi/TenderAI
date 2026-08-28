package com.tenderai.tenderai_backend.dto;

import java.util.List;

public record ProjetEntrepriseResponse(
        Long idProjetEntreprise,
        String titre,
        String description,
        Long idDomaine,
        String nomDomaine,
        List<EmployeSimpleDto> equipe
) {
    /** Représentation allégée d'un membre d'équipe (évite la récursion). */
    public record EmployeSimpleDto(Long idEmploye, String nom, String prenom) {}
}
