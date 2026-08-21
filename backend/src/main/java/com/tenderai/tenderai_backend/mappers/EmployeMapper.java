package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.EmployeRequest;
import com.tenderai.tenderai_backend.dto.EmployeResponse;
import com.tenderai.tenderai_backend.entities.Employe;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel ="spring")
public interface EmployeMapper {
    EmployeResponse toResponse(Employe employe);

    @Mapping(target = "idEmploye", ignore=true)
    Employe toEntity(EmployeRequest request);

}
