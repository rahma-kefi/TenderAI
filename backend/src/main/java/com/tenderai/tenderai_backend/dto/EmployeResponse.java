package com.tenderai.tenderai_backend.dto;

public record EmployeResponse(
        Long idEmploye,
        String nom,
        String prenom,
        Long idPoste,
        Integer anneesExperience
) {
}
