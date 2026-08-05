package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.NiveauResponse;
import com.tenderai.tenderai_backend.entities.Niveau;
import org.mapstruct.Mapper;

@Mapper(componentModel="spring")
public interface NiveauMapper {

    NiveauResponse toResponse(Niveau niveau);
}
