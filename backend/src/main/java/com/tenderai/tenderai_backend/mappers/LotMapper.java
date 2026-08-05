package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.LotCreationRequest;
import com.tenderai.tenderai_backend.dto.LotResponse;
import com.tenderai.tenderai_backend.entities.Lot;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LotMapper {
    LotResponse toResponse(Lot lot);

    @Mapping(target = "idLot", ignore = true)
    @Mapping(target = "idAppelOffres", ignore = true)   // fourni a part, vient de l'URL
    @Mapping(target = "appelOffres", ignore = true)
    Lot toEntity(LotCreationRequest requete);
}
