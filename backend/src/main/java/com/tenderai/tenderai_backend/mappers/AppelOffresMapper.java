package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.AppelOffresCreationRequest;
import com.tenderai.tenderai_backend.dto.AppelOffresResponse;
import com.tenderai.tenderai_backend.entities.AppelOffres;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AppelOffresMapper {

    AppelOffresResponse toResponse(AppelOffres appelOffres);

    // AppelOffresCreationRequest ne porte que les champs saisis dans le formulaire
    @Mapping(target = "idAppelOffres",ignore = true)
    @Mapping(target = "dateTeleversement",ignore = true)
    @Mapping(target="traitePar",ignore = true)
    @Mapping(target = "statut",ignore = true)
    @Mapping(target = "contenuDocument", ignore = true)
    @Mapping(target = "nomFichierOriginal", ignore = true)
    @Mapping(target = "contentType", ignore = true)
    AppelOffres toEntity(AppelOffresCreationRequest request);

}
