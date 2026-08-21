package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.CompetenceRequest;
import com.tenderai.tenderai_backend.dto.CompetenceResponse;
import com.tenderai.tenderai_backend.entities.Competence;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {CategorieCompetenceMapper.class})
public interface CompetenceMapper {

    CompetenceResponse toResponse(Competence entity);

    @Mapping(target = "idCompetence", ignore = true)
    @Mapping(target = "categorie", ignore = true)
    @Mapping(target = "idCategorie", ignore = true)
    Competence toEntity(CompetenceRequest request);
}
