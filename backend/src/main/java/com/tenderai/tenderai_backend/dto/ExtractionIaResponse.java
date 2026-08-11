package com.tenderai.tenderai_backend.dto;

import java.util.List;

public record ExtractionIaResponse(
        Long appelOffresId,
        List<ExigenceExtraiteDto> exigencesExtraites,
        List<JalonExtraitDto> jalonsExtraits,
        List<LotsExtraitDto> lotsExtraits
) {}