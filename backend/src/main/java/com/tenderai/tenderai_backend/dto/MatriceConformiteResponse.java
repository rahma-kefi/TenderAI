package com.tenderai.tenderai_backend.dto;

import java.util.List;

public record MatriceConformiteResponse(
        Long appelOffresId,
        Integer scoreConformite,
        List<LigneMatriceDto> lignes
) {}
