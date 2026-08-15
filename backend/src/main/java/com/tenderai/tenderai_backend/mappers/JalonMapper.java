package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.JalonCreationRequest;
import com.tenderai.tenderai_backend.dto.JalonResponse;
import com.tenderai.tenderai_backend.dto.JalonUpdateRequest;
import com.tenderai.tenderai_backend.entities.Jalon;
import org.mapstruct.*;

@Mapper(componentModel = "spring",nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface JalonMapper {

    JalonResponse toResponse(Jalon jalon);

    @Mapping(target = "idJalon", ignore = true)
    @Mapping(target = "idAppelOffres", ignore = true)   // fourni a part, vient de l'URL
    @Mapping(target = "appelOffres", ignore = true)
    @Mapping(target = "origine", constant = "SAISIE_MANUELLE")
    @Mapping(target = "statutValidation", constant = "VAL")
    @Mapping(target = "pageSource", ignore = true)       // n'a de sens que pour un jalon extrait de l'IA
    @Mapping(target = "dateCreation", ignore = true)     // @Builder.Default = LocalDateTime.now() sur l'entite, appliqué par Lombok si ignoré ici
    Jalon toEntity(JalonCreationRequest requete);

    // JalonUpdateRequest a exactement les memes champs que JalonCreationRequest

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "libelle", source = "libelle")
    @Mapping(target = "datePrevue", source = "datePrevue")
    void mettreAJour(JalonUpdateRequest requete, @MappingTarget Jalon jalon);
}