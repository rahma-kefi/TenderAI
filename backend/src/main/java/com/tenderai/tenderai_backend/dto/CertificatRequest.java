package com.tenderai.tenderai_backend.dto;

import java.time.LocalDate;

public record CertificatRequest(
        Long idEmploye,
        String nom,
        String organisme,
        String reference,
        LocalDate dateExpiration
) {}
