package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.CategorieCompetenceRequest;
import com.tenderai.tenderai_backend.dto.CategorieCompetenceResponse;
import com.tenderai.tenderai_backend.entities.CategorieCompetence;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CategorieCompetenceMapper {
    CategorieCompetenceResponse toResponse(CategorieCompetence entity);

    @Mapping(target = "idCategorie", ignore = true)
    CategorieCompetence toEntity(CategorieCompetenceRequest request);
}
