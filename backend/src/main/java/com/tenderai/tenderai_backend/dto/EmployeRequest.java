package com.tenderai.tenderai_backend.dto;

public record EmployeRequest(
        String nom,
        String prenom,
        Long idPoste,
        Integer anneesExperience
) {
}
