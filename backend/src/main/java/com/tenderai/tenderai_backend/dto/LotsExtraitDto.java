package com.tenderai.tenderai_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LotsExtraitDto(
        @JsonProperty("numero") String numero,
        @JsonProperty("intitule") String intitule,
        @JsonProperty("page_debut") Integer pageDebut,
        @JsonProperty("page_fin") Integer pageFin
) {
}
