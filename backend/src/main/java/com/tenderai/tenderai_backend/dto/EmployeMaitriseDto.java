package com.tenderai.tenderai_backend.dto;

// Représentation allégée d'un employé qui maîtrise une compétence, avec son niveau. */
public record EmployeMaitriseDto(
        Long idEmploye,
        String nom,
        String prenom,
        Integer niveauMaitrise
) {}
