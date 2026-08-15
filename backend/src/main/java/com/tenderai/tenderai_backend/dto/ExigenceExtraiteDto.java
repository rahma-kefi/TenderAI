package com.tenderai.tenderai_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ExigenceExtraiteDto(
        @JsonProperty("type") String type,
        String libelle,
        String description,
        @JsonProperty("niveau") int niveau,
        @JsonProperty("page_source") int pageSource,
        @JsonProperty("numero_lot") String numeroLot
) {}
