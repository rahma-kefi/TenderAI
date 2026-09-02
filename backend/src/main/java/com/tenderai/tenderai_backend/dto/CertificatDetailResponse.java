package com.tenderai.tenderai_backend.dto;

import java.time.LocalDate;

 // Contient le nom complet de l'employé directement — évite un appel séparé à /api/employe.

public record CertificatDetailResponse(
        Long idCertificat,
        Long idEmploye,
        String nomEmploye,
        String prenomEmploye,
        String nom,
        String organisme,
        String reference,
        String nomFichier,
        String documentType,
        LocalDate dateExpiration
) {}
