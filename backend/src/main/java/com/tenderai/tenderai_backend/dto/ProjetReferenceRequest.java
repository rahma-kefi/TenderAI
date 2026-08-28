package com.tenderai.tenderai_backend.dto;

public record ProjetReferenceRequest(
        Long idEmploye,
        String titre,
        Long idDomaine,
        String description
) {}
