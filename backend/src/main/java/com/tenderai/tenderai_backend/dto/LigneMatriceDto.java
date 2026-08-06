package com.tenderai.tenderai_backend.dto;

public record LigneMatriceDto(
        String categorie,
        String libelle,
        String niveau,
        String conformite,
        String justification,
        String action_requise,
        Integer page_source
) {}
