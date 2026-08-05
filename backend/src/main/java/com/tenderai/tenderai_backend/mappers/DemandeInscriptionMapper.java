package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.DemandeInscriptionRequest;
import com.tenderai.tenderai_backend.dto.DemandeInscriptionResponse;
import com.tenderai.tenderai_backend.entities.DemandeInscription;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel ="spring")
public interface DemandeInscriptionMapper {
    DemandeInscriptionResponse toResponse(DemandeInscription demande);




    @Mapping(target = "idDemande", ignore = true)
    @Mapping(target = "dateCreation",ignore = true)
    @Mapping(target = "dateTraitement",ignore = true)
    @Mapping(target = "statutValidation",ignore = true)
    @Mapping(target="raisonRejet",ignore = true)
    @Mapping(target="traitePar",ignore = true)

    DemandeInscription toEntity(DemandeInscriptionRequest request);


}
