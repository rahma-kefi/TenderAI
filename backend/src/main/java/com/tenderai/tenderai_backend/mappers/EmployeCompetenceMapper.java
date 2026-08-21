package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.EmployeCompetenceRequest;
import com.tenderai.tenderai_backend.dto.EmployeCompetenceResponse;
import com.tenderai.tenderai_backend.entities.EmployeCompetence;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EmployeCompetenceMapper {
    EmployeCompetenceResponse toResponse(EmployeCompetence entity);

    @Mapping(target = "employe", ignore = true)
    @Mapping(target = "competence", ignore = true)
    EmployeCompetence toEntity(EmployeCompetenceRequest request);
}
