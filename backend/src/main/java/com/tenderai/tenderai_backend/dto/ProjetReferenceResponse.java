package com.tenderai.tenderai_backend.dto;

public record ProjetReferenceResponse(
        Long idprojet,
        Long idEmploye,
        String titre,
        Long idDomaine,
        String description
) {}
