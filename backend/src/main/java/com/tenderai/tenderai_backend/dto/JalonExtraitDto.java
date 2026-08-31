package com.tenderai.tenderai_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;

public record JalonExtraitDto(
        String libelle,
        @JsonProperty("date_prevue") String datePrevue,
        @JsonProperty("page_source") int pageSource
) {}
