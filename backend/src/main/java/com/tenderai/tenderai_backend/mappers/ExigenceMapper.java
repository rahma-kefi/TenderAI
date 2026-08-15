package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.ExigenceCreationRequest;
import com.tenderai.tenderai_backend.dto.ExigenceResponse;
import com.tenderai.tenderai_backend.dto.ExigenceUpdateRequest;
import com.tenderai.tenderai_backend.entities.Exigence;
import org.mapstruct.*;


@Mapper(componentModel = "spring", uses = {TypeExigenceMapper.class, NiveauMapper.class})
public interface ExigenceMapper {

    //seuls type/niveau necessitent la delegation ci-dessus.
    ExigenceResponse toResponse(Exigence exigence);


    @Mapping(target = "idExigence", ignore = true)
    @Mapping(target = "idAppelOffres", ignore = true)   // fourni a part par le controller (vient de l'URL, pas du corps JSON)
    @Mapping(target = "appelOffres", ignore = true)
    @Mapping(target = "lot", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "niveau", ignore = true)
    @Mapping(target = "origine", constant = "SAISIE_MANUELLE")
    @Mapping(target = "statutValidation", constant = "VAL")   // creation manuelle = validee d'office (regle deja etablie)
    @Mapping(target = "dateCreation", ignore = true)
    Exigence toEntity(ExigenceCreationRequest requete);


    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "libelle", source = "libelle")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "idNiveau", source = "idNiveau")
    void mettreAJour(ExigenceUpdateRequest requete, @MappingTarget Exigence exigence);
}

