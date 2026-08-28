package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.ProjetReferenceRequest;
import com.tenderai.tenderai_backend.dto.ProjetReferenceResponse;
import com.tenderai.tenderai_backend.entities.ProjetReference;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjetReferenceMapper {
    ProjetReferenceResponse toResponse(ProjetReference entity);

    @Mapping(target = "idprojet", ignore = true)
    @Mapping(target = "employe", ignore = true)
    @Mapping(target = "domaine", ignore = true)
    ProjetReference toEntity(ProjetReferenceRequest request);
}
