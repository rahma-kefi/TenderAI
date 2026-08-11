package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.LotResponse;
import com.tenderai.tenderai_backend.entities.Lot;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LotMapper {
    LotResponse toResponse(Lot lot);
}