package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.DomaineCompetenceRequest;
import com.tenderai.tenderai_backend.dto.DomaineCompetenceResponse;
import com.tenderai.tenderai_backend.entities.DomaineCompetence;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DomaineCompetenceMapper {
    DomaineCompetenceResponse toResponse(DomaineCompetence entity);

    @Mapping(target = "idDomaine", ignore = true)
    DomaineCompetence toEntity(DomaineCompetenceRequest request);
}
