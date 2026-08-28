package com.tenderai.tenderai_backend.mappers;


import com.tenderai.tenderai_backend.dto.DomaineRequest;
import com.tenderai.tenderai_backend.dto.DomaineResponse;
import com.tenderai.tenderai_backend.entities.Domaine;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DomaineMapper {
    @Mapping(source = "idDomaine", target = "id")
    DomaineResponse toResponse(Domaine entity);

    @Mapping(target = "idDomaine", ignore = true)
    Domaine toEntity(DomaineRequest request);
}
