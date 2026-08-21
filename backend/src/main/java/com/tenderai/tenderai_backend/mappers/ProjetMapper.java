package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.ProjetRequest;
import com.tenderai.tenderai_backend.dto.ProjetResponse;
import com.tenderai.tenderai_backend.entities.Projet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjetMapper {
    ProjetResponse toResponse(Projet entity);

    @Mapping(target = "idprojet", ignore = true)
    @Mapping(target = "employe", ignore = true)
    @Mapping(target = "domaine", ignore = true)
    Projet toEntity(ProjetRequest request);
}
