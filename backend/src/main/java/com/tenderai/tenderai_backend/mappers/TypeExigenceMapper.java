package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.TypeExigenceResponse;
import com.tenderai.tenderai_backend.entities.TypeExigence;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TypeExigenceMapper {

    TypeExigenceResponse toResponse(TypeExigence typeExigence);
}
