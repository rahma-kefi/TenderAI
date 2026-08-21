package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.PosteRequest;
import com.tenderai.tenderai_backend.dto.PosteResponse;
import com.tenderai.tenderai_backend.entities.Poste;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PosteMapper {
    PosteResponse toResponse(Poste entity);

    @Mapping(target = "idPoste", ignore = true)
    Poste toEntity(PosteRequest request);
}
