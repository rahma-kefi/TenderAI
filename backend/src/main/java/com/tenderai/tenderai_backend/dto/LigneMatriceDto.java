package com.tenderai.tenderai_backend.dto;

public record LigneMatriceDto(
        String exigence,
        String niveau,
        String conformite,
        String preuve,
        String commentaire
) {}
