package com.tenderai.tenderai_backend.dto;

/**
 * DTO agrégé pour l'onglet Projets Employés du Profil Entreprise.
 * Contient le nom de l'employé et le nom du domaine directement
 * — évite au frontend de charger les tables employes et domaines séparément.
 */
public record ProjetDetailResponse(
        Long idprojet,
        Long idEmploye,
        String nomEmploye,
        String prenomEmploye,
        String titre,
        Long idDomaine,
        String nomDomaine,
        String description
) {}
