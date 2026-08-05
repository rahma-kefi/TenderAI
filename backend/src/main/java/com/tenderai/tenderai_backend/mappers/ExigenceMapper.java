package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.ExigenceCreationRequest;
import com.tenderai.tenderai_backend.dto.ExigenceResponse;
import com.tenderai.tenderai_backend.dto.ExigenceUpdateRequest;
import com.tenderai.tenderai_backend.entities.Exigence;
import org.mapstruct.*;

// uses = {...} : Exigence.getType() est une entite TypeExigence, mais ExigenceResponse.type()
// attend un TypeExigenceResponse -- MapStruct delegue automatiquement cette conversion
// imbriquee a TypeExigenceMapper (meme principe pour niveau/NiveauMapper), du moment que
// les deux mappers sont enregistres comme beans Spring (componentModel = "spring" sur les 3).
@Mapper(componentModel = "spring", uses = {TypeExigenceMapper.class, NiveauMapper.class})
public interface ExigenceMapper {

    //seuls type/niveau necessitent la delegation ci-dessus.
    ExigenceResponse toResponse(Exigence exigence);

    // --- Creation manuelle ---
    // L'entite a DEUX champs pour chaque relation (ex: idTypeExigence brut + type objet,
    // insertable=false/updatable=false sur l'objet -- voir Exigence.java). Seuls les champs
    // bruts (idTypeExigence, idNiveau, idLot) doivent etre ecrits ; les objets de relation
    // ne le sont jamais via cette voie, Hibernate les repeuple a la lecture suivante.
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

    // --- Modification
    // ignoreByDefault = true : par defaut, RIEN n'est touche sur l'entite passee en
    // @MappingTarget. On whiteliste explicitement les 3 seuls champs que
    // ExigenceUpdateRequest est autorise a changer -- impossible d'ecraser accidentellement
    // idExigence/statutValidation/dateCreation avec cette approche, contrairement a une
    // liste d'ignore() a l'envers ou un champ oublie serait silencieusement mis a null.
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "libelle", source = "libelle")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "idNiveau", source = "idNiveau")
    void mettreAJour(ExigenceUpdateRequest requete, @MappingTarget Exigence exigence);
}

