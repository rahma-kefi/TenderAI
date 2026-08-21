package com.tenderai.tenderai_backend.dto;

import java.time.LocalDate;

public record CertificatResponse(
        Long idCertificat,
        Long idEmploye,
        String nom,
        String organisme,
        LocalDate dateExpiration
) {}
