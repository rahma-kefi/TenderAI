package com.tenderai.tenderai_backend.dto;

public record ProjetRequest(
        Long idEmploye,
        String titre,
        Long idDomaine,
        String description
) {}
