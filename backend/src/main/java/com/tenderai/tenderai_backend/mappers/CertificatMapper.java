package com.tenderai.tenderai_backend.mappers;

import com.tenderai.tenderai_backend.dto.CertificatRequest;
import com.tenderai.tenderai_backend.dto.CertificatResponse;
import com.tenderai.tenderai_backend.entities.Certificat;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CertificatMapper {
    CertificatResponse toResponse(Certificat entity);

    @Mapping(target = "idCertificat", ignore = true)
    @Mapping(target = "employe", ignore = true)
    Certificat toEntity(CertificatRequest request);
}
